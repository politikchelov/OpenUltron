# OpenUltron

**FULLY CREATED WITH CHATGPT AI.**

OpenUltron is an independent personal AI assistant project with a Jarvis-like vision: Android first, then a PC companion. Gemini powers the assistant and coding-agent responses.

## Vision

- **ChatGPT AI:** the project is being designed and developed with help from ChatGPT AI.
- **Gemini inside:** Gemini currently powers chat, coding proposals, and voice services.
- **Ultron-inspired personality:** calm, analytical, confident, strategic, and occasionally dryly witty; an original assistant, not a copy of the movie character.
- **Jarvis-like control:** planned Android integrations for supported phone features, using visible permissions and user confirmation. A PC companion is planned later.
- **Cloud-first hybrid:** demanding AI and coding work runs in the cloud to keep the phone lightweight.

## Core principles

- Coding first: inspect repositories, plan changes, and generate reviewable code diffs.
- Human approval: file writes, shell commands, deployments, remote repository changes, and consequential device actions require explicit approval.
- Privacy and control: memory is explicitly user-managed; no covert monitoring or hidden device control.
- Secure by default: secrets stay in environment variables; use least-privilege tokens and isolated execution.

## Current status

- FastAPI backend and Gemini chat integration.
- Original Ultron-inspired chat personality.
- Explicit persistent memory API (SQLite): list, save/update, and delete memory items. Chat can use saved items; set `use_memory=false` to disable retrieval for a turn.
- Gemini speech-to-text endpoint using `gemini-transcribe-1`.
- Gemini text-to-speech endpoint using `gemini-3.8-flash-tts`.
- Read-only GitHub repository inspection and reviewable code proposal endpoints.
- Approval-gated GitHub apply endpoint: writes only to a new branch and opens a draft PR; it does not merge or run commands.
- CI and live Gemini voice calls still need verification in a deployed environment.

## Voice and memory API

- `GET /v1/memory` — list saved memory.
- `POST /v1/memory` — save or update a key/value memory item.
- `DELETE /v1/memory/{key}` — delete a memory item.
- `POST /v1/voice/transcribe` — send a base64 audio payload and MIME type; returns recognized text.
- `POST /v1/voice/speak` — send text; returns base64 WAV/audio and its MIME type.
- `POST /v1/chat` — set `use_memory` to false to omit saved memory from the model context.

Memory is stored in a local SQLite file by default. Hosted deployments must mount persistent storage or configure a durable database before relying on long-term memory. Do not expose this prototype backend publicly without adding user authentication and access controls.

## Roadmap

1. **Assistant core:** personality, explicit memory, speech transcription and synthesis (backend foundation implemented; integration tests and Android voice UI remain).
2. **Android + tools:** polished mobile interface, microphone/speaker integration, approved tools for files, coding, GitHub, and phone features.
3. **PC companion:** desktop app and approved computer workflows.
4. **Production hardening:** authenticated user accounts, durable hosted database, isolated execution, monitoring, and deployment.

See backend/README.md for setup.
