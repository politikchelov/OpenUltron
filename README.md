# OpenUltron

**FULLY CREATED WITH CHATGPT AI.**

OpenUltron is an independent, open-source personal AI assistant with a Jarvis-like vision: Android first, then a PC companion. Gemini powers the assistant and coding-agent responses.

## Open source

OpenUltron is released under the **MIT License**. Anyone can fork it, modify it, use it in personal or commercial projects, and redistribute original or modified versions while preserving the license and copyright notice. You do not need permission from the original project to maintain your own fork.

- [MIT License](LICENSE)
- [Contributing guide](CONTRIBUTING.md)
- [Android app setup](android/README.md)

The public repository is the upstream project. Changes in someone's fork do not automatically change the upstream repository.

## Vision

- **ChatGPT AI:** the project is being designed and developed with help from ChatGPT AI.
- **Gemini inside:** Gemini currently powers chat, coding proposals, and voice services.
- **Ultron-inspired personality:** calm, analytical, confident, strategic, and occasionally dryly witty; an original assistant, not a copy of the movie character.
- **Jarvis-like control:** supported phone and computer actions use visible permissions and user confirmation.
- **Cloud-first hybrid:** demanding AI and coding work runs in the cloud to keep the phone lightweight.

## Current status

- FastAPI backend and Gemini chat integration.
- Original Ultron-inspired chat personality and explicit SQLite memory API.
- Gemini speech transcription and synthesis backend endpoints.
- Native Android Kotlin + Jetpack Compose app scaffold (not a WebView).
- Android chat connected to `/v1/chat`, memory toggle, device speech recognition and text-to-speech.
- Android Coding Tools panel connected to `/v1/agent/plan`.
- Read-only GitHub inspection and reviewable code proposals.
- Approval-gated GitHub apply endpoint: writes only to a new branch and opens a draft PR; it does not merge or run commands.
- Backend and Android CI workflows.

The Android app is an early development scaffold, not yet a release-ready APK. Live Gemini voice endpoints, authentication, HTTPS deployment, and production security still need verification.

## Voice and memory API

- `GET /v1/memory` — list saved memory.
- `POST /v1/memory` — save or update a key/value memory item.
- `DELETE /v1/memory/{key}` — delete a memory item.
- `POST /v1/voice/transcribe` — send a base64 audio payload and MIME type; returns recognized text.
- `POST /v1/voice/speak` — send text; returns base64 audio and its MIME type.
- `POST /v1/chat` — set `use_memory=false` to omit saved memory from the model context.

Memory is stored in a local SQLite file by default. Hosted deployments must mount persistent storage or configure a durable database. Do not expose this prototype backend publicly without authentication and access controls.

## Roadmap

1. **Assistant core:** personality, explicit memory, speech services — backend foundation implemented.
2. **Android + tools:** native chat and coding-plan interface scaffolded; next work is repository workflows, approved file tools, secure authentication, and richer voice integration.
3. **PC companion:** desktop app and approved computer workflows.
4. **Production hardening:** authenticated accounts, durable hosted database, isolated execution, monitoring, and deployment.

See [backend/README.md](backend/README.md) and [android/README.md](android/README.md) for setup.
