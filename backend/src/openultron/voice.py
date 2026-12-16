from __future__ import annotations

import base64
import binascii

import httpx

from openultron.settings import settings


class VoiceProviderError(RuntimeError):
    pass


async def _generate(model: str, body: dict) -> dict:
    if not settings.model_api_key:
        raise VoiceProviderError("Configure MODEL_API_KEY to use voice features.")
    url = f"https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent"
    try:
        async with httpx.AsyncClient(timeout=90.0) as client:
            response = await client.post(
                url,
                params={"key": settings.model_api_key},
                json=body,
            )
            response.raise_for_status()
            data = response.json()
    except (httpx.HTTPError, ValueError) as exc:
        raise VoiceProviderError("The Gemini voice request failed.") from exc
    if not isinstance(data, dict):
        raise VoiceProviderError("Gemini returned an invalid voice response.")
    return data


async def synthesize_speech(text: str, voice: str | None = None) -> tuple[str, str]:
    body = {
        "contents": [{"role": "user", "parts": [{
            "text": text,
            "speechMetadata": {
                "style": "A calm, low, measured, confident synthetic assistant voice. "
                         "Clear Russian pronunciation, controlled pace, subtle dry wit."
            },
        }]}],
        "generationConfig": {
            "responseModalities": ["AUDIO"],
            "speechConfig": {"voiceConfig": {"voice": voice or settings.voice_name}},
        },
    }
    data = await _generate(settings.voice_tts_model, body)
    try:
        parts = data["candidates"][0]["content"]["parts"]
        audio = next(part["inlineData"] for part in parts if "inlineData" in part)
        encoded = audio["data"]
        mime_type = audio.get("mimeType", "audio/wav")
        base64.b64decode(encoded, validate=True)
    except (KeyError, IndexError, StopIteration, TypeError, binascii.Error) as exc:
        raise VoiceProviderError("Gemini returned no usable speech audio.") from exc
    return encoded, mime_type


async def transcribe_audio(audio_base64: str, mime_type: str) -> str:
    try:
        audio_bytes = base64.b64decode(audio_base64, validate=True)
    except (binascii.Error, ValueError) as exc:
        raise ValueError("audio_base64 must contain valid base64 audio.") from exc
    if not audio_bytes:
        raise ValueError("Audio payload is empty.")
    body = {
        "contents": [{
            "role": "user",
            "parts": [{"inlineData": {"mimeType": mime_type, "data": audio_base64}}],
        }],
        "generationConfig": {
            "audioTranscriptionConfig": {"mode": "SMART"},
        },
    }
    data = await _generate(settings.voice_transcription_model, body)
    try:
        parts = data["candidates"][0]["content"]["parts"]
        transcript = " ".join(part["text"].strip() for part in parts if part.get("text"))
    except (KeyError, IndexError, TypeError) as exc:
        raise VoiceProviderError("Gemini returned an invalid transcription.") from exc
    if not transcript.strip():
        raise VoiceProviderError("Gemini could not transcribe the supplied audio.")
    return transcript.strip()
