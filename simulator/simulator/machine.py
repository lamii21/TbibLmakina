"""Modèle d'une machine virtuelle : heures de marche, cycles et température."""

from __future__ import annotations

import math
import random
from dataclasses import dataclass, field

AMBIENT_TEMPERATURE = 24.0
# Constante de temps thermique (s) : la température rejoint sa cible en quelques minutes.
THERMAL_TIME_CONSTANT = 120.0


@dataclass(frozen=True)
class Profile:
    """Caractéristiques d'une famille de machines."""

    operating_temperature: float
    cycles_per_minute: float | None
    noise: float = 0.3


# Profil par famille, déduit du code (XXX-FAM-NN). Températures nominales de DemoDataSeeder.
PROFILES: dict[str, Profile] = {
    "PRS": Profile(operating_temperature=45.0, cycles_per_minute=12.0),
    "CMP": Profile(operating_temperature=78.0, cycles_per_minute=None),
    "TRN": Profile(operating_temperature=45.0, cycles_per_minute=None),
    "FRS": Profile(operating_temperature=48.0, cycles_per_minute=None),
    "ROB": Profile(operating_temperature=42.0, cycles_per_minute=6.0),
    "INJ": Profile(operating_temperature=55.0, cycles_per_minute=3.0),
}
DEFAULT_PROFILE = Profile(operating_temperature=50.0, cycles_per_minute=None)


def profile_for(code: str) -> Profile:
    parts = code.upper().split("-")
    return PROFILES.get(parts[1], DEFAULT_PROFILE) if len(parts) >= 2 else DEFAULT_PROFILE


@dataclass(frozen=True)
class Reading:
    """Mesures d'un pas de simulation : incréments des compteurs, température absolue."""

    running: bool
    run_hours_delta: float
    cycles_delta: int | None
    temperature: float


@dataclass
class Machine:
    code: str
    profile: Profile
    running: bool = True
    temperature: float = 0.0
    # Dérive (°C par minute réelle) et écart déjà accumulé : simule un roulement qui chauffe.
    drift_rate: float = 0.0
    drift_offset: float = 0.0
    _cycle_remainder: float = field(default=0.0, repr=False)

    @classmethod
    def create(cls, code: str) -> Machine:
        profile = profile_for(code)
        return cls(code=code, profile=profile, temperature=profile.operating_temperature)

    def step(self, dt: float, time_scale: float, rng: random.Random) -> Reading:
        """Avance de ``dt`` secondes réelles ; les compteurs vont ``time_scale`` fois plus vite."""
        if dt < 0:
            raise ValueError("dt must be positive")
        target = self.profile.operating_temperature if self.running else AMBIENT_TEMPERATURE
        approach = 1 - math.exp(-dt / THERMAL_TIME_CONSTANT)
        self.temperature += (target - self.temperature) * approach
        if self.drift_rate:
            self.drift_offset += self.drift_rate * dt / 60.0

        simulated = dt * time_scale
        run_hours = simulated / 3600.0 if self.running else 0.0
        cycles: int | None = None
        if self.profile.cycles_per_minute is not None:
            exact = self._cycle_remainder + (
                self.profile.cycles_per_minute * simulated / 60.0 if self.running else 0.0
            )
            cycles = int(exact)
            self._cycle_remainder = exact - cycles
        noise = rng.gauss(0.0, self.profile.noise)
        return Reading(
            running=self.running,
            run_hours_delta=round(run_hours, 6),
            cycles_delta=cycles,
            temperature=round(self.temperature + self.drift_offset + noise, 1),
        )

    def stop(self) -> None:
        self.running = False

    def start(self) -> None:
        self.running = True

    def drift(self, rate: float) -> None:
        self.drift_rate = rate

    def reset(self) -> None:
        """Fin de la dérive : la machine est « réparée »."""
        self.drift_rate = 0.0
        self.drift_offset = 0.0
