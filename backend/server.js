import http from "node:http";
import { startLongVideo, getLongVideoJob, streamLongVideo } from "./long-video.js";

const port = Number(process.env.PORT || 8787);
const provider = (process.env.VIDEO_PROVIDER || "none").toLowerCase();
const model = process.env.VIDEO_MODEL || "";
const jobs = new Map();

function send(res, status, body) {
  const headers = {
    "content-type": "application/json; charset=utf-8",
    "cache-control": "no-store",
    "access-control-allow-methods": "GET,POST,OPTIONS",
    "access-control-allow-headers": "content-type,authorization"
  };
  if (process.env.CORS_ORIGIN) headers["access-control-allow-origin"] = process.env.CORS_ORIGIN;
  res.writeHead(status, headers);
  res.end(JSON.stringify(body));
}

function readBody(req) {
  return new Promise((resolve, reject) => {
    let raw = "";
    req.on("data", chunk => {
      raw += chunk;
      if (raw.length > 32_000) {
        reject(new Error("Request body too large"));
        req.destroy();
      }
    });
    req.on("end", () => {
      try { resolve(raw ? JSON.parse(raw) : {}); }
      catch { reject(new Error("Invalid JSON")); }
    });
    req.on("error", reject);
  });
}

function authorized(req) {
  const token = process.env.FLAMEMC_APP_TOKEN;
  if (!token) return false;
  const header = req.headers.authorization || "";
  return header === `Bearer ${token}`;
}


async function createAiScript(idea, durationSeconds) {
  const apiKey = process.env.OPENAI_API_KEY;
  if (!apiKey) throw new Error("OpenAI is not connected yet. An adult must configure the OpenAI API key on the backend.");
  const response = await fetch("https://api.openai.com/v1/responses", {
    method: "POST",
    headers: {
      authorization: `Bearer ${apiKey}`,
      "content-type": "application/json"
    },
    body: JSON.stringify({
      model: process.env.OPENAI_MODEL || "gpt-6.3-astra",
      store: false,
      instructions: "You are the script and storyboard assistant inside FlameMC, a video creation app. Turn the user's idea into a practical video plan. Keep content age-appropriate. Return clear Markdown with: title, logline, visual style, then numbered scenes. For every scene include approximate duration, location, action, camera framing/movement, lighting, dialogue or narration if useful, and a concise text-to-video prompt. Make scene durations add up to the requested total duration. Do not claim a video has been generated.",
      input: `Create a video script and scene-by-scene storyboard for this idea. Target total runtime: ${durationSeconds} seconds. Idea: ${idea}`
    })
  });
  const raw = await response.text();
  let data = {};
  try { data = raw ? JSON.parse(raw) : {}; } catch {}
  if (!response.ok) {
    const message = data.error?.message || `OpenAI request failed (${response.status})`;
    throw new Error(message);
  }
  const text = (data.output || [])
    .filter(item => item.type === "message")
    .flatMap(item => item.content || [])
    .filter(item => item.type === "output_text")
    .map(item => item.text || "")
    .join("\\n");
  if (!text.trim()) throw new Error("The AI assistant returned an empty script.");
  return text;
}

function configured() {
  return provider === "fal" && Boolean(process.env.VIDEO_PROVIDER_API_KEY) &&
    Boolean(process.env.FLAMEMC_APP_TOKEN);
}

async function falRequest(url, options = {}) {
  const response = await fetch(url, {
    ...options,
    headers: {
      authorization: `Key ${process.env.VIDEO_PROVIDER_API_KEY}`,
      ...(options.headers || {})
    }
  });
  const text = await response.text();
  let data;
  try { data = text ? JSON.parse(text) : {}; }
  catch { data = { message: "Provider returned an unreadable response." }; }
  if (!response.ok) {
    const error = new Error(data.detail || data.message || `Provider error (${response.status})`);
    error.status = response.status;
    throw error;
  }
  return data;
}

