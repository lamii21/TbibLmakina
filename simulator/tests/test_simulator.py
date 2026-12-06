import json

from simulator.config import SimulatorSettings
from simulator.ctl import parse_args
from simulator.main import Simulator


class FakeClient:
    def __init__(self):
        self.published: list[tuple[str, str, int]] = []

    def reconnect_delay_set(self, **kwargs):
        pass

    def username_pw_set(self, username, password):
        self.credentials = (username, password)

    def publish(self, topic, data, qos=0):
        self.published.append((topic, data, qos))


def simulator(**overrides) -> tuple[Simulator, FakeClient]:
    client = FakeClient()
    settings = SimulatorSettings(machines="CAS-PRS-01,TNG-CMP-01", seed=1, **overrides)
    return Simulator(settings, client), client


def test_a_tick_publishes_one_qos1_message_per_machine():
    sim, client = simulator(mqtt_username="simulator", mqtt_password="secret")

    assert sim.tick(5.0) == 2
    topics = [topic for topic, _, _ in client.published]
    assert topics == [
        "tbiblmakina/equipment/CAS-PRS-01/telemetry",
        "tbiblmakina/equipment/TNG-CMP-01/telemetry",
    ]
    assert all(qos == 1 for _, _, qos in client.published)
    assert client.credentials == ("simulator", "secret")


def test_control_messages_change_the_published_values():
    sim, client = simulator()
    result = sim.handle_control(b'{"command": "accelerate", "scale": 1440}')
    assert result == "time scale set to 1440"
    assert sim.handle_control(b'{"command": "stop"}') is None  # invalide : ignorée

    sim.tick(5.0)
    data = json.loads(client.published[1][1])
    assert data["runHoursDelta"] == 2.0


def test_ctl_builds_commands():
    assert parse_args(["drift", "CAS-PRS-01", "--rate", "3"]).to_json() == (
        '{"command": "drift", "machine": "CAS-PRS-01", "rate": 3.0}'
    )
    assert parse_args(["accelerate", "--scale", "1440"]).scale == 1440
