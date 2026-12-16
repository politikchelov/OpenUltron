from typing import Literal

from pydantic import BaseModel, Field


class ChatMessage(BaseModel):
    role: Literal["system", "user", "assistant"]
    content: str = Field(min_length=1, max_length=20_000)


class ChatRequest(BaseModel):
    messages: list[ChatMessage] = Field(min_length=1, max_length=40)
    temperature: float = Field(default=0.2, ge=0.0, le=2.0)
    max_tokens: int | None = Field(default=None, ge=1, le=8192)
    use_memory: bool = True


class ChatResponse(BaseModel):
    provider: str
    model: str
    content: str


class MemorySaveRequest(BaseModel):
    key: str = Field(min_length=1, max_length=80, pattern=r"^[a-zA-Z0-9_.-]+$")
    value: str = Field(min_length=1, max_length=2_000)


class MemoryItemResponse(BaseModel):
    key: str
    value: str
    updated_at: str


class VoiceSpeakRequest(BaseModel):
    text: str = Field(min_length=1, max_length=5_000)
    voice: str | None = Field(default=None, min_length=1, max_length=80)


class VoiceTranscribeRequest(BaseModel):
    audio_base64: str = Field(min_length=4, max_length=24_000_000)
    mime_type: Literal[
        "audio/wav",
        "audio/mpeg",
        "audio/mp3",
        "audio/ogg",
        "audio/flac",
        "audio/webm",
        "audio/mp4",
        "audio/aac",
    ]


class VoiceTranscribeResponse(BaseModel):
    transcript: str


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
    base_shas: dict[str, str] = Field(default_factory=dict)
    applied: bool = False
    approval_required: bool = True


class ApprovedFileChange(BaseModel):
    path: str = Field(min_length=1, max_length=500)
    base_sha: str = Field(pattern=r"^[0-9a-f]{40}$")
    content: str = Field(max_length=100_000)


class AgentApplyRequest(BaseModel):
    repository: str = Field(min_length=3, max_length=201)
    base_branch: str = Field(min_length=1, max_length=200)
    approval_token: str = Field(min_length=16, max_length=256)
    confirmation: str = Field(min_length=1, max_length=64)
    changes: list[ApprovedFileChange] = Field(min_length=1, max_length=5)


class AgentApplyResponse(BaseModel):
    repository: str
    branch: str
    pull_request_number: int
    pull_request_url: str
    state: str
    merged: bool = False
    changed_files: int
