"""Message de télémétrie publié pour une machine (contrat de l'ADR 0012)."""

from __future__ import annotations

import json
import uuid
from datetime import UTC, datetime

from simulator.machine import Reading


def build(
    reading: Reading, now: datetime | None = None, message_id: uuid.UUID | None = None
) -> str:
    """JSON {messageId, ts, running, runHoursDelta, cyclesDelta, temperature}.

    ``messageId`` rend le traitement idempotent côté API (redélivrance QoS 1) ; ``ts`` est l'heure
    réelle en UTC, même en mode accéléré.
    """
    ts = (now or datetime.now(UTC)).astimezone(UTC)
    data = {
        "messageId": str(message_id or uuid.uuid4()),
        "ts": ts.isoformat(timespec="milliseconds").replace("+00:00", "Z"),
        "running": reading.running,
        "runHoursDelta": reading.run_hours_delta,
        "temperature": reading.temperature,
    }
    if reading.cycles_delta is not None:
        data["cyclesDelta"] = reading.cycles_delta
    return json.dumps(data)
