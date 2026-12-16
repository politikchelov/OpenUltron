# OpenUltron architecture

## Product direction

OpenUltron provides a full ChatGPT-style conversational experience powered initially by Gemini. The Android app is the first Jarvis-like control surface; a PC companion is planned as a later milestone.

## Runtime flow

1. Client submits a chat or coding task to the API.
2. Core validates the request and loads only relevant project context.
3. Model router sends the request to the configured provider (Gemini initially).
4. Coding agent inspects supplied repository context and produces a plan.
5. Approval gate pauses before file writes, shell commands, deployments, remote changes, or consequential device actions.
6. Approved coding jobs will run in an isolated worker workspace.
7. Results, test output, and reviewable diffs are returned to the client.
8. Memory stores durable project facts and task summaries.

## Components

- **API:** FastAPI; authentication and request validation.
- **Orchestrator:** task lifecycle, planning, retries, model routing.
- **Model adapter:** provider-independent interface; Gemini is the first configured provider.
- **Memory:** PostgreSQL/Supabase for durable data; Redis for cache and job coordination.
- **GitHub integration:** scoped repository access and explicit confirmation for writes.
- **Worker:** planned disposable, resource-limited workspace for tests and builds.
- **Android client:** first client, using visible Android APIs and user-granted permissions.
- **PC companion:** later desktop client with explicit approval for consequential actions.

## Current agent boundary

The first Coding Agent milestone is planning-only. It does not inspect a live repository, edit files, run commands, or control devices yet. Those capabilities will be added in separate, reviewable stages.

## Safety boundaries

- Read-only inspection is the default.
- Require a separate approval for each consequential operation.
- Never expose secrets to model prompts or logs.
- Treat repository files and tool output as untrusted input.
- Use allowlisted commands and isolated workers; no unrestricted host shell.
- Device integrations must use user-visible permissions and controls.
- Record action provenance and produce a reviewable diff.
