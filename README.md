# OpenUltron

**FULLY CREATED WITH CHATGPT AI.**

OpenUltron is an independent personal AI assistant project with a Jarvis-like vision: Android first, then a PC companion. Gemini is the initial cloud model connected inside the app.

## Vision

- **ChatGPT AI:** the project is being designed and developed with help from ChatGPT AI.
- **Gemini inside:** Gemini currently powers backend chat and coding-agent responses.
- **Jarvis-like control:** planned Android integrations for supported phone features, using visible permissions and user confirmation. A PC companion is planned later.
- **Cloud-first hybrid:** demanding AI and coding work runs in the cloud to keep the phone lightweight.

## Core principles

- Coding first: inspect repositories, plan changes, and generate reviewable code diffs.
- Human approval: file writes, shell commands, deployments, remote repository changes, and consequential device actions require explicit approval.
- Privacy and control: no covert monitoring or hidden device control.
- Secure by default: secrets stay in environment variables; use least-privilege tokens and isolated execution.

## Current status

- FastAPI backend and health endpoint.
- Gemini chat integration configured.
- Planning-only Coding Agent.
- Read-only GitHub repository inspection endpoint at POST /v1/agent/inspect.
- Code proposal endpoint at POST /v1/agent/propose.
- Approval-gated GitHub apply endpoint at POST /v1/agent/apply. It writes only to a new branch and opens a draft PR; it does not merge or run commands.
- CI and live model calls still need to be verified in a deployed environment.

## Roadmap

1. Coding Agent: repository inspection, reviewable diffs, approval-gated patch application, isolated test execution.
2. Android assistant: chat UI, voice interaction, and permission-based phone integrations.
3. PC companion: desktop app and approved computer workflows.
4. Memory and jobs: PostgreSQL/Supabase and Redis.
5. Isolated execution and cloud deployment.

See backend/README.md for setup.
