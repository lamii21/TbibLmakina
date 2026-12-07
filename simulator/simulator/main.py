"""Point d'entrée du simulateur IoT (EI-15) : 10 machines publient leur télémétrie toutes les 5 s.

Pilotage pendant la démo par le topic ``tbiblmakina/simulator/control`` (voir ``simulator.ctl``) :
dérive de température, arrêt, redémarrage, mode accéléré.
"""

from __future__ import annotations

import logging
import signal
import threading
import time

import paho.mqtt.client as mqtt
from paho.mqtt.enums import CallbackAPIVersion
from paho.mqtt.packettypes import PacketTypes
from paho.mqtt.properties import Properties

from simulator import payload
from simulator.config import SimulatorSettings
from simulator.fleet import Command, CommandError, Fleet

logger = logging.getLogger("simulator")


class Simulator:
    def __init__(self, settings: SimulatorSettings, client: mqtt.Client | None = None):
        self.settings = settings
        self.fleet = Fleet(settings.machine_codes(), settings.time_scale, settings.seed)
        self.lock = threading.Lock()
        self.stopped = threading.Event()
        self.client = client or mqtt.Client(
            CallbackAPIVersion.VERSION2, client_id=settings.client_id, protocol=mqtt.MQTTv5
        )
        if settings.mqtt_username:
            self.client.username_pw_set(settings.mqtt_username, settings.mqtt_password)
        self.client.reconnect_delay_set(min_delay=1, max_delay=30)
        self.client.on_connect = self._on_connect
        self.client.on_message = self._on_message

    def _on_connect(self, client, userdata, flags, reason_code, properties) -> None:
        if reason_code.is_failure:
            logger.error("Connexion MQTT refusée : %s", reason_code)
            return
        client.subscribe(self.settings.control_topic, qos=1)
        logger.info("Connecté à %s:%s, pilotage sur %s", self.settings.mqtt_host,
                    self.settings.mqtt_port, self.settings.control_topic)

    def _on_message(self, client, userdata, message) -> None:
        self.handle_control(message.payload)

    def handle_control(self, raw: bytes | str) -> str | None:
        try:
            command = Command.parse(raw)
            with self.lock:
                result = self.fleet.apply(command)
        except CommandError as exc:
            logger.warning("Commande ignorée : %s", exc)
            return None
        logger.info("Commande : %s", result)
        return result

    def tick(self, dt: float) -> int:
        """Un pas de simulation : publie une mesure par machine ; renvoie le nombre de messages."""
        with self.lock:
            readings = self.fleet.step(dt)
        for code, reading in readings.items():
            self.client.publish(self.settings.telemetry_topic(code), payload.build(reading), qos=1)
        return len(readings)

    def run(self) -> None:
        connect_properties = Properties(PacketTypes.CONNECT)
        connect_properties.SessionExpiryInterval = 0
        self.client.connect_async(self.settings.mqtt_host, self.settings.mqtt_port,
                                  properties=connect_properties)
        self.client.loop_start()
        interval = self.settings.publish_interval_seconds
        logger.info("%d machines, une mesure toutes les %g s, échelle de temps x%g",
                    len(self.fleet.machines), interval, self.fleet.time_scale)
        last = time.monotonic()
        try:
            while not self.stopped.wait(interval):
                now = time.monotonic()
                if self.client.is_connected():
                    self.tick(now - last)
                last = now
        finally:
            self.client.loop_stop()
            self.client.disconnect()


def main() -> None:
    logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(message)s")
    simulator = Simulator(SimulatorSettings())
    signal.signal(signal.SIGTERM, lambda *_: simulator.stopped.set())
    try:
        simulator.run()
    except KeyboardInterrupt:
        simulator.stopped.set()


if __name__ == "__main__":
    main()
