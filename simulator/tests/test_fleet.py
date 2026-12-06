import pytest

from simulator.fleet import Command, CommandError, Fleet


@pytest.fixture
def fleet() -> Fleet:
    return Fleet(["CAS-PRS-01", "TNG-CMP-01"], seed=42)


def test_every_machine_publishes_a_reading(fleet):
    assert set(fleet.step(5.0)) == {"CAS-PRS-01", "TNG-CMP-01"}


def test_commands_drive_one_machine(fleet):
    drift = '{"command": "drift", "machine": "CAS-PRS-01", "rate": 3}'
    assert "drifting +3" in fleet.apply(Command.parse(drift))
    assert fleet.machines["CAS-PRS-01"].drift_rate == 3

    fleet.apply(Command.parse(b'{"command": "stop", "machine": "tng-cmp-01"}'))  # casse ignorée
    assert not fleet.machines["TNG-CMP-01"].running

    fleet.apply(Command(command="restart", machine="TNG-CMP-01"))
    assert fleet.machines["TNG-CMP-01"].running

    fleet.apply(Command(command="reset", machine="CAS-PRS-01"))
    assert fleet.machines["CAS-PRS-01"].drift_rate == 0
    assert fleet.machines["CAS-PRS-01"].drift_offset == 0


def test_drift_defaults_to_two_degrees_per_minute(fleet):
    fleet.apply(Command(command="drift", machine="CAS-PRS-01"))
    assert fleet.machines["CAS-PRS-01"].drift_rate == 2


def test_accelerate_changes_the_time_scale(fleet):
    fleet.apply(Command.parse('{"command": "accelerate", "scale": 1440}'))
    readings = fleet.step(5.0)
    assert readings["TNG-CMP-01"].run_hours_delta == pytest.approx(2.0)

    fleet.apply(Command(command="accelerate"))
    assert fleet.time_scale == 1


@pytest.mark.parametrize(
    "payload",
    [
        "not json",
        "[]",
        '{"command": "explode", "machine": "CAS-PRS-01"}',
        '{"command": "stop"}',
        '{"command": "stop", "machine": "NOPE-01"}',
        '{"command": "drift", "machine": "CAS-PRS-01", "rate": "hot"}',
        '{"command": "accelerate", "scale": 0}',
    ],
)
def test_invalid_commands_are_refused(fleet, payload):
    with pytest.raises(CommandError):
        fleet.apply(Command.parse(payload))


def test_command_round_trip():
    command = Command(command="drift", machine="CAS-PRS-01", rate=2.5)
    assert Command.parse(command.to_json()) == command


def test_a_fleet_needs_machines():
    with pytest.raises(ValueError):
        Fleet([])
