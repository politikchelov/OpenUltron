from fastapi import FastAPI, HTTPException

from openultron.model_router import ModelNotConfiguredError, ModelProviderError, ModelRouter
from openultron.schemas import ChatRequest, ChatResponse
from openultron.settings import settings

app = FastAPI(
    title=settings.app_name,
    version="0.2.0",
    description="Hybrid, coding-first AI assistant API.",
)


@app.get("/health", tags=["system"])
async def health() -> dict[str, str]:
    return {"status": "ok", "service": "openultron"}


@app.post("/v1/chat", response_model=ChatResponse, tags=["ai"])
async def chat(request: ChatRequest) -> ChatResponse:
    try:
        router = ModelRouter()
        model, content = await router.chat(
            messages=request.messages,
            temperature=request.temperature,
            max_tokens=request.max_tokens,
        )
    except ModelNotConfiguredError as exc:
        raise HTTPException(status_code=503, detail=str(exc)) from exc
    except ModelProviderError as exc:
        raise HTTPException(status_code=502, detail=str(exc)) from exc

    return ChatResponse(provider="openai-compatible", model=model, content=content)
