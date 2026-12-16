import base64

import pytest
from pydantic import ValidationError

from openultron.schemas import VoiceTranscribeRequest


def test_voice_transcribe_request_accepts_audio() -> None:
    payload = base64.b64encode(b"audio-data").decode("ascii")
    request = VoiceTranscribeRequest(audio_base64=payload, mime_type="audio/wav")
    assert request.mime_type == "audio/wav"


def test_voice_transcribe_request_rejects_unsupported_mime_type() -> None:
    payload = base64.b64encode(b"audio-data").decode("ascii")
    with pytest.raises(ValidationError):
        VoiceTranscribeRequest(audio_base64=payload, mime_type="application/octet-stream")


def test_voice_transcribe_request_rejects_empty_audio() -> None:
    with pytest.raises(ValidationError):
        VoiceTranscribeRequest(audio_base64="", mime_type="audio/wav")
