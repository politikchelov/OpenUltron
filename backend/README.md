# OpenUltron backend

## Run locally

Requires Python 3.11+. From this directory:

```bash
python -m venv .venv
pip install -e ".[dev]"
cp .env.example .env
# Paste your Gemini API key into MODEL_API_KEY in .env.
uvicorn openultron.main:app --reload
```

Gemini is configured by default through Google's OpenAI-compatible API:
- Base URL: `https://generativelanguage.googleapis.com/v1beta/openai`
- Default model: `gemini-3.8-flash`

## API

- `GET /health` — liveness check.
- `POST /v1/chat` — chat with Gemini.
- `POST /v1/agent/plan` — create a coding-task plan. This endpoint is planning-only; it does not inspect repositories, edit files, run commands, or deploy.

Example body:

```json
{
  "messages": [
    { "role": "user", "content": "Explain Python decorators." }
  ]
}
```

The API key is read only from environment configuration. Never commit real keys.
Provider errors are sanitized before being returned to clients.
