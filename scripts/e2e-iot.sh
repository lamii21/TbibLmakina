#!/usr/bin/env bash
# Test de bout en bout du préventif et de l'IoT (phase 4, EI-15), sur une pile Docker lancée avec
# le profil « iot » (simulateur) et des données de démo fraîches (./scripts/demo-reset.sh --yes) :
#
#   1. mode accéléré du simulateur (1 minute = 1 jour) : la vidange du compresseur CAS-CMP-01,
#      due dans 48 h de marche, génère automatiquement un OT préventif (génération toutes les
#      minutes en profil demo) ;
#   2. dérive de température de la presse CAS-PRS-01 : une alerte NEW apparaît, la responsable
#      du site est notifiée, prend en compte l'alerte et crée une DI (source IOT) ;
#   3. fin de la dérive : l'alerte prise en compte passe RESOLVED.
#
# Le simulateur est remis en temps réel à la fin, même en cas d'échec.
# Prérequis : curl, python, docker compose (COMPOSE_PROJECT_NAME pour une pile isolée).
# Usage : ./scripts/e2e-iot.sh [PUBLIC_HOST]   (défaut : valeur de .env, sinon localhost)
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
cd "$root"

env_value() {
  local value="${!1:-}"
  if [ -z "$value" ] && [ -f .env ]; then
    value="$(grep -E "^[[:space:]]*$1=" .env | tail -n 1 | cut -d= -f2- | tr -d '\r' || true)"
  fi
  printf '%s' "${value:-$2}"
}

HOST="${1:-$(env_value PUBLIC_HOST localhost)}"
WEB_PORT="$(env_value WEB_PORT 3000)"
PASSWORD="$(env_value DEMO_PASSWORD 'Demo@2026!')"
BASE="http://$HOST:$WEB_PORT/api"
COMPRESSOR="CAS-CMP-01"
PRESS="CAS-PRS-01"

PY="$(command -v python3 || command -v python)"
tmp="$(mktemp -d)"

ctl() { docker compose exec -T simulator python -m simulator.ctl "$@" > /dev/null; }
cleanup() {
  ctl accelerate --scale 1 || true
  ctl reset "$PRESS" || true
  rm -rf "$tmp"
}
trap cleanup EXIT

step() { printf '\n== %s\n' "$*"; }
ok() { printf '   OK  %s\n' "$*"; }
fail() { printf '   ECHEC  %s\n' "$*" >&2; exit 1; }
json() { "$PY" -c "import json,sys; d=json.load(open(sys.argv[1], encoding='utf-8')); print($2)" "$1"; }
call() {
  local auth=()
  [ "$3" != "-" ] && auth=(-H "Authorization: Bearer $3")
  local body=()
  [ "$4" != "-" ] && body=(-H "Content-Type: application/json" --data "$4")
  curl -s -o "$5" -w '%{http_code}' -X "$1" "${auth[@]}" "${body[@]}" "$BASE$2"
}
expect() { [ "$1" = "$2" ] || { cat "$4" >&2; fail "$3 : HTTP $1 (attendu $2)"; }; ok "$3"; }
# wait_for <secondes> <description> <commande…> : réessaie toutes les 5 s.
wait_for() {
  local timeout="$1" what="$2"
  shift 2
  local start=$SECONDS
  until "$@"; do
    [ $((SECONDS - start)) -ge "$timeout" ] && fail "$what : rien après ${timeout} s"
    sleep 5
  done
  ok "$what ($((SECONDS - start)) s)"
}

step "Pile et simulateur ($BASE)"
expect "$(call GET /health - - "$tmp/h.json")" 200 "API joignable" "$tmp/h.json"
[ -n "$(docker compose ps -q simulator)" ] || fail "simulateur arrêté : docker compose --profile iot up -d"
ok "simulateur en marche"
expect "$(call POST /auth/login - "{\"email\":\"khadija.benjelloun@atlas-demo.test\",\"password\":\"$PASSWORD\"}" "$tmp/mg.json")" 200 \
  "Khadija (responsable Casablanca) connectée" "$tmp/mg.json"
