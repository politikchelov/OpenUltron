from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    app_name: str = "OpenUltron"
    app_env: str = "development"
    host: str = "0.0.0.0"
    port: int = 8000

    # Any OpenAI-compatible chat completions endpoint can be configured here.
    model_base_url: str | None = None
    model_api_key: str | None = None
    model_name: str | None = None
    model_timeout_seconds: float = 60.0
    model_max_tokens: int = 2048

    database_url: str | None = None
    redis_url: str | None = None

    model_config = SettingsConfigDict(
        env_file=".env",
        env_file_encoding="utf-8",
        extra="ignore",
    )


settings = Settings()
