import hmac
import re

from fastapi import FastAPI, HTTPException

from openultron.agent import build_diff_messages, build_plan_messages
from openultron.github_inspector import (
    GitHubInspectionError,
    fetch_selected_repository_files,
    inspect_github_repository,
)
from openultron.github_writer import GitHubWriteError, apply_changes_as_pull_request
from openultron.model_router import ModelNotConfiguredError, ModelProviderError, ModelRouter
from openultron.schemas import (
    AgentApplyRequest,
    AgentApplyResponse,
    AgentDiffRequest,
    AgentDiffResponse,
    AgentInspectRequest,
    AgentInspectResponse,
    AgentPlanRequest,
    AgentPlanResponse,
    ChatRequest,
    ChatResponse,
)
from openultron.settings import settings

app = FastAPI(
    title=settings.app_name,
    version="0.7.0",
    description="ChatGPT-AI-created personal assistant, powered by Gemini.",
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


@app.post("/v1/agent/inspect", response_model=AgentInspectResponse, tags=["coding-agent"])
async def inspect_agent_repository(request: AgentInspectRequest) -> AgentInspectResponse:
    try:
        inspection = await inspect_github_repository(
            repository=request.repository,
            token=settings.github_token,
        )
    except ValueError as exc:
        raise HTTPException(status_code=422, detail=str(exc)) from exc
    except GitHubInspectionError as exc:
        raise HTTPException(status_code=502, detail=str(exc)) from exc

    project_context = "\n\n".join(
        f"FILE: {item['path']}\n{item['content']}"
        for item in inspection["files"]
    )
    task = (
        "Inspect this repository and explain its architecture, identify the most important "
        "implementation opportunities, and recommend the next safe coding milestone. "
        "Do not claim to change files or run tests."
    )
    try:
        router = ModelRouter()
        model, plan = await router.chat(
            messages=build_plan_messages(task, project_context),
            temperature=0.2,
            max_tokens=2200,
        )
    except ModelNotConfiguredError as exc:
        raise HTTPException(status_code=503, detail=str(exc)) from exc
    except ModelProviderError as exc:
        raise HTTPException(status_code=502, detail=str(exc)) from exc

    return AgentInspectResponse(
        repository=inspection["repository"],
        default_branch=inspection["default_branch"],
        description=inspection["description"],
        private=inspection["private"],
        files_inspected=inspection["files_inspected"],
        project_context=project_context,
        provider="gemini",
        model=model,
        plan=plan,
        execution_started=False,
        approval_required=True,
    )


@app.post("/v1/agent/propose", response_model=AgentDiffResponse, tags=["coding-agent"])
async def propose_agent_change(request: AgentDiffRequest) -> AgentDiffResponse:
    try:
        selected = await fetch_selected_repository_files(
            repository=request.repository,
            paths=request.files,
            token=settings.github_token,
        )
    except ValueError as exc:
        raise HTTPException(status_code=422, detail=str(exc)) from exc
    except GitHubInspectionError as exc:
        raise HTTPException(status_code=502, detail=str(exc)) from exc

    files_context = "\n\n".join(
        f"FILE: {item['path']} (blob {item.get('sha')})\n{item['content']}"
        for item in selected["files"]
    )
    try:
        router = ModelRouter()
        model, proposal = await router.chat(
            messages=build_diff_messages(request.task, files_context),
            temperature=0.1,
            max_tokens=5000,
        )
    except ModelNotConfiguredError as exc:
        raise HTTPException(status_code=503, detail=str(exc)) from exc
    except ModelProviderError as exc:
        raise HTTPException(status_code=502, detail=str(exc)) from exc

    match = re.search(r"```diff\s*(.*?)\s*```", proposal, flags=re.DOTALL | re.IGNORECASE)
    diff = match.group(1).strip() if match else ""
    if diff:
        diff_paths = re.findall(r"^(?:--- a/|\+\+\+ b/)(.+)$", diff, flags=re.MULTILINE)
        allowed_paths = {item["path"] for item in selected["files"]}
        if (
            not ("--- a/" in diff and "+++ b/" in diff)
            or not diff_paths
            or any(path.strip() not in allowed_paths for path in diff_paths)
        ):
            diff = ""

    return AgentDiffResponse(
        repository=selected["repository"],
        base_branch=selected["default_branch"],
        target_files=[item["path"] for item in selected["files"]],
        provider="gemini",
        model=model,
        proposal=proposal,
        diff=diff,
        base_shas={item['path']: item['sha'] for item in selected['files'] if item.get('sha')},
        applied=False,
        approval_required=True,
    )


@app.post("/v1/agent/apply", response_model=AgentApplyResponse, tags=["coding-agent"])
async def apply_agent_change(request: AgentApplyRequest) -> AgentApplyResponse:
    configured_token = settings.agent_approval_token
    if not configured_token or not hmac.compare_digest(request.approval_token, configured_token):
        raise HTTPException(status_code=403, detail="Agent approval authentication failed.")
    try:
        result = await apply_changes_as_pull_request(
            repository=request.repository,
            base_branch=request.base_branch,
            changes=[item.model_dump() for item in request.changes],
            confirmation=request.confirmation,
            token=settings.github_token,
        )
    except ValueError as exc:
        raise HTTPException(status_code=422, detail=str(exc)) from exc
    except GitHubWriteError as exc:
        raise HTTPException(status_code=502, detail=str(exc)) from exc

    return AgentApplyResponse(**result)
