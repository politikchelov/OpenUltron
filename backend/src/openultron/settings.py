from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    app_name: str = "OpenUltron"
    app_env: str = "development"
    host: str = "0.0.0.0"
    port: int = 8000
    model_base_url: str = "https://generativelanguage.googleapis.com/v1beta/openai"
    model_api_key: str | None = None
    model_name: str = "gemini-3.8-flash"
    model_timeout_seconds: float = 60.0
    model_max_tokens: int = 2048
    github_token: str | None = None
    agent_approval_token: str | None = None
    database_url: str | None = None
    redis_url: str | None = None
    memory_db_path: str = "./data/openultron-memory.sqlite3"
    voice_tts_model: str = "gemini-3.8-flash-tts"
    voice_transcription_model: str = "gemini-transcribe-1"
    voice_name: str = "Kore"

    model_config = SettingsConfigDict(env_file=".env", env_file_encoding="utf-8", extra="ignore")


settings = Settings()
