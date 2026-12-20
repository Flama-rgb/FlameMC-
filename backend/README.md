# FlameMC backend foundation

This is a small server-side API foundation for FlameMC. It deliberately does not pretend to generate videos until a provider and model have been selected and integrated.

## Run locally

Requires Node.js 20 or newer.

```sh
cd backend
cp .env.example .env
npm start
```

Health check: `GET /health`

Generation contract: `POST /api/generations`

```json
{
  "prompt": "A cinematic view of a futuristic city at sunset",
  "mode": "text-to-video",
  "durationSeconds": 8,
  "aspectRatio": "16:9"
}
```

Until a provider adapter is installed and configured, generation returns a clear `503 PROVIDER_NOT_CONFIGURED` or `501 PROVIDER_ADAPTER_MISSING` response. No fake video is returned.

## Secrets and deployment

- Set `VIDEO_PROVIDER_API_KEY` only in the backend host's secret/environment settings.
- Set `VIDEO_PROVIDER` and `VIDEO_MODEL` after selecting a provider and model.
- Never put provider keys in Kotlin, the APK, `.env.example`, GitHub commits, or chat.
- Restrict `CORS_ORIGIN` to the deployed app/web origin when applicable.
- Add authentication, per-user quotas, and spending limits before making a paid generation endpoint publicly accessible.
- A parent or guardian should own and manage any paid provider account and billing.

## Current API status

- `GET /health`: implemented.
- `POST /api/generations`: validates requests and reports setup status.
- Provider submission, job polling, file storage, and signed download URLs: not yet implemented; they depend on the chosen provider and hosting/storage setup.
