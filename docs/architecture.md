# OpenUltron architecture

## Product direction

OpenUltron is an independent assistant project being created with ChatGPT AI. Gemini is the initial runtime model provider. The Android app is the first Jarvis-like control surface; a PC companion is planned as a later milestone.

## Runtime flow

1. Client submits a chat or coding task to the API.
2. Core validates the request and loads only relevant project context.
3. Model router sends the request to the configured provider (Gemini initially).
4. Read-only GitHub integration retrieves a bounded set of source and documentation files.
5. Coding agent produces an architecture review, implementation plan, or proposed unified diff.
6. The proposed diff is returned for human review; it is never applied automatically.
7. A future approval gate will require explicit confirmation before repository writes, shell commands, deployments, or consequential device actions.
8. Approved coding jobs are planned to run in an isolated worker workspace.

## Components

- API: FastAPI; authentication and request validation.
- Orchestrator: task lifecycle, planning, model routing.
- Model adapter: provider-independent interface; Gemini is the first configured provider.
- GitHub integration: bounded read-only repository inspection and selected-file retrieval.
- Coding agent: plan generation and reviewable diff proposals; patch application is not implemented.
- Memory: PostgreSQL/Supabase for durable data; Redis for cache and job coordination.
- Worker: planned disposable, resource-limited workspace for tests and builds.
- Android client: first client, using visible Android APIs and user-granted permissions.
- PC companion: later desktop client with explicit approval for consequential actions.

## Current agent boundary

The Coding Agent can inspect a limited set of GitHub files and generate a proposed unified diff. It cannot apply patches, write to GitHub, run commands, execute tests, deploy, or control devices.

## Safety boundaries

- Read-only inspection and proposal generation are the default.
- Require separate explicit approval before any consequential operation.
- Never expose secrets to model prompts or logs.
- Treat repository files and tool output as untrusted input.
- Use allowlisted commands and isolated workers; no unrestricted host shell.
- Device integrations must use user-visible permissions and controls.
- Record action provenance and produce a reviewable diff.
