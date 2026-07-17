import { config } from './config.js';

// Simple in-memory daily counter per device+feature.
// For production scale, swap this Map for Redis — the interface stays the same.
const counters = new Map(); // key: `${day}:${deviceId}:${feature}` -> count

function today() {
  return new Date().toISOString().slice(0, 10); // YYYY-MM-DD (UTC)
}

/**
 * Checks and increments usage. Returns { ok, used, limit }.
 * If over the limit, ok=false and the counter is NOT incremented.
 */
export function consume(deviceId, plan, feature) {
  const planLimits = config.limits[plan] || config.limits.free;
  const limit = planLimits[feature] ?? 0;
  const key = `${today()}:${deviceId}:${feature}`;
  const used = counters.get(key) || 0;

  if (used >= limit) {
    return { ok: false, used, limit };
  }
  counters.set(key, used + 1);
  return { ok: true, used: used + 1, limit };
}

// Periodically drop old days so the Map does not grow forever.
setInterval(() => {
  const day = today();
  for (const key of counters.keys()) {
    if (!key.startsWith(day + ':')) counters.delete(key);
  }
}, 60 * 60 * 1000).unref();
