import { Router } from 'express';
import { config } from './config.js';
import { generate, parseJson } from './gemini.js';
import { quota } from './middleware.js';
import { runAgent } from './agent.js';
import {
  reminderSystem,
  documentSystem,
  letterSystem,
  chatSystem,
} from './prompts.js';

export const router = Router();

const getLang = (req) => (req.body?.lang === 'kk' ? 'kk' : 'ru');

// POST /v1/agent { messages: [{role, text}], lang }
// Досым as an agent: may answer, may act, may do both in one turn.
// Returns { reply, actions } — actions are for the app to perform locally.
router.post('/agent', quota('chat'), async (req, res, next) => {
  try {
    const lang = getLang(req);
    const messages = Array.isArray(req.body?.messages) ? req.body.messages.slice(-12) : [];
    if (!messages.length) return res.status(400).json({ error: 'messages_required' });
    const deviceId = String(req.get('x-device-id') || 'unknown');

    const { reply, actions } = await runAgent({ messages, lang, deviceId });
    res.json({ reply, actions });
  } catch (e) {
    next(e);
  }
});

// POST /v1/reminder/parse  { text, lang }
router.post('/reminder/parse', quota('reminder'), async (req, res, next) => {
  try {
    const lang = getLang(req);
    const text = String(req.body?.text || '').slice(0, 1000);
    if (!text) return res.status(400).json({ error: 'text_required' });

    const nowIso = new Date().toLocaleString('sv-SE', { timeZone: 'Asia/Almaty' }).replace(' ', 'T') + '+05:00';
    const raw = await generate({
      model: config.models.fast,
      system: reminderSystem(lang, nowIso),
      parts: [{ text }],
      json: true,
      maxTokens: 300,
    });
    res.json(parseJson(raw));
  } catch (e) {
    next(e);
  }
});

// POST /v1/document/explain  { imageBase64, mimeType, lang }
router.post('/document/explain', quota('document'), async (req, res, next) => {
  try {
    const lang = getLang(req);
    const { imageBase64, mimeType } = req.body || {};
    if (!imageBase64) return res.status(400).json({ error: 'image_required' });

    const raw = await generate({
      model: config.models.smart,
      system: documentSystem(lang),
      parts: [
        { inlineData: { mimeType: mimeType || 'image/jpeg', data: imageBase64 } },
        { text: lang === 'kk' ? 'Осы құжатты түсіндір.' : 'Объясни этот документ.' },
      ],
      json: true,
      maxTokens: 900,
    });
    res.json(parseJson(raw));
  } catch (e) {
    next(e);
  }
});

// POST /v1/letter/generate  { kind, details, tone, lang }
router.post('/letter/generate', quota('letter'), async (req, res, next) => {
  try {
    const lang = getLang(req);
    const kind = String(req.body?.kind || '').slice(0, 200);
    const details = String(req.body?.details || '').slice(0, 2000);
    const tone = String(req.body?.tone || 'formal').slice(0, 40);
    if (!details) return res.status(400).json({ error: 'details_required' });

    const text = await generate({
      model: config.models.smart,
      system: letterSystem(lang),
      parts: [{ text: `Kind: ${kind}\nTone: ${tone}\nDetails:\n${details}` }],
      maxTokens: 1400,
    });
    res.json({ text });
  } catch (e) {
    next(e);
  }
});

// POST /v1/chat  { messages: [{role, text}], lang }
router.post('/chat', quota('chat'), async (req, res, next) => {
  try {
    const lang = getLang(req);
    const messages = Array.isArray(req.body?.messages) ? req.body.messages : [];
    const history = messages
      .slice(-8)
      .map((m) => `${m.role === 'user' ? 'User' : 'Dosym'}: ${String(m.text).slice(0, 1500)}`)
      .join('\n');
    if (!history) return res.status(400).json({ error: 'messages_required' });

    const reply = await generate({
      model: config.models.smart,
      system: chatSystem(lang),
      parts: [{ text: history + '\nDosym:' }],
      maxTokens: 800,
    });
    res.json({ reply });
  } catch (e) {
    next(e);
  }
});
