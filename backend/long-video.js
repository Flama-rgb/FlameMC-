import { randomUUID } from "node:crypto";
import { spawn } from "node:child_process";
import { mkdtemp, writeFile, readFile, rm } from "node:fs/promises";
import { tmpdir } from "node:os";
import path from "node:path";

const longJobs = new Map();

function providerRequest(url, options = {}) {
  return fetch(url, {
    ...options,
    headers: {
      authorization: `Key ${process.env.VIDEO_PROVIDER_API_KEY}`,
      ...(options.headers || {})
    }
  }).then(async response => {
    const raw = await response.text();
    let data = {};
    try { data = raw ? JSON.parse(raw) : {}; } catch {}
    if (!response.ok) throw new Error(data.detail || data.message || `Video provider error (${response.status})`);
    return data;
  });
}

function clipPlan(seconds) {
  // Provider supports 6, 8 and 10 second clips. Use 10s clips where possible;
  // the 15s preset becomes two 8s clips (16s total) because 7s is unsupported.
  if (seconds === 15) return [8, 8];
  const clips = [];
  let remaining = seconds;
  while (remaining > 0) {
    const next = Math.min(10, remaining);
    if (![6, 8, 10].includes(next)) throw new Error("This duration cannot be assembled from supported 6, 8 and 10 second clips.");
    clips.push(next);
    remaining -= next;
  }
  return clips;
}

function wait(ms) { return new Promise(resolve => setTimeout(resolve, ms)); }

async function generateClip(prompt, seconds, aspectRatio) {
  const model = process.env.VIDEO_MODEL;
  const submitted = await providerRequest(`https://queue.fal.run/${model}`, {
    method: "POST",
    headers: { "content-type": "application/json" },
    body: JSON.stringify({ prompt, duration: seconds, aspect_ratio: aspectRatio, resolution: "1080p" })
  });
  if (!submitted.request_id || !submitted.status_url || !submitted.response_url) {
    throw new Error("The video provider returned incomplete queue information.");
  }
  for (let attempt = 0; attempt < 180; attempt++) {
    await wait(3000);
    const status = await providerRequest(submitted.status_url);
    const state = String(status.status || "IN_PROGRESS").toLowerCase();
    if (state === "completed") {
      const result = await providerRequest(submitted.response_url);
      if (!result.video?.url) throw new Error("The provider finished a clip but returned no video URL.");
      return result.video.url;
    }
    if (state === "failed") throw new Error("The video provider could not generate one of the scenes.");
  }
  throw new Error("A scene took too long to generate. Try again later.");
}

function runFfmpeg(args) {
  return new Promise((resolve, reject) => {
    const child = spawn("ffmpeg", args, { stdio: ["ignore", "ignore", "pipe"] });
    let errorText = "";
    child.stderr.on("data", chunk => { errorText += chunk.toString(); });
    child.on("error", error => reject(new Error("FFmpeg is not installed on the backend host. Install FFmpeg to stitch long videos.")));
    child.on("close", code => code === 0 ? resolve() : reject(new Error("Could not stitch generated scenes: " + errorText.slice(-1200))));
  });
}

export function startLongVideo({ prompt, durationSeconds, aspectRatio }) {
  const id = randomUUID();
  const plan = clipPlan(durationSeconds);
  const job = { id, status: "queued", progress: 0, totalClips: plan.length, videoPath: null, error: null, actualDurationSeconds: plan.reduce((a, b) => a + b, 0) };
  longJobs.set(id, job);

  (async () => {
    let folder;
    try {
      job.status = "generating";
      folder = await mkdtemp(path.join(tmpdir(), "flamemc-"));
      const files = [];
      for (let i = 0; i < plan.length; i++) {
        job.progress = i;
        const scenePrompt = `Scene ${i + 1} of ${plan.length}. Maintain visual continuity with this film concept. ${prompt}`;
        const videoUrl = await generateClip(scenePrompt, plan[i], aspectRatio);
        const response = await fetch(videoUrl);
        if (!response.ok) throw new Error("Could not download a generated scene from the provider.");
        const file = path.join(folder, `scene-${String(i).padStart(3, "0")}.mp4`);
        await writeFile(file, Buffer.from(await response.arrayBuffer()));
        files.push(file);
        job.progress = i + 1;
      }
      const concatFile = path.join(folder, "scenes.txt");
      await writeFile(concatFile, files.map(file => `file '${file.replace(/'/g, "'\\''")}'`).join("\n"));
      const output = path.join(folder, "flamemc-film.mp4");
      job.status = "stitching";
      await runFfmpeg(["-y", "-f", "concat", "-safe", "0", "-i", concatFile, "-c:v", "libx264", "-c:a", "aac", "-movflags", "+faststart", output]);
      job.videoPath = output;
      job.status = "completed";
      job.folder = folder;
    } catch (error) {
      job.status = "failed";
      job.error = error.message || "Long video generation failed.";
      if (folder) await rm(folder, { recursive: true, force: true }).catch(() => {});
    }
  })();

  return { id, status: job.status, totalClips: job.totalClips, actualDurationSeconds: job.actualDurationSeconds };
}

export function getLongVideoJob(id) {
  const job = longJobs.get(id);
  if (!job) return null;
  return {
    id: job.id, status: job.status, progress: job.progress,
    totalClips: job.totalClips, actualDurationSeconds: job.actualDurationSeconds,
    error: job.error
  };
}

export async function streamLongVideo(id, res) {
  const job = longJobs.get(id);
  if (!job || job.status !== "completed" || !job.videoPath) return false;
  const data = await readFile(job.videoPath);
  res.writeHead(200, {
    "content-type": "video/mp4",
    "content-length": data.length,
    "content-disposition": 'attachment; filename="FlameMC-film.mp4"',
    "cache-control": "no-store"
  });
  res.end(data);
  return true;
}
