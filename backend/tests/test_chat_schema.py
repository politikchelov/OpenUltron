import pytest
from pydantic import ValidationError

from openultron.schemas import ChatRequest


def test_chat_request_accepts_user_message() -> None:
    request = ChatRequest(messages=[{"role": "user", "content": "Hello"}])
    assert request.messages[0].content == "Hello"
    assert request.temperature == 0.2


def test_chat_request_rejects_empty_messages() -> None:
    with pytest.raises(ValidationError):
        ChatRequest(messages=[])


def test_chat_request_rejects_unknown_role() -> None:
    with pytest.raises(ValidationError):
        ChatRequest(messages=[{"role": "tool", "content": "unexpected"}])
