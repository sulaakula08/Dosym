import { config } from './config.js';
import { consume } from './limits.js';

/** Verifies the shared secret sent by the app. */
export function auth(req, res, next) {
  const key = req.get('x-dosym-key');
  if (!config.appSharedSecret || key !== config.appSharedSecret) {
    return res.status(401).json({ error: 'unauthorized' });
  }
  next();
}

/** Extracts device id + plan from headers and enforces the per-feature quota. */
export function quota(feature) {
  return (req, res, next) => {
    const deviceId = req.get('x-device-id') || 'anonymous';
    const plan = req.get('x-plan') === 'premium' ? 'premium' : 'free';
    const result = consume(deviceId, plan, feature);
    if (!result.ok) {
      return res.status(429).json({
        error: 'quota_exceeded',
        feature,
        used: result.used,
        limit: result.limit,
        plan,
      });
    }
    req.usage = result;
    next();
  };
}
