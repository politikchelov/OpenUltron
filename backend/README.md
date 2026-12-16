# OpenUltron backend

## Run locally

Requires Python 3.11+. From this directory:

```bash
python -m venv .venv
pip install -e ".[dev]"
cp .env.example .env
# Add Gemini key to MODEL_API_KEY in .env.
uvicorn openultron.main:app --reload
```

Gemini is configured by default through Google's OpenAI-compatible API:
- Base URL: https://generativelanguage.googleapis.com/v1beta/openai
- Default model: gemini-3.8-flash

Optional GitHub integration:
- Set GITHUB_TOKEN to a fine-grained token with read-only access to selected repositories.
- Public repositories can be inspected without a token, subject to GitHub rate limits.
- Never commit real API keys or tokens.

## API

- GET /health — liveness check.
- POST /v1/chat — chat with Gemini.
- POST /v1/agent/plan — create a coding-task plan from supplied context.
- POST /v1/agent/inspect — inspect repository metadata and a bounded set of source/docs files.
- POST /v1/agent/propose — fetch up to five selected source files and ask Gemini for a reviewable unified diff.

Example proposal body:

```json
{
  "repository": "owner/repository",
  "task": "Add input validation to the profile endpoint",
  "files": ["backend/src/routes/profile.py"]
}
```

The proposal endpoint is read-only. It returns the model explanation and extracts a unified diff only when the patch headers target the selected files. The response always has applied=false and approval_required=true. It does not write to GitHub, run commands, or test the patch. Applying a patch is a separate future milestone requiring explicit confirmation.