const server = http.createServer(async (req, res) => {
  if (req.method === "OPTIONS") return send(res, 204, {});
  const url = new URL(req.url || "/", "http://localhost");

  if (req.method === "GET" && url.pathname === "/health") {
    return send(res, 200, {
      app: "FlameMC API",
      status: "ok",
      provider: provider === "fal" ? "fal" : "not-configured",
      generationConfigured: configured(),\n      scriptAssistantConfigured: Boolean(process.env.OPENAI_API_KEY)
    });
  }

  if (url.pathname.startsWith("/api/") && !authorized(req)) {
    return send(res, 401, { error: "Unauthorized. Configure the app token on the backend and send it from an authenticated app session." });
  }

  if (req.method === "POST" && url.pathname === "/api/script") {
    let body;
    try { body = await readBody(req); }
    catch (error) { return send(res, 400, { error: error.message }); }
    if (typeof body.idea !== "string" || !body.idea.trim() || body.idea.length > 4000) {
      return send(res, 400, { error: "Enter a video idea between 1 and 4000 characters." });
    }
    const duration = Number(body.durationSeconds || 30);
    if (!Number.isInteger(duration) || duration < 6 || duration > 180) {
      return send(res, 400, { error: "Choose a duration between 6 and 180 seconds." });
    }
    try {
      const generatedScript = await createAiScript(body.idea.trim(), duration);
      return send(res, 200, { script: generatedScript });
    } catch (error) {
      return send(res, 502, { error: error.message || "Could not create the script." });
    }
  }

  if (req.method === "POST" && url.pathname === "/api/films") {
    let body;
    try { body = await readBody(req); }
    catch (error) { return send(res, 400, { error: error.message }); }
    const duration = Number(body.durationSeconds);
    if (typeof body.prompt !== "string" || !body.prompt.trim() || body.prompt.length > 4000) {
      return send(res, 400, { error: "A prompt of 1–4000 characters is required." });
    }
    if (!Number.isInteger(duration) || ![15, 30, 60, 120, 180].includes(duration)) {
      return send(res, 400, { error: "Choose 15 seconds, 30 seconds, 1 minute, 2 minutes or 3 minutes." });
    }
    if (!["16:9", "9:16"].includes(body.aspectRatio || "16:9")) {
      return send(res, 400, { error: "Aspect ratio must be 16:9 or 9:16." });
    }
    if (!configured()) {
      return send(res, 503, { error: "The video provider is not configured on the backend.", code: "PROVIDER_NOT_CONFIGURED" });
    }
    try {
      const job = startLongVideo({ prompt: body.prompt.trim(), durationSeconds: duration, aspectRatio: body.aspectRatio || "16:9" });
      return send(res, 202, job);
    } catch (error) {
      return send(res, 400, { error: error.message });
    }
  }

  const filmMatch = url.pathname.match(/^\\/api\\/films\\/([A-Za-z0-9-]+)(?:\\/video)?$/);
  if (req.method === "GET" && filmMatch) {
    const isVideo = url.pathname.endsWith("/video");
    const id = filmMatch[1];
    if (isVideo) {
      const streamed = await streamLongVideo(id, res);
      if (!streamed) return send(res, 404, { error: "Finished film not found yet." });
      return;
    }
    const job = getLongVideoJob(id);
    return job ? send(res, 200, job) : send(res, 404, { error: "Film job not found on this server instance." });
  }


  if (req.method === "POST" && url.pathname === "/api/generations") {
    let body;
    try { body = await readBody(req); }
    catch (error) { return send(res, 400, { error: error.message }); }

    if (typeof body.prompt !== "string" || !body.prompt.trim() || body.prompt.length > 4000) {
      return send(res, 400, { error: "A prompt of 1–4000 characters is required." });
    }
    if (body.mode && body.mode !== "text-to-video") {
      return send(res, 400, { error: "This first provider integration currently supports text-to-video only." });
    }
    const duration = Number(body.durationSeconds || 5);
    if (![6, 8, 10].includes(duration)) {
      return send(res, 400, { error: "Choose a supported duration: 6, 8, or 10 seconds." });
    }
    const aspectRatio = body.aspectRatio || "16:9";
    if (!["16:9", "9:16"].includes(aspectRatio)) {
      return send(res, 400, { error: "Aspect ratio must be 16:9 or 9:16." });
    }
    if (!configured()) {
      return send(res, 503, {
        error: "The video provider is not configured on the backend.",
        code: "PROVIDER_NOT_CONFIGURED"
      });
    }

    try {
      const submitted = await falRequest(`https://queue.fal.run/${model}`, {
        method: "POST",
        headers: { "content-type": "application/json" },
        body: JSON.stringify({
          prompt: body.prompt.trim(),
          duration,
          aspect_ratio: aspectRatio,
          resolution: "1080p"
        })
      });
      if (!submitted.request_id || !submitted.status_url || !submitted.response_url) {
        return send(res, 502, { error: "The provider response did not include the expected queue details." });
      }
      jobs.set(submitted.request_id, {
        statusUrl: submitted.status_url,
        responseUrl: submitted.response_url,
        createdAt: new Date().toISOString()
      });
      return send(res, 202, {
        id: submitted.request_id,
        status: "queued",
        message: "Video generation was submitted."
      });
    } catch (error) {
      return send(res, 502, { error: "Could not submit the video job.", detail: error.message });
    }
  }

  const jobMatch = url.pathname.match(/^\/api\/generations\/([A-Za-z0-9-]+)$/);
  if (req.method === "GET" && jobMatch) {
    if (!configured()) return send(res, 503, { error: "The video provider is not configured." });
    const job = jobs.get(jobMatch[1]);
    if (!job) return send(res, 404, { error: "Job not found on this server instance." });
    try {
      const status = await falRequest(job.statusUrl);
      const state = String(status.status || "IN_PROGRESS").toLowerCase();
      if (state === "completed") {
        const result = await falRequest(job.responseUrl);
        const videoUrl = result.video?.url;
        if (!videoUrl) return send(res, 502, { error: "The provider completed the job but returned no video URL." });
        return send(res, 200, { id: jobMatch[1], status: "completed", videoUrl });
      }
      if (state === "failed") {
        return send(res, 200, { id: jobMatch[1], status: "failed", error: "The provider could not generate this video." });
      }
      return send(res, 200, { id: jobMatch[1], status: state });
    } catch (error) {
      return send(res, 502, { error: "Could not check the generation status.", detail: error.message });
    }
  }

  return send(res, 404, { error: "Not found" });
});

server.listen(port, "0.0.0.0", () => {
  console.log(`FlameMC API listening on port ${port}`);
});
