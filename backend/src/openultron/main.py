from fastapi import FastAPI

from openultron.settings import settings

app = FastAPI(
    title=settings.app_name,
    version="0.1.0",
    description="Hybrid, coding-first AI assistant API.",
)


@app.get("/health", tags=["system"])
async def health() -> dict[str, str]:
    """Basic liveness endpoint for deployment health checks."""
    return {"status": "ok", "service": "openultron"}
