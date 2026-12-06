"""Configuration du simulateur, lue dans l'environnement (préfixe SIM_)."""

from pydantic_settings import BaseSettings, SettingsConfigDict

# Les 10 machines de la démo (codes de DemoDataSeeder).
DEFAULT_MACHINES = (
    "CAS-PRS-01,CAS-PRS-02,CAS-PRS-03,CAS-CMP-01,CAS-TRN-01,"
    "CAS-FRS-01,TNG-CMP-01,TNG-CMP-02,TNG-ROB-01,TNG-INJ-01"
)


class SimulatorSettings(BaseSettings):
    """Réglages du simulateur IoT (EI-15, ADR 0012)."""

    model_config = SettingsConfigDict(env_prefix="SIM_", env_file=".env", extra="ignore")

    mqtt_host: str = "localhost"
    mqtt_port: int = 1883
    mqtt_username: str | None = None
    mqtt_password: str | None = None
    client_id: str = "tbiblmakina-simulator"
    topic_prefix: str = "tbiblmakina"
    publish_interval_seconds: float = 5.0
    # Codes (ou qr_token) des équipements simulés, séparés par des virgules.
    machines: str = DEFAULT_MACHINES
    # Mode accéléré : 1440 = 1 minute réelle vaut 1 jour pour les compteurs. L'horodatage reste
    # l'heure réelle (l'API refuse un message daté dans le futur).
    time_scale: float = 1.0
    # Graine du bruit de mesure, pour rejouer une démo à l'identique.
    seed: int | None = None

    def machine_codes(self) -> list[str]:
        return [code.strip() for code in self.machines.split(",") if code.strip()]

    def telemetry_topic(self, machine: str) -> str:
        return f"{self.topic_prefix}/equipment/{machine}/telemetry"

    @property
    def control_topic(self) -> str:
        return f"{self.topic_prefix}/simulator/control"
