from simulator.config import SimulatorSettings


def test_defaults():
    settings = SimulatorSettings()

    assert settings.mqtt_port == 1883
    assert settings.topic_prefix == "tbiblmakina"
    assert settings.publish_interval_seconds == 5.0
    assert settings.time_scale == 1.0
    assert len(settings.machine_codes()) == 10


def test_reads_environment(monkeypatch):
    monkeypatch.setenv("SIM_MQTT_HOST", "mosquitto")
    monkeypatch.setenv("SIM_MQTT_PORT", "11883")
    monkeypatch.setenv("SIM_MACHINES", " CAS-PRS-01, TNG-ROB-01 ,")
    monkeypatch.setenv("SIM_TIME_SCALE", "1440")

    settings = SimulatorSettings()

    assert settings.mqtt_host == "mosquitto"
    assert settings.mqtt_port == 11883
    assert settings.machine_codes() == ["CAS-PRS-01", "TNG-ROB-01"]
    assert settings.time_scale == 1440


def test_topics_follow_the_api_contract():
    settings = SimulatorSettings()

    assert settings.telemetry_topic("CAS-PRS-01") == "tbiblmakina/equipment/CAS-PRS-01/telemetry"
    assert settings.control_topic == "tbiblmakina/simulator/control"
