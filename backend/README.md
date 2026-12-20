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
- `VIDEO_MODEL=fal-ai/ltx-video-13b-distilled`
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
  "durationSeconds": 5,
  "aspectRatio": "16:9"
}
```

The first adapter uses fal's LTX Video 13B Distilled text-to-video endpoint at 720p. It supports 5, 10, 20, 30, or 60 seconds and 16:9, 9:16, or 1:1. Image-to-video and audio-to-video are not implemented yet.

## Important limitations

- Queue metadata is held in memory. Jobs may no longer be queryable after a server restart; use persistent storage before production.
- The returned video URL is the provider's URL; durable FlameMC storage and signed download links are not implemented yet.
- The app still needs a deployed backend URL and authenticated client integration.
- Provider requests can incur charges. Review current model pricing and set spending limits before enabling generation.
