# OpenUltron

**A full ChatGPT-style AI assistant experience, powered by Gemini on the inside.** OpenUltron is designed as a personal Jarvis-like assistant: first on Android, with a desktop/PC companion planned next.

It is an independent product with its own identity and interface; it is not an OpenAI or ChatGPT product.

## Vision

- **ChatGPT-style conversation:** natural chat, persistent project context, and a coding-focused assistant.
- **Gemini brain:** Gemini is the initial cloud model provider behind the assistant.
- **Jarvis-like control:** the Android app is planned to manage supported phone features through visible, permission-based integrations. A PC companion is planned for a later phase.
- **Cloud-first hybrid:** demanding AI and coding work runs in the cloud, keeping the phone lightweight. Optional local capabilities may be added later.

## Core principles

- **Coding first:** inspect repositories, plan changes, propose diffs, run tests in isolated workspaces, and report results.
- **Human approval:** file writes, shell commands, deployments, remote repository changes, and consequential device actions require explicit approval.
- **Privacy and control:** no covert monitoring, hidden control, or unrestricted device access.
- **Secure by default:** secrets stay in environment variables; least-privilege tokens; isolated execution.

## Current status

- FastAPI backend and health endpoint.
- Chat API configured for Gemini through Google's OpenAI-compatible endpoint.
- Planning-only Coding Agent endpoint at `POST /v1/agent/plan`.
- Request validation, sanitized provider errors, initial tests, and GitHub Actions CI workflow.
- CI and live model calls still need to be run in a deployed environment.

## Roadmap

1. **Coding Agent:** repository inspection, actionable plans, reviewable diffs, approval-gated edits.
2. **Android assistant:** chat UI, voice interaction, and permission-based phone integrations.
3. **PC companion:** desktop app and approved computer workflows.
4. **Memory and jobs:** PostgreSQL/Supabase and Redis.
5. **Isolated execution and cloud deployment:** safe workers for tests and builds.

## Repository layout

- `backend/` — FastAPI service, Gemini adapter, and agent planning.
- `docs/` — architecture and security decisions.
- `.github/workflows/` — automated checks.

See `backend/README.md` for setup.
