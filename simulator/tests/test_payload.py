import json
import uuid
from datetime import UTC, datetime

from simulator import payload
from simulator.machine import Reading


def test_payload_follows_the_api_contract():
    reading = Reading(running=True, run_hours_delta=0.001389, cycles_delta=1, temperature=47.2)
    message_id = uuid.uuid4()
    now = datetime(2026, 12, 6, 10, 15, 5, tzinfo=UTC)
    data = json.loads(payload.build(reading, now, message_id))

    assert data == {
        "messageId": str(message_id),
        "ts": "2026-12-06T10:15:05.000Z",
        "running": True,
        "runHoursDelta": 0.001389,
        "cyclesDelta": 1,
        "temperature": 47.2,
    }


def test_machines_without_cycles_omit_the_field_and_ids_are_unique():
    reading = Reading(running=False, run_hours_delta=0.0, cycles_delta=None, temperature=30.0)
    first = json.loads(payload.build(reading))
    second = json.loads(payload.build(reading))

    assert "cyclesDelta" not in first
    assert first["messageId"] != second["messageId"]
    assert first["ts"].endswith("Z")
