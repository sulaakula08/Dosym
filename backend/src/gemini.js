import { config } from './config.js';

const BASE = 'https://generativelanguage.googleapis.com/v1beta/models';

/**
 * Low-level call to the Gemini generateContent REST endpoint.
 * @param {object} opts
 * @param {string} opts.model - model id (e.g. gemini-2.5-flash)
 * @param {Array}  opts.parts - array of content parts ([{text}, {inlineData}])
 * @param {string} [opts.system] - optional system instruction text
 * @param {boolean}[opts.json] - if true, ask the model for JSON output
 * @param {number} [opts.maxTokens]
 * @returns {Promise<string>} raw text response
 */
export async function generate({ model, parts, system, json = false, maxTokens = 1024 }) {
  const body = {
    contents: [{ role: 'user', parts }],
    generationConfig: {
      temperature: json ? 0.2 : 0.7,
      maxOutputTokens: maxTokens,
      ...(json ? { responseMimeType: 'application/json' } : {}),
    },
  };
  if (system) {
    body.systemInstruction = { parts: [{ text: system }] };
  }

  const url = `${BASE}/${model}:generateContent?key=${config.geminiApiKey}`;
  const res = await fetch(url, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  });

  if (!res.ok) {
    const errText = await res.text();
    throw new Error(`Gemini ${res.status}: ${errText.slice(0, 500)}`);
  }

  const data = await res.json();
  const text = data?.candidates?.[0]?.content?.parts
    ?.map((p) => p.text || '')
    .join('')
    .trim();

  if (!text) {
    const reason = data?.candidates?.[0]?.finishReason || 'unknown';
    throw new Error(`Empty Gemini response (finishReason=${reason})`);
  }
  return text;
}

/**
 * Multi-turn call with tool support — the agent loop's building block.
 *
 * Unlike generate(), this keeps the full conversation (including the model's own
 * functionCall turns and our functionResponse turns) and returns the raw
 * candidate so the caller can see whether Gemini asked for a tool or answered.
 *
 * @param {object} opts
 * @param {string} opts.model
 * @param {Array}  opts.contents - full conversation in Gemini format
 * @param {string} [opts.system]
 * @param {Array}  [opts.tools] - functionDeclarations
 * @param {number} [opts.maxTokens]
 * @returns {Promise<{text: string, calls: Array<{name: string, args: object}>}>}
 */
export async function generateWithTools({
  model,
  contents,
  system,
  tools,
  maxTokens = 1024,
}) {
  const body = {
    contents,
    generationConfig: { temperature: 0.4, maxOutputTokens: maxTokens },
  };
  if (system) body.systemInstruction = { parts: [{ text: system }] };
  if (tools?.length) body.tools = [{ functionDeclarations: tools }];

  const url = `${BASE}/${model}:generateContent?key=${config.geminiApiKey}`;
  const res = await fetch(url, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  });

  if (!res.ok) {
    const errText = await res.text();
    throw new Error(`Gemini ${res.status}: ${errText.slice(0, 500)}`);
  }

  const data = await res.json();
  const parts = data?.candidates?.[0]?.content?.parts ?? [];
  const text = parts
    .map((p) => p.text || '')
    .join('')
    .trim();
  const calls = parts
    .filter((p) => p.functionCall)
    .map((p) => ({ name: p.functionCall.name, args: p.functionCall.args ?? {} }));

  return { text, calls, rawParts: parts };
}

/** Parse a JSON answer from the model, tolerating stray markdown fences. */
export function parseJson(text) {
  let t = text.trim();
  if (t.startsWith('```')) {
    t = t.replace(/^```(?:json)?/i, '').replace(/```$/, '').trim();
  }
  return JSON.parse(t);
}
