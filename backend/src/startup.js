import { config } from './config.js';

/**
 * Verifies on boot that every configured model still exists in the Gemini API.
 *
 * Google removes models without warning (gemini-2.0-flash-lite vanished and every
 * reminder started failing with a 404 that only surfaced when a user tapped the
 * feature). Checking at startup turns that silent, per-request breakage into one
 * loud message at boot, before anyone ships it.
 */
export async function checkModels() {
  const key = config.geminiApiKey;
  if (!key) {
    console.warn('[startup] no GEMINI_API_KEY — skipping model check');
    return;
  }

  let available;
  try {
    const res = await fetch(
      `https://generativelanguage.googleapis.com/v1beta/models?key=${key}`,
    );
    if (!res.ok) {
      console.warn(`[startup] could not list models (HTTP ${res.status}) — skipping check`);
      return;
    }
    const body = await res.json();
    available = new Set((body.models ?? []).map((m) => m.name.replace('models/', '')));
  } catch (err) {
    console.warn(`[startup] model check failed: ${err.message}`);
    return;
  }

  // Being listed isn't enough: a model can be listed but refuse generateContent
  // (exactly how gemini-2.0-flash-lite failed), so probe each one for real.
  const results = await Promise.all(
    Object.entries(config.models).map(async ([tier, model]) => {
      if (!available.has(model)) return { tier, model, ok: false, why: 'not in model list' };
      try {
        const res = await fetch(
          `https://generativelanguage.googleapis.com/v1beta/models/${model}:generateContent?key=${key}`,
          {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
              contents: [{ parts: [{ text: 'ping' }] }],
              generationConfig: { maxOutputTokens: 1 },
            }),
          },
        );
        if (res.ok) return { tier, model, ok: true };
        const body = await res.json().catch(() => ({}));
        return { tier, model, ok: false, why: body?.error?.message ?? `HTTP ${res.status}` };
      } catch (err) {
        return { tier, model, ok: false, why: err.message };
      }
    }),
  );

  const broken = results.filter((r) => !r.ok);
  for (const r of results.filter((r) => r.ok)) {
    console.log(`[startup] ✓ ${r.tier} = ${r.model}`);
  }
  for (const r of broken) {
    console.error(`[startup] ✗ ${r.tier} = ${r.model} — ${r.why}`);
  }
  if (broken.length) {
    console.error(
      `[startup] ${broken.length} model(s) unusable. ` +
        'Pick a replacement from the list above and set MODEL_FAST / MODEL_SMART / MODEL_PRO in .env.',
    );
  }
}
