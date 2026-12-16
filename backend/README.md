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
- Read-only endpoints need a fine-grained token with repository Contents: Read access for private repositories.
- The apply endpoint needs Contents: Read and write plus Pull requests: Read and write.
- Public repositories can be inspected without a token, subject to GitHub rate limits.
- Never commit real API keys or tokens.

## API

- GET /health — liveness check.
- POST /v1/chat — chat with Gemini.
- POST /v1/agent/plan — create a coding-task plan from supplied context.
- POST /v1/agent/inspect — inspect repository metadata and a bounded set of source/docs files.
- POST /v1/agent/propose — fetch up to five selected source files and ask Gemini for a reviewable unified diff.
- POST /v1/agent/apply — apply explicitly approved full-file contents to a new branch and open a draft pull request.
- POST /v1/agent/apply — apply explicitly approved full-file contents to a new branch and open a draft pull request.

Example proposal body:

```json
{
  "repository": "owner/repository",
  "task": "Add input validation to the profile endpoint",
  "files": ["backend/src/routes/profile.py"]
}
```

Example apply body (send only after reviewing the proposal and its base blob SHAs):

```json
{
  "repository": "owner/repository",
  "base_branch": "main",
  "confirmation": "APPLY TO NEW BRANCH",
  "changes": [
    {
      "path": "backend/src/routes/profile.py",
      "base_sha": "the-40-character-blob-sha-from-the-proposal-stage",
      "content": "complete reviewed replacement file content"
    }
  ]
}
```

The apply endpoint requires the exact confirmation phrase, validates safe source paths and expected blob SHAs, rechecks all files before writing, creates a separate branch, and opens a draft PR. It never writes to the default branch, merges, runs shell commands, or claims tests passed. A failed operation may leave an incomplete temporary branch; no PR is reported unless GitHub confirms its creation.

The apply endpoint requires both the private approval token and the exact confirmation phrase `APPLY TO NEW BRANCH`. It checks expected file blob SHAs, writes only to a separate branch, and opens a draft PR. It never writes to the default branch, merges, or runs shell commands. A failed operation may leave an incomplete temporary branch.
