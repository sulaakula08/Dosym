import { config } from './config.js';
import { generate, generateWithTools } from './gemini.js';
import { CLIENT_TOOLS, toolDeclarations } from './agent_tools.js';
import { getValidAccessToken, isConnected } from './google_oauth.js';
import { letterSystem } from './prompts.js';

const MAX_STEPS = 4; // guards against a model that keeps calling tools forever

/**
 * Rejects tool calls that would create junk, independently of the prompt.
 *
 * The model reliably asks "на какое время?" when a reminder has no time — but
 * it fires create_reminder in the same turn anyway, so the user answers and gets
 * a second, duplicate reminder. Prompt wording didn't stop it; a check does.
 *
 * @returns {string|null} reason to reject, or null to allow
 */
function rejectReason(name, args) {
  if (name === 'create_reminder') {
    if (!args.title?.trim()) return 'title_required';
    if (!args.datetime) return 'нужно время: сначала спроси у пользователя, когда напомнить';
    if (Number.isNaN(Date.parse(args.datetime))) return 'datetime не разобрать, нужен ISO 8601';
    if (Date.parse(args.datetime) < Date.now() - 60_000) return 'это время уже прошло, уточни у пользователя';
  }
  if (name === 'create_calendar_event' && !args.start) return 'нужно время начала';
  return null;
}

function nowContext() {
  const now = new Date();
  const almaty = new Intl.DateTimeFormat('ru-RU', {
    timeZone: 'Asia/Almaty',
    dateStyle: 'full',
    timeStyle: 'short',
  }).format(now);
  return { iso: now.toISOString(), human: almaty };
}

export function agentSystem(lang, googleReady) {
  const { iso, human } = nowContext();
  const langLine =
    lang === 'kk'
      ? 'Отвечай ТОЛЬКО на казахском языке.'
      : 'Отвечай ТОЛЬКО на русском языке.';

  return [
    'Ты — Досым, личный помощник для взрослых людей в Казахстане.',
    'Ты не просто отвечаешь — ты ДЕЙСТВУЕШЬ: создаёшь напоминания, события, письма.',
    '',
    `Сейчас: ${human} (${iso}). Часовой пояс: Asia/Almaty (+05:00).`,
    'Считай относительное время ("завтра", "через час", "в пятницу") от этого момента.',
    '',
    'Правила:',
    '1. Если просьбу можно ВЫПОЛНИТЬ инструментом — вызови инструмент, не пересказывай его словами.',
    '2. Никогда не выдумывай время. Не назвали — спроси коротко.',
    '3. После инструмента подтверди результат одной живой фразой, без канцелярита.',
    '4. Разница: напоминание — сигнал в момент времени; событие календаря — занятый промежуток.',
    googleReady
      ? '5. Google подключён — календарь и почта доступны.'
      : '5. Google НЕ подключён. Если просят календарь или почту — скажи, что нужно подключить Google в настройках, и не вызывай эти инструменты.',
    '',
    'Пиши коротко и по-человечески, как друг, а не как служебная инструкция.',
    langLine,
  ].join('\n');
}

// --- server-side tool implementations -------------------------------------

async function createCalendarEvent(deviceId, args) {
  const token = await getValidAccessToken(deviceId);
  const start = new Date(args.start);
  const end = new Date(start.getTime() + (args.durationMinutes || 60) * 60000);
  const r = await fetch('https://www.googleapis.com/calendar/v3/calendars/primary/events', {
    method: 'POST',
    headers: { Authorization: `Bearer ${token}`, 'Content-Type': 'application/json' },
    body: JSON.stringify({
      summary: args.title,
      location: args.location,
      start: { dateTime: start.toISOString(), timeZone: 'Asia/Almaty' },
      end: { dateTime: end.toISOString(), timeZone: 'Asia/Almaty' },
    }),
  });
  if (!r.ok) throw new Error(`calendar ${r.status}`);
  const ev = await r.json();
  return { ok: true, id: ev.id, link: ev.htmlLink };
}

async function getUpcomingEvents(deviceId, args) {
  const token = await getValidAccessToken(deviceId);
  const days = args.days || 7;
  const p = new URLSearchParams({
    timeMin: new Date().toISOString(),
    timeMax: new Date(Date.now() + days * 86400000).toISOString(),
    maxResults: '10',
    singleEvents: 'true',
    orderBy: 'startTime',
  });
  const r = await fetch(`https://www.googleapis.com/calendar/v3/calendars/primary/events?${p}`, {
    headers: { Authorization: `Bearer ${token}` },
  });
  if (!r.ok) throw new Error(`calendar ${r.status}`);
  const data = await r.json();
  return {
    events: (data.items || []).map((e) => ({
      title: e.summary || '(без названия)',
      start: e.start?.dateTime || e.start?.date,
    })),
  };
}

