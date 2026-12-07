import random

import pytest

from simulator.machine import AMBIENT_TEMPERATURE, Machine, profile_for


def quiet(code: str) -> Machine:
    machine = Machine.create(code)
    machine.profile = machine.profile.__class__(
        machine.profile.operating_temperature, machine.profile.cycles_per_minute, noise=0.0
    )
    return machine


def test_a_running_machine_counts_hours_and_cycles_in_real_time():
    machine = quiet("CAS-PRS-01")  # presse : 12 cycles/min
    reading = machine.step(5.0, 1.0, random.Random(1))

    assert reading.running
    assert reading.run_hours_delta == pytest.approx(5 / 3600, abs=1e-6)
    assert reading.cycles_delta == 1  # 12 × 5 / 60
    assert reading.temperature == pytest.approx(45.0, abs=0.1)


def test_fractional_cycles_are_carried_over():
    machine = quiet("TNG-INJ-01")  # 3 cycles/min : 0,25 cycle toutes les 5 s
    deltas = [machine.step(5.0, 1.0, random.Random(1)).cycles_delta for _ in range(8)]

    assert sum(deltas) == 2


def test_accelerated_mode_makes_counters_run_faster():
    machine = quiet("CAS-CMP-01")
    reading = machine.step(5.0, 1440.0, random.Random(1))  # 1 minute réelle = 1 jour

    assert reading.run_hours_delta == pytest.approx(2.0)  # 5 s × 1440 = 2 h
    assert reading.cycles_delta is None  # pas de compteur de cycles sur un compresseur


def test_a_stopped_machine_counts_nothing_and_cools_down():
    machine = quiet("CAS-CMP-01")
    machine.stop()
    for _ in range(120):  # 10 minutes
        reading = machine.step(5.0, 1.0, random.Random(1))

    assert reading.run_hours_delta == 0
    assert not reading.running
    assert reading.temperature < AMBIENT_TEMPERATURE + 2


def test_a_drift_heats_the_machine_until_it_is_reset():
    machine = quiet("CAS-PRS-01")
    machine.drift(3.0)  # °C par minute réelle
    for _ in range(120):  # 10 minutes
        reading = machine.step(5.0, 1.0, random.Random(1))

    assert reading.temperature == pytest.approx(45.0 + 30.0, abs=0.2)

    machine.reset()
    assert machine.step(5.0, 1.0, random.Random(1)).temperature == pytest.approx(45.0, abs=0.2)


def test_profiles_by_family():
    assert profile_for("CAS-PRS-02").cycles_per_minute == 12
    assert profile_for("TNG-ROB-01").operating_temperature == 42
    assert profile_for("UNKNOWN").cycles_per_minute is None


def test_negative_step_is_refused():
    with pytest.raises(ValueError):
        Machine.create("CAS-PRS-01").step(-1, 1.0, random.Random(1))
