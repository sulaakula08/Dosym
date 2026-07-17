import express from 'express';
import cors from 'cors';
import { config } from './config.js';
import { auth } from './middleware.js';
import { router } from './routes.js';
import { googleAuthRouter, googleApiRouter } from './routes_google.js';
import { checkModels } from './startup.js';

const app = express();
app.use(cors());
app.use(express.json({ limit: '12mb' })); // images arrive as base64

// Health check (no auth) — handy for uptime monitors and quick tests.
app.get('/health', (_req, res) => res.json({ ok: true, service: 'dosym-backend' }));

// Google OAuth start/callback are opened in a browser, so no x-dosym-key here.
app.use('/auth/google', googleAuthRouter);

// Everything under /v1 requires the app shared secret.
app.use('/v1', auth, router);
app.use('/v1', auth, googleApiRouter);

// Central error handler.
app.use((err, _req, res, _next) => {
  console.error('[error]', err.message);
  const isQuota = err.message?.includes('429');
  res.status(isQuota ? 429 : 500).json({ error: 'server_error', detail: err.message });
});

app.listen(config.port, () => {
  console.log(`Dosym backend on http://localhost:${config.port}`);
  checkModels();
});
