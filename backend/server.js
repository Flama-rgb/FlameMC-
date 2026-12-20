import http from "node:http";

const port = Number(process.env.PORT || 8787);
const json = (res, status, body) => {
  res.writeHead(status, {
    "content-type": "application/json; charset=utf-8",
    "access-control-allow-origin": process.env.CORS_ORIGIN || "*",
    "access-control-allow-methods": "GET,POST,OPTIONS",
    "access-control-allow-headers": "content-type,authorization"
  });
  res.end(JSON.stringify(body));
};

const readBody = (req) => new Promise((resolve, reject) => {
  let raw = "";
  req.on("data", chunk => {
    raw += chunk;
    if (raw.length > 1_000_000) {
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

const server = http.createServer(async (req, res) => {
  if (req.method === "OPTIONS") return json(res, 204, {});
  const url = new URL(req.url || "/", `http://${req.headers.host || "localhost"}`);

  if (req.method === "GET" && url.pathname === "/health") {
    return json(res, 200, {
      app: "FlameMC API",
      status: "ok",
      generationConfigured: Boolean(
        process.env.VIDEO_PROVIDER_API_KEY && process.env.VIDEO_MODEL &&
        process.env.VIDEO_PROVIDER !== "none"
      )
    });
  }

  if (req.method === "POST" && url.pathname === "/api/generations") {
    let body;
    try { body = await readBody(req); }
    catch (error) { return json(res, 400, { error: error.message }); }

    if (!body.prompt || typeof body.prompt !== "string" || body.prompt.length > 4000) {
      return json(res, 400, { error: "A prompt of 1–4000 characters is required." });
    }

    const configured = process.env.VIDEO_PROVIDER_API_KEY &&
      process.env.VIDEO_MODEL && process.env.VIDEO_PROVIDER !== "none";

    if (!configured) {
      return json(res, 503, {
        error: "Video generation is not connected yet.",
        code: "PROVIDER_NOT_CONFIGURED",
        nextStep: "A project owner must configure a supported provider and model on the backend host."
      });
    }

    // Provider-specific job submission is intentionally not guessed.
    // Add a provider adapter here once the provider/model is selected and approved.
    return json(res, 501, {
      error: "The selected provider adapter has not been implemented.",
      code: "PROVIDER_ADAPTER_MISSING"
    });
  }

  return json(res, 404, { error: "Not found" });
});

server.listen(port, "0.0.0.0", () => {
  console.log(`FlameMC API listening on port ${port}`);
});
