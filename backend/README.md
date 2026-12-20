# FlameMC backend

Node.js 20+ API for FlameMC. The default configuration is **free-first and does not call a paid AI provider**.

## Important: what "free" means

- The Android app and this backend can be run without a subscription.
- The backend defaults to `VIDEO_PROVIDER=none`; video generation is disabled until a real local engine is connected.
- Open model weights may be free to download, but generating video still requires suitable computer hardware and electricity. A phone-only, unlimited, cloud-hosted AI video service cannot be promised at zero cost.
- Do not enter payment details or paid-provider API keys to use the free-first configuration.

## Free local-generation direction

For genuinely zero provider fees, run an open video-generation engine on a computer you control and connect FlameMC to that local engine. This is not yet wired into this Node API, so generation will remain unavailable rather than silently falling back to a paid provider. Hardware requirements depend on the model. For example, FreeVideo documents an NVIDIA GPU with at least 8 GB VRAM and 16 GB system RAM: https://github.com/FlashML-org/FreeVideo . Allegro-TI2V is an open model, but its documented example uses about 9.3 GB GPU memory with CPU offloading: https://huggingface.co/rhymes-ai/Allegro-TI2V .

## Run locally

```sh
cd backend
cp .env.example .env
npm start
```

## OpenAI script assistant

The backend also has an optional OpenAI Responses API integration for the Script page. It creates scripts and scene-by-scene storyboards; it is **not** a video-generation engine and does not connect to the current ChatGPT conversation. Setup and limitations are documented in [OPENAI_SETUP.md](./OPENAI_SETUP.md). API usage may cost money and must be configured by an adult. The Android app never stores the OpenAI API key.

## API

- `POST /api/script` — create a script/storyboard using the optional OpenAI API integration (requires `OPENAI_API_KEY`).
- `GET /health` — service and configuration status.
- `POST /api/generations` — submit a single 6, 8 or 10 second clip.
- `GET /api/generations/:id` — check a single-clip job.
- `POST /api/films` — submit a 15 second, 30 second, 1 minute, 2 minute or 3 minute film. The server generates multiple clips in sequence and stitches them into one MP4.
- `GET /api/films/:id` — check scene-generation and stitching progress.
- `GET /api/films/:id/video` — download the finished MP4 (requires the app bearer token).

## Long-film requirements

Long-film stitching requires the `ffmpeg` executable to be installed on the backend host, with the `libx264` encoder available. It also requires a configured video provider; each scene is a separate provider generation and may incur separate charges. The 15-second preset currently assembles two 8-second clips, so its rendered result is 16 seconds. Jobs and finished files are held in the backend process memory/temp folder; restarting or redeploying the server clears them. This first version generates scenes sequentially and does not yet provide script-aware scene planning, guaranteed character consistency, or durable job storage.

## Safety and cost controls

The previous LTX 2.3 Pro / fal adapter can incur usage charges. The example environment no longer selects it. Keep paid-provider support disabled unless an adult has reviewed the price, billing, and spending limits. Never put provider secrets in the Android APK or commit them to GitHub.

## Current limitations

- A free local model runner is not yet integrated with this backend.
- Image-to-video and audio-to-video are not implemented.
- The Android app still needs a reachable backend and a real generation engine before it can create videos.
- This repository update does not mean generation has been tested or is working end-to-end.
