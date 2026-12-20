const cors = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
  "Access-Control-Allow-Headers": "Content-Type, Authorization",
};

const json = (data, status = 200) =>
  new Response(JSON.stringify(data), {
    status,
    headers: { "Content-Type": "application/json", ...cors },
  });

export default {
  async fetch(request, env) {
    const url = new URL(request.url);

    if (request.method === "OPTIONS") {
      return new Response(null, { headers: cors });
    }

    if (url.pathname === "/health" && request.method === "GET") {
      return json({
        ok: true,
        service: "openjarvis-cloud",
        provider: "gemini",
        runtime: "cloudflare-workers",
      });
    }

    if (url.pathname !== "/v1/chat/completions" || request.method !== "POST") {
      return json({ error: "Not found" }, 404);
    }

    const auth = request.headers.get("Authorization") || "";
    if (!env.OPENJARVIS_API_KEY || auth !== "Bearer " + env.OPENJARVIS_API_KEY) {
      return json({ error: "Unauthorized" }, 401);
    }

    if (!env.GOOGLE_API_KEY) {
      return json({ error: "Gemini is not configured. Add GOOGLE_API_KEY as a Worker secret." }, 503);
    }

    let body;
    try {
      body = await request.json();
    } catch {
      return json({ error: "Request body must be JSON" }, 400);
    }

    const messages = Array.isArray(body.messages) ? body.messages : [];
    if (!messages.length) return json({ error: "messages[] is required" }, 400);

    const contents = messages
      .filter((m) => m && typeof m.content === "string" && ["user", "assistant"].includes(m.role))
      .map((m) => ({
        role: m.role === "assistant" ? "model" : "user",
        parts: [{ text: m.content.slice(0, 20000) }],
      }));

    if (!contents.length) return json({ error: "No supported messages found" }, 400);

    const model = "gemini-2.5-flash";
    const upstream = await fetch(
      "https://generativelanguage.googleapis.com/v1beta/models/" +
        model +
        ":generateContent?key=" +
        encodeURIComponent(env.GOOGLE_API_KEY),
      {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          contents,
          generationConfig: {
            maxOutputTokens: Math.min(Number(body.max_tokens) || 1024, 2048),
            temperature: 0.7,
          },
        }),
      },
    );

    const result = await upstream.json().catch(() => ({}));
    if (!upstream.ok) {
      return json(
        {
          error: "Gemini request failed",
          status: upstream.status,
          details: result.error?.message || "Provider error",
        },
        502,
      );
    }

    const answer =
      result.candidates?.[0]?.content?.parts?.map((part) => part.text || "").join("") || "";

    return json({
      id: "openjarvis-cloud",
      object: "chat.completion",
      model,
      choices: [
        {
          index: 0,
          message: { role: "assistant", content: answer },
          finish_reason: "stop",
        },
      ],
    });
  },
};
