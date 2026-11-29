from functools import lru_cache

from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    """Configuration du service IA, lue depuis les variables d'environnement (préfixe AI_)."""

    model_config = SettingsConfigDict(env_prefix="AI_", env_file=".env", extra="ignore")

    service_name: str = "tbiblmakina-ai"
    version: str = "0.1.0"
    # Répertoire où sont stockés les modèles entraînés (joblib).
    models_dir: str = "models_store"


@lru_cache
def get_settings() -> Settings:
    return Settings()
