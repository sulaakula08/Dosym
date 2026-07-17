import fs from 'fs';
import path from 'path';
import { fileURLToPath } from 'url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const DATA_DIR = path.join(__dirname, '..', 'data');
const TOKENS_FILE = path.join(DATA_DIR, 'tokens.json');

// OAuth config from env. Create credentials at https://console.cloud.google.com
// (APIs & Services -> Credentials -> OAuth client ID -> Web application).
export const googleConfig = {
  clientId: process.env.GOOGLE_CLIENT_ID || '',
  clientSecret: process.env.GOOGLE_CLIENT_SECRET || '',
  redirectUri: process.env.GOOGLE_REDIRECT_URI || 'http://localhost:8787/auth/google/callback',
  scopes: [
    'https://www.googleapis.com/auth/calendar.events',
    'https://www.googleapis.com/auth/gmail.readonly',
    'https://www.googleapis.com/auth/gmail.compose',
    'openid',
    'email',
  ],
};

export function googleConfigured() {
  return Boolean(googleConfig.clientId && googleConfig.clientSecret);
}

// ---- token store (JSON file; swap for a DB in production) ----
function readStore() {
  try {
    return JSON.parse(fs.readFileSync(TOKENS_FILE, 'utf8'));
  } catch {
    return {};
  }
}
function writeStore(store) {
  fs.mkdirSync(DATA_DIR, { recursive: true });
  fs.writeFileSync(TOKENS_FILE, JSON.stringify(store, null, 2));
}

export function saveTokens(deviceId, tokens) {
  const store = readStore();
  store[deviceId] = { ...store[deviceId], ...tokens };
  writeStore(store);
}
export function getTokens(deviceId) {
  return readStore()[deviceId] || null;
}
export function isConnected(deviceId) {
  return Boolean(getTokens(deviceId)?.refresh_token);
}

// ---- OAuth flow ----
export function buildAuthUrl(state) {
  const p = new URLSearchParams({
    client_id: googleConfig.clientId,
    redirect_uri: googleConfig.redirectUri,
    response_type: 'code',
    scope: googleConfig.scopes.join(' '),
    access_type: 'offline', // needed to receive a refresh_token
    prompt: 'consent',
    state,
  });
  return `https://accounts.google.com/o/oauth2/v2/auth?${p.toString()}`;
}

export async function exchangeCode(code) {
  const res = await fetch('https://oauth2.googleapis.com/token', {
    method: 'POST',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    body: new URLSearchParams({
      code,
      client_id: googleConfig.clientId,
      client_secret: googleConfig.clientSecret,
      redirect_uri: googleConfig.redirectUri,
      grant_type: 'authorization_code',
    }),
  });
  if (!res.ok) throw new Error(`token exchange ${res.status}: ${await res.text()}`);
  return res.json(); // { access_token, refresh_token, expires_in, ... }
}

async function refreshAccessToken(refreshToken) {
  const res = await fetch('https://oauth2.googleapis.com/token', {
    method: 'POST',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    body: new URLSearchParams({
      refresh_token: refreshToken,
      client_id: googleConfig.clientId,
      client_secret: googleConfig.clientSecret,
      grant_type: 'refresh_token',
    }),
  });
  if (!res.ok) throw new Error(`token refresh ${res.status}: ${await res.text()}`);
  return res.json(); // { access_token, expires_in, ... }
}

/** Returns a valid access token for the device, refreshing if expired. */
export async function getValidAccessToken(deviceId) {
  const tokens = getTokens(deviceId);
  if (!tokens?.refresh_token) throw new Error('google_not_connected');

  const now = Date.now();
  if (tokens.access_token && tokens.expiry && now < tokens.expiry - 60_000) {
    return tokens.access_token;
  }
  const fresh = await refreshAccessToken(tokens.refresh_token);
  const expiry = now + (fresh.expires_in || 3600) * 1000;
  saveTokens(deviceId, { access_token: fresh.access_token, expiry });
  return fresh.access_token;
}
