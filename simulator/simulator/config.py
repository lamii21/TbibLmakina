from pydantic_settings import BaseSettings, SettingsConfigDict


class SimulatorSettings(BaseSettings):
    """Configuration du simulateur, lue depuis les variables d'environnement (préfixe SIM_)."""

    model_config = SettingsConfigDict(env_prefix="SIM_", env_file=".env", extra="ignore")

    mqtt_host: str = "localhost"
    mqtt_port: int = 1883
    # Racine des topics : tbiblmakina/<site>/<equipement>/<mesure>
    topic_prefix: str = "tbiblmakina"
    publish_interval_seconds: float = 5.0

    def topic(self, site: str, equipment: str, measure: str) -> str:
        return f"{self.topic_prefix}/{site}/{equipment}/{measure}"
