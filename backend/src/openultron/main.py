from fastapi import FastAPI, HTTPException

from openultron.agent import build_plan_messages
from openultron.model_router import ModelNotConfiguredError, ModelProviderError, ModelRouter
from openultron.schemas import (
    AgentPlanRequest,
    AgentPlanResponse,
    ChatRequest,
    ChatResponse,
)
from openultron.settings import settings

app = FastAPI(
    title=settings.app_name,
    version="0.4.0",
    description="ChatGPT-style assistant experience powered by Gemini, with a coding-first agent.",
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

    return ChatResponse(provider="gemini", model=model, content=content)


@app.post("/v1/agent/plan", response_model=AgentPlanResponse, tags=["coding-agent"])
async def plan_agent_task(request: AgentPlanRequest) -> AgentPlanResponse:
    try:
        router = ModelRouter()
        model, plan = await router.chat(
            messages=build_plan_messages(request.task, request.project_context),
            temperature=0.2,
            max_tokens=1800,
        )
    except ModelNotConfiguredError as exc:
        raise HTTPException(status_code=503, detail=str(exc)) from exc
    except ModelProviderError as exc:
        raise HTTPException(status_code=502, detail=str(exc)) from exc

    return AgentPlanResponse(
        provider="gemini",
        model=model,
        plan=plan,
        execution_started=False,
        approval_required=True,
    )
