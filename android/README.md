# OpenUltron Android

Native Kotlin + Jetpack Compose companion app. It is not a WebView wrapper.

## Open in Android Studio

1. Open the `android/` directory.
2. Use JDK 17 and Android SDK 35.
3. Sync Gradle and run the `app` configuration.
4. Start the backend with `uvicorn openultron.main:app --host 0.0.0.0 --port 8000`.

The default backend URL is `http://10.0.2.2:8000` for the Android emulator. On a physical phone, set it to the computer's LAN IP and ensure both devices share a network.

## Included in this first native scaffold

- Native Compose chat connected to `POST /v1/chat`.
- Memory toggle for chat requests.
- Android speech recognition intent for voice input.
- Android TextToSpeech for reading assistant replies aloud.
- Coding tools panel connected to `POST /v1/agent/plan`.
- Editable backend URL.

This is an early development scaffold, not a release build. Configure HTTPS and backend authentication before exposing the server beyond a trusted development network. Voice recognition availability depends on the Android device's installed speech services.