MG=$(json "$tmp/mg.json" "d['accessToken']")

step "Préventif par compteur : $COMPRESSOR en mode accéléré"
expect "$(call GET "/equipment?q=$COMPRESSOR" "$MG" - "$tmp/eq.json")" 200 "équipement" "$tmp/eq.json"
CMP=$(json "$tmp/eq.json" "d['content'][0]['id']")
expect "$(call GET "/equipment/$CMP/preventive-plans" "$MG" - "$tmp/p.json")" 200 "plans de l'équipement" "$tmp/p.json"
PLAN=$(json "$tmp/p.json" "[p['id'] for p in d if p['triggerType']=='METER'][0]")
open_preventive() {
  call GET "/preventive-plans/$PLAN/work-orders" "$MG" - "$tmp/wo.json" > /dev/null
  [ "$(json "$tmp/wo.json" "sum(1 for w in d if w['status'] in ('NEW','PLANNED','IN_PROGRESS','WAITING_PARTS'))")" = "1" ]
}
if open_preventive; then fail "un OT préventif est déjà ouvert : lancer ./scripts/demo-reset.sh --yes"; fi
ok "aucun OT ouvert pour la vidange (échéance : +48 h de marche)"
ctl accelerate --scale 1440
ok "simulateur accéléré (1 minute = 1 jour)"
wait_for 300 "OT préventif généré automatiquement" open_preventive
ok "OT $(json "$tmp/wo.json" "[w['number'] for w in d if w['status'] in ('NEW','PLANNED')][0]")"
ctl accelerate --scale 1

step "Alerte de température : dérive de $PRESS"
expect "$(call GET "/equipment?q=$PRESS" "$MG" - "$tmp/eq2.json")" 200 "équipement" "$tmp/eq2.json"
PRS=$(json "$tmp/eq2.json" "d['content'][0]['id']")
ctl drift "$PRESS" --rate 30
ok "dérive de +30 °C/min (seuil 60 °C)"
open_alert() {
  call GET "/alerts?equipmentId=$PRS&status=NEW" "$MG" - "$tmp/al.json" > /dev/null
  [ "$(json "$tmp/al.json" "d['totalElements']")" -ge 1 ]
}
wait_for 180 "alerte NEW" open_alert
ALERT=$(json "$tmp/al.json" "d['content'][0]['id']")
ok "pic $(json "$tmp/al.json" "d['content'][0]['peakValue']") °C, seuil $(json "$tmp/al.json" "d['content'][0]['threshold']") °C"
expect "$(call GET "/notifications?unreadOnly=true&size=50" "$MG" - "$tmp/n.json")" 200 "notifications" "$tmp/n.json"
[ "$(json "$tmp/n.json" "sum(1 for n in d['content'] if n['entityId']=='$ALERT' and n['type']=='ALERT_RAISED')")" = "1" ] \
  || fail "notification ALERT_RAISED absente"
ok "notification ALERT_RAISED reçue"
expect "$(call POST "/alerts/$ALERT/acknowledge" "$MG" - "$tmp/ack.json")" 200 "alerte prise en compte" "$tmp/ack.json"
expect "$(call POST "/alerts/$ALERT/work-request" "$MG" '{"urgency":"HIGH","equipmentStopped":false}' "$tmp/di.json")" 201 \
  "DI créée depuis l'alerte" "$tmp/di.json"
[ "$(json "$tmp/di.json" "d['source']")" = "IOT" ] || fail "la DI doit avoir la source IOT"
ok "DI $(json "$tmp/di.json" "d['number']") (source IOT)"

step "Fin de la dérive : résolution automatique"
ctl reset "$PRESS"
resolved() {
  call GET "/alerts/$ALERT" "$MG" - "$tmp/a.json" > /dev/null
  [ "$(json "$tmp/a.json" "d['status']")" = "RESOLVED" ]
}
wait_for 120 "alerte RESOLVED" resolved

printf '\nScénario IoT de la phase 4 : OK\n'
