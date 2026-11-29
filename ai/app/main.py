from fastapi import FastAPI

from app.api.health import router as health_router
from app.config import get_settings


def create_app() -> FastAPI:
    settings = get_settings()
    app = FastAPI(
        title="TbibLmakina AI",
        description="Service IA d'aide à la décision (détection d'anomalies / risque de panne).",
        version=settings.version,
    )
    app.include_router(health_router)
    return app


app = create_app()
