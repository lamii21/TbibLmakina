#!/bin/sh
# Crée les comptes MQTT et l'ACL à partir de l'environnement (.env), puis lance Mosquitto (ADR 0012).
# Accès anonyme refusé : l'API ne fait que lire la télémétrie, le simulateur ne fait que la publier
# et lire/écrire son topic de pilotage.
set -eu

API_USER="${MQTT_API_USERNAME:-api}"
SIM_USER="${MQTT_SIMULATOR_USERNAME:-simulator}"
RUNTIME=/mosquitto/runtime

mkdir -p "$RUNTIME"
rm -f "$RUNTIME/passwd"
mosquitto_passwd -c -b "$RUNTIME/passwd" "$API_USER" "${MQTT_API_PASSWORD:-change-me-mqtt-api}"
mosquitto_passwd -b "$RUNTIME/passwd" "$SIM_USER" "${MQTT_SIMULATOR_PASSWORD:-change-me-mqtt-simulator}"

cat > "$RUNTIME/acl" <<ACL
user $API_USER
topic read tbiblmakina/equipment/+/telemetry

user $SIM_USER
topic write tbiblmakina/equipment/+/telemetry
topic readwrite tbiblmakina/simulator/control
ACL

chown -R mosquitto:mosquitto "$RUNTIME"
chmod 0700 "$RUNTIME"
chmod 0600 "$RUNTIME/passwd" "$RUNTIME/acl"

exec /docker-entrypoint.sh mosquitto -c /mosquitto/config/mosquitto.conf
