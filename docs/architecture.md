# OpenUltron architecture

## Runtime flow

1. Client submits a chat or coding task to the API.
2. Core validates the request and loads only relevant project context.
3. Model router sends the request to the configured provider (Gemini initially).
4. Coding agent inspects repository context and produces a plan.
5. Approval gate pauses before any write, shell command, deployment, or remote mutation.
6. Approved jobs run in an isolated worker workspace.
7. Results, test output, and reviewable diffs are returned to the client.
8. Memory stores durable project facts and task summaries.

## Components

- **API:** FastAPI; authentication and request validation.
- **Orchestrator:** task lifecycle, planning, retries, model routing.
- **Model adapter:** provider-independent interface; never hard-code a provider into agent logic.
- **Memory:** PostgreSQL/Supabase for durable data; Redis for cache and job coordination.
- **GitHub integration:** scoped repository access and explicit confirmation for writes.
- **Worker:** disposable, resource-limited workspace for tests and builds.
- **Android client (later):** lightweight UI; cloud remains the default compute target.

## Safety boundaries

- Read-only inspection is the default.
- Require a separate approval for each consequential operation.
- Never expose secrets to model prompts or logs.
- Treat repository files and tool output as untrusted input.
- Use allowlisted commands and isolated workers; no unrestricted host shell.
- Record action provenance and produce a reviewable diff.
