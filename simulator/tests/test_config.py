from simulator.config import SimulatorSettings


def test_defaults():
    settings = SimulatorSettings()

    assert settings.mqtt_port == 1883
    assert settings.topic_prefix == "tbiblmakina"


def test_reads_environment(monkeypatch):
    monkeypatch.setenv("SIM_MQTT_HOST", "mosquitto")
    monkeypatch.setenv("SIM_MQTT_PORT", "11883")

    settings = SimulatorSettings()

    assert settings.mqtt_host == "mosquitto"
    assert settings.mqtt_port == 11883


def test_topic_format():
    settings = SimulatorSettings()

    assert settings.topic("rabat", "presse-01", "temperature") == (
        "tbiblmakina/rabat/presse-01/temperature"
    )
