# OpenUltron backend

## Run locally

Requires Python 3.11+. From this directory:

```bash
python -m venv .venv
pip install -e ".[dev]"
cp .env.example .env
# Set MODEL_BASE_URL, MODEL_API_KEY, and MODEL_NAME in .env.
uvicorn openultron.main:app --reload
```

## API

- `GET /health` — liveness check.
- `POST /v1/chat` — chat with the configured OpenAI-compatible provider.

Example body:

```json
{
  "messages": [
    {"role": "user", "content": "Explain Python decorators."}
  ]
}
```

The API key is read only from environment configuration. Never commit real keys.
Provider errors are sanitized before being returned to clients.
