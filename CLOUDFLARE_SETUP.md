# Cloudflare deployment

This repository includes a lightweight Cloudflare Workers Gemini gateway at `cloudflare/worker.js`.

Important: this gateway is not the complete Stanford OpenJarvis Python runtime. Cloudflare Workers run JavaScript/TypeScript, so this endpoint provides a cloud-hosted Gemini chat API compatible with a simple OpenAI-style `/v1/chat/completions` request. Running the full Python agent requires a separate compatible compute runtime.

## Worker

- Name: `openjarvis-cloud`
- URL: `https://openjarvis-cloud.debarchanguchhait.workers.dev`
- Health: `GET /health`
- Chat: `POST /v1/chat/completions`
- Model: `gemini-2.5-flash`

## Required secrets

In Cloudflare Dashboard → Workers & Pages → `openjarvis-cloud` → Settings → Variables and Secrets, add these as **Secret** values:

- `GOOGLE_API_KEY`: your Gemini API key.
- `OPENJARVIS_API_KEY`: a long, unique bearer token you create and keep private.

Never put either value in GitHub or in chat. The chat endpoint requires:
`Authorization: Bearer YOUR_OPENJARVIS_API_KEY`

The health endpoint is public and does not reveal secrets.

## Example request

```bash
curl -X POST https://openjarvis-cloud.debarchanguchhait.workers.dev/v1/chat/completions \
  -H "Authorization: Bearer YOUR_OPENJARVIS_API_KEY" \
  -H "Content-Type: application/json" \
  -d '{"messages":[{"role":"user","content":"Hello"}]}'
```

Cloudflare Workers do not sleep like a free web dyno, but no provider guarantees 100% uptime. Gemini usage remains subject to Google's quotas and pricing.
