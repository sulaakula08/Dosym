import { Router } from 'express';
import { config } from './config.js';
import { generate } from './gemini.js';
import { quota } from './middleware.js';
import {
  buildAuthUrl,
  exchangeCode,
  saveTokens,
  getValidAccessToken,
  isConnected,
  googleConfigured,
} from './google_oauth.js';

// ---------------------------------------------------------------------------
// PUBLIC auth router (mounted at /auth/google, NO x-dosym-key — opened in browser)
// ---------------------------------------------------------------------------
export const googleAuthRouter = Router();

googleAuthRouter.get('/start', (req, res) => {
  if (!googleConfigured()) return res.status(503).send('Google OAuth is not configured on the server.');
  const deviceId = String(req.query.device || '').slice(0, 128);
  if (!deviceId) return res.status(400).send('device query param required');
  res.redirect(buildAuthUrl(deviceId)); // state = deviceId
});

googleAuthRouter.get('/callback', async (req, res) => {
  try {
    const { code, state } = req.query;
    if (!code || !state) return res.status(400).send('missing code/state');
    const tokens = await exchangeCode(String(code));
    const expiry = Date.now() + (tokens.expires_in || 3600) * 1000;
    saveTokens(String(state), {
      refresh_token: tokens.refresh_token,
      access_token: tokens.access_token,
      expiry,
    });
    // Simple success page; the app can detect success via /v1/google/status.
    res.send('<html><body style="font-family:sans-serif;text-align:center;padding-top:60px">' +
      '<h2>Досым подключён к Google ✅</h2><p>Можете вернуться в приложение.</p></body></html>');
  } catch (e) {
    res.status(500).send('OAuth error: ' + e.message);
  }
});

// ---------------------------------------------------------------------------
// AUTHED api router (mounted under /v1, behind x-dosym-key)
// ---------------------------------------------------------------------------
export const googleApiRouter = Router();
const dev = (req) => req.get('x-device-id') || 'anonymous';
const getLang = (req) => (req.body?.lang === 'kk' ? 'kk' : 'ru');

// GET /v1/google/status -> is this device connected to Google?
googleApiRouter.get('/google/status', (req, res) => {
  res.json({ connected: isConnected(dev(req)), configured: googleConfigured() });
});

// ---- Calendar ----
// POST /v1/calendar/event { title, datetime(ISO), durationMin }
googleApiRouter.post('/calendar/event', quota('reminder'), async (req, res, next) => {
  try {
    const token = await getValidAccessToken(dev(req));
    const { title, datetime, durationMin = 30 } = req.body || {};
    if (!title || !datetime) return res.status(400).json({ error: 'title_and_datetime_required' });
    const start = new Date(datetime);
    const end = new Date(start.getTime() + durationMin * 60000);
    const r = await fetch('https://www.googleapis.com/calendar/v3/calendars/primary/events', {
      method: 'POST',
      headers: { Authorization: `Bearer ${token}`, 'Content-Type': 'application/json' },
      body: JSON.stringify({
        summary: title,
        start: { dateTime: start.toISOString(), timeZone: 'Asia/Almaty' },
        end: { dateTime: end.toISOString(), timeZone: 'Asia/Almaty' },
      }),
    });
    if (!r.ok) throw new Error(`calendar ${r.status}: ${await r.text()}`);
    const ev = await r.json();
    res.json({ id: ev.id, htmlLink: ev.htmlLink });
  } catch (e) {
    if (e.message === 'google_not_connected') return res.status(409).json({ error: 'google_not_connected' });
    next(e);
  }
});

// GET /v1/calendar/upcoming -> next 10 events
googleApiRouter.get('/calendar/upcoming', async (req, res, next) => {
  try {
    const token = await getValidAccessToken(dev(req));
    const p = new URLSearchParams({
      timeMin: new Date().toISOString(),
      maxResults: '10',
      singleEvents: 'true',
      orderBy: 'startTime',
    });
    const r = await fetch(`https://www.googleapis.com/calendar/v3/calendars/primary/events?${p}`, {
      headers: { Authorization: `Bearer ${token}` },
    });
    if (!r.ok) throw new Error(`calendar ${r.status}: ${await r.text()}`);
    const data = await r.json();
    const events = (data.items || []).map((e) => ({
      id: e.id,
      title: e.summary || '(без названия)',
      start: e.start?.dateTime || e.start?.date,
    }));
    res.json({ events });
  } catch (e) {
    if (e.message === 'google_not_connected') return res.status(409).json({ error: 'google_not_connected' });
    next(e);
  }
});

