from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    app_name: str = "OpenUltron"
    app_env: str = "development"
    host: str = "0.0.0.0"
    port: int = 8000

    model_base_url: str | None = None
    model_api_key: str | None = None
    model_name: str | None = None

    database_url: str | None = None
    redis_url: str | None = None

    model_config = SettingsConfigDict(
        env_file=".env",
        env_file_encoding="utf-8",
        extra="ignore",
    )


settings = Settings()
