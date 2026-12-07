"""Pilotage du simulateur pendant une démo.

Exemples ::

    python -m simulator.ctl drift CAS-PRS-01 --rate 3     # la température monte de 3 °C/min
    python -m simulator.ctl reset CAS-PRS-01              # fin de la dérive
    python -m simulator.ctl stop TNG-CMP-01               # arrêt de la machine
    python -m simulator.ctl restart TNG-CMP-01            # redémarrage (dérive effacée)
    python -m simulator.ctl accelerate --scale 1440       # 1 minute = 1 jour pour les compteurs
    python -m simulator.ctl accelerate --scale 1          # retour au temps réel

Dans Docker : ``docker compose exec simulator python -m simulator.ctl drift CAS-PRS-01``.
"""

from __future__ import annotations

import argparse

import paho.mqtt.client as mqtt
from paho.mqtt.enums import CallbackAPIVersion

from simulator.config import SimulatorSettings
from simulator.fleet import COMMANDS, Command


def parse_args(argv: list[str] | None = None) -> Command:
    parser = argparse.ArgumentParser(
        prog="python -m simulator.ctl", description="Pilotage du simulateur IoT"
    )
    parser.add_argument("command", choices=COMMANDS)
    parser.add_argument("machine", nargs="?", help="code de la machine (sauf accelerate)")
    parser.add_argument("--rate", type=float, help="dérive en °C par minute (drift, défaut 2)")
    parser.add_argument(
        "--scale", type=float, help="échelle de temps (accelerate, 1440 = 1 min pour 1 jour)"
    )
    args = parser.parse_args(argv)
    if args.command != "accelerate" and not args.machine:
        parser.error(f"{args.command} needs a machine code")
    return Command(command=args.command, machine=args.machine, rate=args.rate, scale=args.scale)


def main(argv: list[str] | None = None) -> None:
    command = parse_args(argv)
    settings = SimulatorSettings()
    client = mqtt.Client(CallbackAPIVersion.VERSION2, client_id=f"{settings.client_id}-ctl",
                         protocol=mqtt.MQTTv5)
    if settings.mqtt_username:
        client.username_pw_set(settings.mqtt_username, settings.mqtt_password)
    client.connect(settings.mqtt_host, settings.mqtt_port)
    client.loop_start()
    client.publish(settings.control_topic, command.to_json(), qos=1).wait_for_publish(timeout=10)
    client.loop_stop()
    client.disconnect()
    print(f"Envoyé sur {settings.control_topic} : {command.to_json()}")


if __name__ == "__main__":
    main()
