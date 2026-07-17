import 'dotenv/config';

function required(name) {
  const v = process.env[name];
  if (!v || v.startsWith('your_') || v.startsWith('change_me')) {
    console.warn(`[config] WARNING: ${name} is not set properly in .env`);
  }
  return v || '';
}

export const config = {
  port: Number(process.env.PORT) || 8787,
  geminiApiKey: required('GEMINI_API_KEY'),
  appSharedSecret: required('APP_SHARED_SECRET'),
  // Pinned to stable (non-preview) models on purpose: gemini-2.0-flash-lite was
  // silently pulled from the API and every reminder broke with a 404. Preview
  // models get yanked without notice, so keep them out of the default path and
  // let startup.js verify these still exist on every boot.
  models: {
    fast: process.env.MODEL_FAST || 'gemini-3.1-flash-lite',
    smart: process.env.MODEL_SMART || 'gemini-3.5-flash',
    pro: process.env.MODEL_PRO || 'gemini-2.5-pro',
  },
  // Daily free-tier limits per feature (premium = effectively unlimited).
  limits: {
    free: { chat: 15, reminder: 40, document: 5, letter: 3 },
    premium: { chat: 500, reminder: 1000, document: 300, letter: 200 },
  },
};
