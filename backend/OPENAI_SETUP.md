# OpenAI script assistant setup

FlameMC already contains a server-side integration for the OpenAI Responses API. It powers the **AI Scriptwriter** feature (ideas, scripts and scene plans). It does **not** connect this chat session to the app and it does **not** generate video frames.

## Configuration

An adult who manages the project should:

1. Create and manage an OpenAI API project and its billing limits.
2. Add `OPENAI_API_KEY` as a secret environment variable on the FlameMC backend host. Never put it in the Android app, APK, GitHub files, or a message.
3. Optionally set `OPENAI_MODEL` to a model available to that API project. The default is `gpt-6.3-astra`.
4. Redeploy the backend, then open FlameMC → More → Connection and use **Test server connection**. The health response should report the script assistant as configured.
5. Enable **ChatGPT / OpenAI assistant** in the app and use More → Script.

The Android switch only enables or disables the script feature in the app. It cannot create an API key, enable billing, or activate a provider on the server.

## Costs and separation

ChatGPT subscriptions and OpenAI API usage are separate. API requests may incur usage charges; review current pricing and set limits before enabling the key. The script assistant does not make video generation free.

Video generation is a separate service. The repository defaults to `VIDEO_PROVIDER=none`, so video generation stays disabled until a video engine is deliberately configured. Do not enable a paid video provider without adult review of its pricing and limits.

## API endpoint

The app calls the authenticated `POST /api/script` endpoint with an idea and a duration from 6 to 180 seconds. The backend calls the OpenAI Responses API and returns a storyboard/script. The API key remains on the server.
