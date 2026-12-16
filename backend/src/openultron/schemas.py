from typing import Literal

from pydantic import BaseModel, Field


class ChatMessage(BaseModel):
    role: Literal["system", "user", "assistant"]
    content: str = Field(min_length=1, max_length=20_000)


class ChatRequest(BaseModel):
    messages: list[ChatMessage] = Field(min_length=1, max_length=40)
    temperature: float = Field(default=0.2, ge=0.0, le=2.0)
    max_tokens: int | None = Field(default=None, ge=1, le=8192)


class ChatResponse(BaseModel):
    provider: str
    model: str
    content: str


class AgentPlanRequest(BaseModel):
    task: str = Field(min_length=3, max_length=8_000)
    project_context: str | None = Field(default=None, max_length=12_000)


class AgentPlanResponse(BaseModel):
    provider: str
    model: str
    plan: str
    execution_started: bool = False
    approval_required: bool = True


class AgentInspectRequest(BaseModel):
    repository: str = Field(min_length=3, max_length=201)


class AgentInspectResponse(BaseModel):
    repository: str
    default_branch: str
    description: str | None = None
    private: bool
    files_inspected: int
    project_context: str
    provider: str
    model: str
    plan: str
    execution_started: bool = False
    approval_required: bool = True


class AgentDiffRequest(BaseModel):
    repository: str = Field(min_length=3, max_length=201)
    task: str = Field(min_length=3, max_length=8_000)
    files: list[str] = Field(min_length=1, max_length=5)


class AgentDiffResponse(BaseModel):
    repository: str
    base_branch: str
    target_files: list[str]
    provider: str
    model: str
    proposal: str
    diff: str
    applied: bool = False
    approval_required: bool = True
