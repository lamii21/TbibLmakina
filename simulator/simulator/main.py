"""Point d'entrée du simulateur IoT.

Squelette uniquement : la simulation des machines virtuelles (heures de marche,
température, dérives) sera implémentée avec le module préventif (EI-15).
"""

import logging

from simulator.config import SimulatorSettings

logger = logging.getLogger("simulator")


def main() -> None:
    logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(message)s")
    settings = SimulatorSettings()
    logger.info(
        "Simulateur prêt (broker %s:%s, préfixe '%s') — aucune machine simulée pour l'instant.",
        settings.mqtt_host,
        settings.mqtt_port,
        settings.topic_prefix,
    )


if __name__ == "__main__":
    main()
