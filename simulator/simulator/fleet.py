"""Parc de machines simulées et commandes de pilotage."""

from __future__ import annotations

import json
import random
from dataclasses import dataclass

from simulator.machine import Machine, Reading

COMMANDS = ("drift", "stop", "start", "restart", "reset", "accelerate")


class CommandError(ValueError):
    """Commande de pilotage invalide."""


@dataclass(frozen=True)
class Command:
    """Commande reçue sur le topic de contrôle ou par la CLI."""

    command: str
    machine: str | None = None
    rate: float | None = None
    scale: float | None = None

    @classmethod
    def parse(cls, payload: bytes | str) -> Command:
        try:
            data = json.loads(payload)
        except (ValueError, TypeError) as exc:
            raise CommandError(f"invalid JSON: {exc}") from exc
        if not isinstance(data, dict):
            raise CommandError("a command is a JSON object")
        command = data.get("command")
        if command not in COMMANDS:
            expected = ", ".join(COMMANDS)
            raise CommandError(f"unknown command {command!r}, expected one of {expected}")
        return cls(
            command=command,
            machine=data.get("machine"),
            rate=_number(data, "rate"),
            scale=_number(data, "scale"),
        )

    def to_json(self) -> str:
        data = {
            "command": self.command,
            "machine": self.machine,
            "rate": self.rate,
            "scale": self.scale,
        }
        return json.dumps({k: v for k, v in data.items() if v is not None})


def _number(data: dict, key: str) -> float | None:
    value = data.get(key)
    if value is None:
        return None
    if isinstance(value, bool) or not isinstance(value, int | float):
        raise CommandError(f"{key} must be a number")
    return float(value)


class Fleet:
    def __init__(self, codes: list[str], time_scale: float = 1.0, seed: int | None = None):
        if not codes:
            raise ValueError("at least one machine is required")
        self.machines: dict[str, Machine] = {code: Machine.create(code) for code in codes}
        self.time_scale = time_scale
        self.rng = random.Random(seed)

    def step(self, dt: float) -> dict[str, Reading]:
        return {code: m.step(dt, self.time_scale, self.rng) for code, m in self.machines.items()}

    def apply(self, command: Command) -> str:
        """Applique une commande ; renvoie un compte rendu pour le journal."""
        if command.command == "accelerate":
            scale = 1.0 if command.scale is None else command.scale
            if scale <= 0 or scale > 100_000:
                raise CommandError("scale must be in ]0, 100000]")
            self.time_scale = scale
            return f"time scale set to {scale:g}"
        machine = self._machine(command.machine)
        if command.command == "drift":
            rate = 2.0 if command.rate is None else command.rate
            machine.drift(rate)
            return f"{machine.code}: drifting {rate:+g} °C/min"
        if command.command == "stop":
            machine.stop()
            return f"{machine.code}: stopped"
        if command.command in ("start", "restart"):
            if command.command == "restart":
                machine.reset()  # redémarrage après réparation
            machine.start()
            return f"{machine.code}: running"
        machine.reset()
        return f"{machine.code}: drift cleared"

    def _machine(self, code: str | None) -> Machine:
        if not code:
            raise CommandError("this command needs a machine")
        machine = self.machines.get(code) or next(
            (m for c, m in self.machines.items() if c.lower() == code.lower()), None
        )
        if machine is None:
            raise CommandError(f"unknown machine {code!r}")
        return machine