// ---- Gmail ----
// GET /v1/gmail/summary?lang=ru -> AI summary of recent unread inbox mail
googleApiRouter.get('/gmail/summary', quota('chat'), async (req, res, next) => {
  try {
    const token = await getValidAccessToken(dev(req));
    const lang = req.query.lang === 'kk' ? 'kk' : 'ru';
    const listRes = await fetch(
      'https://gmail.googleapis.com/gmail/v1/users/me/messages?maxResults=8&q=is:unread',
      { headers: { Authorization: `Bearer ${token}` } },
    );
    if (!listRes.ok) throw new Error(`gmail ${listRes.status}: ${await listRes.text()}`);
    const list = await listRes.json();
    const ids = (list.messages || []).map((m) => m.id);
    if (ids.length === 0) return res.json({ summary: lang === 'kk' ? 'Оқылмаған хат жоқ.' : 'Непрочитанных писем нет.', count: 0 });

    const snippets = [];
    for (const id of ids) {
      const mr = await fetch(
        `https://gmail.googleapis.com/gmail/v1/users/me/messages/${id}?format=metadata&metadataHeaders=From&metadataHeaders=Subject`,
        { headers: { Authorization: `Bearer ${token}` } },
      );
      if (!mr.ok) continue;
      const m = await mr.json();
      const h = Object.fromEntries((m.payload?.headers || []).map((x) => [x.name, x.value]));
      snippets.push(`От: ${h.From}\nТема: ${h.Subject}\n${m.snippet || ''}`);
    }
    const summary = await generate({
      model: config.models.smart,
      system: `You are Dosym. Summarize the user's unread emails in ${lang === 'kk' ? 'Kazakh' : 'Russian'}. ` +
        `Group by importance, one short line each, flag anything needing a reply or a deadline. Be concise.`,
      parts: [{ text: snippets.join('\n---\n') }],
      maxTokens: 700,
    });
    res.json({ summary, count: ids.length });
  } catch (e) {
    if (e.message === 'google_not_connected') return res.status(409).json({ error: 'google_not_connected' });
    next(e);
  }
});

// POST /v1/gmail/draft { to, subject, context, lang } -> AI-written draft saved to Gmail
googleApiRouter.post('/gmail/draft', quota('letter'), async (req, res, next) => {
  try {
    const token = await getValidAccessToken(dev(req));
    const lang = getLang(req);
    const { to = '', subject = '', context = '' } = req.body || {};
    if (!context) return res.status(400).json({ error: 'context_required' });

    const bodyText = await generate({
      model: config.models.smart,
      system: `You are Dosym, writing an email reply in ${lang === 'kk' ? 'Kazakh' : 'Russian'}. ` +
        `Polite, clear, ready to send. Return ONLY the email body.`,
      parts: [{ text: `To: ${to}\nSubject: ${subject}\nWhat to say:\n${context}` }],
      maxTokens: 900,
    });

    const raw = [
      `To: ${to}`,
      `Subject: ${subject}`,
      'Content-Type: text/plain; charset="UTF-8"',
      '',
      bodyText,
    ].join('\r\n');
    const encoded = Buffer.from(raw).toString('base64').replace(/\+/g, '-').replace(/\//g, '_');

    const dr = await fetch('https://gmail.googleapis.com/gmail/v1/users/me/drafts', {
      method: 'POST',
      headers: { Authorization: `Bearer ${token}`, 'Content-Type': 'application/json' },
      body: JSON.stringify({ message: { raw: encoded } }),
    });
    if (!dr.ok) throw new Error(`gmail draft ${dr.status}: ${await dr.text()}`);
    const draft = await dr.json();
    res.json({ draftId: draft.id, body: bodyText });
  } catch (e) {
    if (e.message === 'google_not_connected') return res.status(409).json({ error: 'google_not_connected' });
    next(e);
  }
});