async function summarizeInbox(deviceId) {
  const token = await getValidAccessToken(deviceId);
  const list = await fetch(
    'https://gmail.googleapis.com/gmail/v1/users/me/messages?maxResults=8&q=is:unread in:inbox',
    { headers: { Authorization: `Bearer ${token}` } },
  );
  if (!list.ok) throw new Error(`gmail ${list.status}`);
  const { messages = [] } = await list.json();
  if (!messages.length) return { messages: [] };

  const details = await Promise.all(
    messages.slice(0, 8).map(async (m) => {
      const r = await fetch(
        `https://gmail.googleapis.com/gmail/v1/users/me/messages/${m.id}?format=metadata&metadataHeaders=Subject&metadataHeaders=From`,
        { headers: { Authorization: `Bearer ${token}` } },
      );
      if (!r.ok) return null;
      const d = await r.json();
      const h = (n) => d.payload?.headers?.find((x) => x.name === n)?.value || '';
      return { from: h('From'), subject: h('Subject'), snippet: d.snippet || '' };
    }),
  );
  return { messages: details.filter(Boolean) };
}

async function draftLetter(args, lang) {
  const text = await generate({
    model: config.models.smart,
    system: letterSystem(lang),
    parts: [{ text: `Вид: ${args.kind}\nСитуация: ${args.details}` }],
    maxTokens: 1200,
  });
  return { text };
}

async function runServerTool(name, args, deviceId, lang) {
  switch (name) {
    case 'create_calendar_event':
      return createCalendarEvent(deviceId, args);
    case 'get_upcoming_events':
      return getUpcomingEvents(deviceId, args);
    case 'summarize_inbox':
      return summarizeInbox(deviceId);
    case 'draft_letter':
      return draftLetter(args, lang);
    default:
      return { error: `unknown tool ${name}` };
  }
}

// --- the loop --------------------------------------------------------------

/**
 * Runs Досым as an agent over one user turn.
 *
 * Server tools execute here and their results go back into the conversation so
 * the model can talk about what it did. Client tools (reminders) can't run here
 * — the data lives on the device — so they're handed to the app as `actions`,
 * and the model is told they succeeded so it can confirm in the same turn.
 *
 * @returns {Promise<{reply: string, actions: Array<{name: string, args: object}>}>}
 */
export async function runAgent({ messages, lang, deviceId }) {
  const googleReady = isConnected(deviceId);
  const system = agentSystem(lang, googleReady);

  const contents = messages.map((m) => ({
    role: m.role === 'model' ? 'model' : 'user',
    parts: [{ text: m.text }],
  }));

  const actions = [];

  for (let step = 0; step < MAX_STEPS; step++) {
    const { text, calls, rawParts } = await generateWithTools({
      model: config.models.smart,
      contents,
      system,
      tools: toolDeclarations,
      maxTokens: 1200,
    });

    if (!calls.length) {
      return { reply: text || 'Готово.', actions };
    }

    // Keep the model's own tool-call turn in history, or the next call loses context.
    contents.push({ role: 'model', parts: rawParts });

    const responseParts = [];
    for (const call of calls) {
      let result;
      const reject = rejectReason(call.name, call.args);
      if (reject) {
        // Hand the reason back to the model so it asks instead of half-acting.
        result = { error: reject };
      } else if (CLIENT_TOOLS.has(call.name)) {
        // The app performs it; optimistically report success so the model can
        // confirm now rather than making the user wait another round trip.
        actions.push({ name: call.name, args: call.args });
        result = { ok: true, note: 'выполнено на устройстве пользователя' };
      } else {
        try {
          result = await runServerTool(call.name, call.args, deviceId, lang);
        } catch (e) {
          const notConnected = e.message === 'google_not_connected';
          result = { error: notConnected ? 'google_not_connected' : e.message };
        }
      }
      responseParts.push({
        functionResponse: { name: call.name, response: { result } },
      });
    }
    contents.push({ role: 'user', parts: responseParts });
  }

  return {
    reply: 'Не смог довести до конца — попробуйте сформулировать иначе.',
    actions,
  };
}
