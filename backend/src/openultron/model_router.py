from __future__ import annotations

from typing import Any

import httpx

from openultron.schemas import ChatMessage
from openultron.settings import settings


class ModelNotConfiguredError(RuntimeError):
    pass


class ModelProviderError(RuntimeError):
    pass


class OpenAICompatibleProvider:
    """Adapter for providers exposing the OpenAI chat-completions API shape."""

    def __init__(self, base_url: str, api_key: str, model: str, timeout_seconds: float) -> None:
        self.base_url = base_url.rstrip("/")
        self.api_key = api_key
        self.model = model
        self.timeout_seconds = timeout_seconds

    async def complete(
        self, messages: list[ChatMessage], temperature: float, max_tokens: int
    ) -> str:
        payload: dict[str, Any] = {
            "model": self.model,
            "messages": [message.model_dump() for message in messages],
            "temperature": temperature,
            "max_tokens": max_tokens,
        }
        try:
            async with httpx.AsyncClient(timeout=self.timeout_seconds) as client:
                response = await client.post(
                    f"{self.base_url}/chat/completions",
                    json=payload,
                    headers={"Authorization": f"Bearer {self.api_key}"},
                )
                response.raise_for_status()
                data = response.json()
        except (httpx.HTTPError, ValueError) as exc:
            raise ModelProviderError("The configured model provider request failed.") from exc

        try:
            content = data["choices"][0]["message"]["content"]
        except (KeyError, IndexError, TypeError) as exc:
            raise ModelProviderError("The model provider returned an invalid response.") from exc

        if not isinstance(content, str) or not content.strip():
            raise ModelProviderError("The model provider returned an empty response.")
        return content


class ModelRouter:
    """Selects the configured provider; multi-provider policies can be added later."""

    def __init__(self) -> None:
        if not settings.model_base_url or not settings.model_api_key or not settings.model_name:
            raise ModelNotConfiguredError(
                "Configure MODEL_BASE_URL, MODEL_API_KEY, and MODEL_NAME."
            )
        self.provider = OpenAICompatibleProvider(
            base_url=settings.model_base_url,
            api_key=settings.model_api_key,
            model=settings.model_name,
            timeout_seconds=settings.model_timeout_seconds,
        )

    async def chat(
        self, messages: list[ChatMessage], temperature: float, max_tokens: int | None
    ) -> tuple[str, str]:
        content = await self.provider.complete(
            messages=messages,
            temperature=temperature,
            max_tokens=max_tokens or settings.model_max_tokens,
        )
        return self.provider.model, content
