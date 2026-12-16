# OpenUltron

A hybrid, coding-first AI assistant inspired by the futuristic AI aesthetic of sci-fi — built as an original project.

## Vision

OpenUltron combines a cloud-based AI core with a lightweight Android client planned for a later phase. The phone acts as a thin client; model inference and coding workloads run in the cloud.

## Core principles

- **Hybrid brain:** provider-independent model adapter; switch between hosted and local-compatible model endpoints.
- **Coding first:** inspect repositories, plan changes, propose diffs, run tests in isolated workspaces, and report results.
- **Human approval:** never write files, run shell commands, deploy, or modify remote repositories without explicit approval.
- **Project memory:** store project context and task history separately from model prompts.
- **Secure by default:** secrets stay in environment variables; least-privilege tokens; isolated execution.

## Planned architecture

- `backend/` — FastAPI service and API layer.
- `core/` — orchestration, model routing, task state.
- `memory/` — project memory and retrieval.
- `integrations/` — GitHub and provider adapters.
- `workers/` — isolated coding and test jobs.
- `android/` — future lightweight mobile client.

## Development status

**Phase 0 — foundation:** repository and architecture.
**Phase 1 — cloud core:** API, model adapter, health endpoint, configuration.
**Phase 2 — coding agent:** read-only repository inspection, plans, approval-gated changes.
**Phase 3 — memory and queues:** PostgreSQL/Supabase and Redis.
**Phase 4 — deployment:** Railway or another cloud host.
**Phase 5 — Android local/hybrid client.**

## Quick start

The backend scaffold is being prepared. See `backend/README.md` for setup instructions once the first API slice is in place.

## License

License to be selected before public distribution.
