# FlameMC backend

Node.js 20+ API for submitting and checking AI video-generation jobs.

## Run locally

```sh
cd backend
cp .env.example .env
npm start
```

Set real secrets only in your local ignored `.env` file or your backend host's secret manager:
- `VIDEO_PROVIDER=fal`
- `VIDEO_MODEL=fal-ai/ltx-2.3/text-to-video`
- `VIDEO_PROVIDER_API_KEY`: provider key
- `FLAMEMC_APP_TOKEN`: long random app-to-backend bearer token
- `CORS_ORIGIN`: exact trusted web origin, if a web client is used

Never commit real secrets or place them in the Android APK. Do not expose a paid generation endpoint publicly without user authentication, quotas, abuse protection, and spending limits.

## API

- `GET /health` — service and configuration status.
- `POST /api/generations` — submit a text-to-video job. Requires `Authorization: Bearer <FLAMEMC_APP_TOKEN>`.
- `GET /api/generations/:id` — check job status and retrieve the result URL. Requires the same authorization.

Example request body:

```json
{
  "prompt": "A cinematic view of a futuristic city at sunset",
  "mode": "text-to-video",
  "durationSeconds": 8,
  "aspectRatio": "16:9"
}
```

The adapter uses fal's LTX 2.3 Pro text-to-video endpoint at 1080p. It supports 6, 8, or 10 seconds and 16:9 or 9:16. Image-to-video and audio-to-video are not implemented yet. fal currently lists this endpoint at $0.08 per second for 1080p; generation must remain disabled until an adult has reviewed the provider's billing and configured the server-side key and spending limits.

## Important limitations

- Queue metadata is held in memory. Jobs may no longer be queryable after a server restart; use persistent storage before production.
- The returned video URL is the provider's URL; durable FlameMC storage and signed download links are not implemented yet.
- The app still needs a deployed backend URL and authenticated client integration.
- Provider requests can incur charges. Review current model pricing and set spending limits before enabling generation.
