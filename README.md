# OpenUltron

A hybrid, coding-first AI assistant inspired by the futuristic AI aesthetic of sci-fi — built as an original project.

## Vision

OpenUltron combines a cloud-based AI core with a lightweight Android client planned for a later phase. The phone acts as a thin client; model inference and coding workloads run in the cloud.

## Core principles

- **Hybrid brain:** provider-independent model adapter; Gemini is the initial cloud provider.
- **Coding first:** inspect repositories, plan changes, propose diffs, run tests in isolated workspaces, and report results.
- **Human approval:** never write files, run shell commands, deploy, or modify remote repositories without explicit approval.
- **Project memory:** store project context and task history separately from model prompts.
- **Secure by default:** secrets stay in environment variables; least-privilege tokens; isolated execution.

## Current status

- FastAPI backend scaffold and health endpoint.
- Chat API with Gemini configured through Google's OpenAI-compatible endpoint.
- Environment-based model configuration; no API keys committed.
- Request validation, sanitized provider errors, initial tests, and GitHub Actions CI workflow.
- CI and live model calls still need to be run in a deployed environment.

## Planned phases

1. **Coding agent:** read-only repository inspection, planning, approval-gated diffs.
2. **Memory and jobs:** PostgreSQL/Supabase and Redis.
3. **Isolated execution:** disposable worker for tests and builds.
4. **Cloud deployment:** Railway or another cloud host.
5. **Android client:** polished mobile UI with cloud-first execution and optional local mode.

## Repository layout

- `backend/` — FastAPI service and model adapter.
- `docs/` — architecture and security decisions.
- `.github/workflows/` — automated checks.

See `backend/README.md` for setup.
