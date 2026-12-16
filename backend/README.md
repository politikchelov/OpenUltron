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
- POST /v1/agent/inspect — read repository metadata and a bounded set of source/docs files, then ask Gemini for an architecture review and next-step plan.

Example inspect body:

```json
{
  "repository": "owner/repository"
}
```

Repository inspection is read-only. It skips environment files, secrets, dependency folders, and GitHub workflow files; limits the number and size of files; and never writes to GitHub. Planning does not edit files, run commands, or deploy. Those capabilities require later milestones and explicit approval.
