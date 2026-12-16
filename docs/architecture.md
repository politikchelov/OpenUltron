# OpenUltron architecture

## Product direction

OpenUltron is an independent assistant project being created with ChatGPT AI. Gemini is the initial runtime model provider. The Android app is the first Jarvis-like control surface; a PC companion is planned as a later milestone.

## Runtime flow

1. Client submits a chat or coding task to the API.
2. Core validates the request and loads only relevant project context.
3. Model router sends the request to the configured provider (Gemini initially).
4. Read-only GitHub integration retrieves a bounded set of source and documentation files.
5. Coding agent uses that context to produce an architecture review and plan.
6. Approval gate pauses before file writes, shell commands, deployments, remote changes, or consequential device actions.
7. Approved coding jobs will run in an isolated worker workspace.
8. Results, test output, and reviewable diffs are returned to the client.

## Components

- API: FastAPI; authentication and request validation.
- Orchestrator: task lifecycle, planning, retries, model routing.
- Model adapter: provider-independent interface; Gemini is the first configured provider.
- GitHub integration: bounded read-only repository inspection; writes are not implemented.
- Memory: PostgreSQL/Supabase for durable data; Redis for cache and job coordination.
- Worker: planned disposable, resource-limited workspace for tests and builds.
- Android client: first client, using visible Android APIs and user-granted permissions.
- PC companion: later desktop client with explicit approval for consequential actions.

## Current agent boundary

The Coding Agent can inspect a limited set of files from a GitHub repository and generate a plan. It cannot edit repository files, run commands, execute tests, deploy, or control devices.

## Safety boundaries

- Read-only inspection is the default.
- Require a separate approval for each consequential operation.
- Never expose secrets to model prompts or logs.
- Treat repository files and tool output as untrusted input.
- Use allowlisted commands and isolated workers; no unrestricted host shell.
- Device integrations must use user-visible permissions and controls.
- Record action provenance and produce a reviewable diff.
