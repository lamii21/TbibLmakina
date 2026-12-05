#!/usr/bin/env bash
# Test de bout en bout de la phase 3, par le même chemin que le téléphone sur le Wi-Fi :
# http://PUBLIC_HOST:3000/api (nginx), jamais le port 8080 de l'API.
#
#   1. l'API n'est pas joignable directement sur PUBLIC_HOST:8080 (publiée sur 127.0.0.1) ;
#   2. l'opérateur OP-0001 se connecte par matricule + PIN, résout un QR, crée une DI
#      « machine arrêtée » avec photo ;
#   3. la responsable (Khadija) voit la notification et la DI, la transforme en OT affecté ;
#   4. le technicien (Hamza) démarre, saisit son temps et son rapport, termine avec l'heure de
#      remise en marche ; la responsable clôture ; l'équipement est de nouveau « en marche ».
#
# Prérequis : docker compose up -d avec le profil demo (données de démo fraîches :
# ./scripts/demo-reset.sh --yes), curl, et python (lecture du JSON).
# Usage : ./scripts/e2e-phase3.sh [PUBLIC_HOST]   (défaut : valeur de .env, sinon localhost)
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
cd "$root"

# Une variable d'environnement prime sur .env (ex. API_PORT=18080 ./scripts/e2e-phase3.sh).
env_value() {
  local value="${!1:-}"
  if [ -z "$value" ] && [ -f .env ]; then
    value="$(grep -E "^[[:space:]]*$1=" .env | tail -n 1 | cut -d= -f2- | tr -d '\r' || true)"
  fi
  printf '%s' "${value:-$2}"
}

HOST="${1:-$(env_value PUBLIC_HOST localhost)}"
# Ports de la pile testée (variables d'environnement ou .env).
WEB_PORT="$(env_value WEB_PORT 3000)"
API_PORT="$(env_value API_PORT 8080)"
PIN="$(env_value DEMO_PIN 4739)"
PASSWORD="$(env_value DEMO_PASSWORD 'Demo@2026!')"
BASE="http://$HOST:$WEB_PORT/api"
EQUIPMENT_CODE="CAS-PRS-03"

PY="$(command -v python3 || command -v python)"
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT

step() { printf '\n== %s\n' "$*"; }
ok() { printf '   OK  %s\n' "$*"; }
fail() { printf '   ECHEC  %s\n' "$*" >&2; exit 1; }

# json <fichier> <expression python sur d>
json() { "$PY" -c "import json,sys; d=json.load(open(sys.argv[1], encoding='utf-8')); print($2)" "$1"; }

# Textes ASCII dans les corps JSON : le curl.exe de Windows n'envoie pas les arguments en UTF-8.
# call <méthode> <chemin> <jeton|-> <corps|-> <fichier de sortie> ; renvoie le code HTTP
call() {
  local auth=()
  [ "$3" != "-" ] && auth=(-H "Authorization: Bearer $3")
  local body=()
  [ "$4" != "-" ] && body=(-H "Content-Type: application/json" --data "$4")
  curl -s -o "$5" -w '%{http_code}' -X "$1" "${auth[@]}" "${body[@]}" -H "X-Client: mobile" "$BASE$2"
}

expect() { [ "$1" = "$2" ] || { cat "$4" >&2; fail "$3 : HTTP $1 (attendu $2)"; }; ok "$3"; }

now_iso() { "$PY" -c "import datetime,sys; print((datetime.datetime.now(datetime.timezone.utc)+datetime.timedelta(minutes=int(sys.argv[1]))).strftime('%Y-%m-%dT%H:%M:%SZ'))" "$1"; }

step "Accès réseau ($BASE)"
code=$(curl -s -o "$tmp/h.json" -w '%{http_code}' "$BASE/health") || true
expect "$code" 200 "API joignable par nginx sur le port $WEB_PORT" "$tmp/h.json"
if [ "$HOST" != "localhost" ] && [ "$HOST" != "127.0.0.1" ]; then
  if curl -s -m 3 -o /dev/null "http://$HOST:$API_PORT/api/health"; then
    fail "le port $API_PORT de l'API répond sur $HOST : il doit être publié sur 127.0.0.1 seulement"
  fi
  ok "port $API_PORT fermé sur $HOST (API publiée sur 127.0.0.1)"
fi

step "Opérateur : connexion matricule + PIN"
expect "$(call POST /auth/pin-login - "{\"employeeNumber\":\"OP-0001\",\"pin\":\"$PIN\"}" "$tmp/op.json")" 200 \
  "OP-0001 connecté" "$tmp/op.json"
OP=$(json "$tmp/op.json" "d['accessToken']")
expect "$(call GET /auth/me "$OP" - "$tmp/me.json")" 200 "profil" "$tmp/me.json"
[ "$(json "$tmp/me.json" "','.join(d['roles'])")" = "OPERATOR" ] || fail "la session PIN doit être limitée à OPERATOR"
ok "session PIN limitée à OPERATOR"

step "Opérateur : scan du QR de $EQUIPMENT_CODE et DI « machine arrêtée »"
expect "$(call GET "/equipment?q=$EQUIPMENT_CODE" "$OP" - "$tmp/eq.json")" 200 "recherche de l'équipement" "$tmp/eq.json"
QR=$(json "$tmp/eq.json" "d['content'][0]['qrToken']")
EQ=$(json "$tmp/eq.json" "d['content'][0]['id']")
expect "$(call GET "/equipment/by-qr/$QR" "$OP" - "$tmp/qr.json")" 200 "QR résolu" "$tmp/qr.json"
OBSERVED=$(now_iso -30)
expect "$(call POST /work-requests "$OP" "{\"qrToken\":\"$QR\",\"description\":\"Fuite d'huile (test e2e)\",\"urgency\":\"HIGH\",\"equipmentStopped\":true,\"observedAt\":\"$OBSERVED\"}" "$tmp/di.json")" 201 \
  "DI créée" "$tmp/di.json"
DI=$(json "$tmp/di.json" "d['id']")
ok "numéro $(json "$tmp/di.json" "d['number']")"
printf '\x89PNG\r\n\x1a\n\0\0\0\rIHDR\0\0\0\1\0\0\0\1' > "$tmp/photo.png"
# Chemin relatif : le curl.exe de Windows ne traduit pas /tmp dans « file=@… ».
code=$(cd "$tmp" && curl -s -o ph.json -w '%{http_code}' -H "Authorization: Bearer $OP" \
  -F "file=@photo.png;type=image/png" "$BASE/work-requests/$DI/photos")
expect "$code" 201 "photo jointe" "$tmp/ph.json"
expect "$(call GET "/equipment/$EQ" "$OP" - "$tmp/st.json")" 200 "lecture de l'état" "$tmp/st.json"
[ "$(json "$tmp/st.json" "d['status']")" = "DOWN" ] || fail "l'équipement devrait être DOWN"
ok "équipement en panne (DOWN)"

step "Responsable : notification et transformation en OT"
expect "$(call POST /auth/login - "{\"email\":\"khadija.benjelloun@atlas-demo.test\",\"password\":\"$PASSWORD\"}" "$tmp/mg.json")" 200 \
  "Khadija connectée" "$tmp/mg.json"
MG=$(json "$tmp/mg.json" "d['accessToken']")
expect "$(call GET "/notifications?unreadOnly=true&size=50" "$MG" - "$tmp/n.json")" 200 "notifications" "$tmp/n.json"
[ "$(json "$tmp/n.json" "sum(1 for n in d['content'] if n['entityId']=='$DI')")" = "1" ] || fail "notification de la DI absente"
ok "notification WORK_REQUEST_CREATED reçue"
expect "$(call GET "/work-requests/$DI" "$MG" - "$tmp/di2.json")" 200 "DI visible dans la boîte de réception" "$tmp/di2.json"
VERSION=$(json "$tmp/di2.json" "d['version']")
expect "$(call GET /technicians "$MG" - "$tmp/t.json")" 200 "techniciens" "$tmp/t.json"
TECH=$(json "$tmp/t.json" "[t['id'] for t in d if t['name']=='Hamza Ouazzani'][0]")
expect "$(call POST "/work-requests/$DI/convert" "$MG" "{\"type\":\"CORRECTIVE\",\"plannedStart\":\"$(now_iso 5)\",\"estimatedMinutes\":60,\"technicianIds\":[\"$TECH\"],\"version\":$VERSION}" "$tmp/cv.json")" 200 \
  "DI transformée en OT" "$tmp/cv.json"
WO=$(json "$tmp/cv.json" "d['workOrder']['id']")

step "Technicien : exécution"
expect "$(call POST /auth/login - "{\"email\":\"hamza.ouazzani@atlas-demo.test\",\"password\":\"$PASSWORD\"}" "$tmp/tc.json")" 200 \
  "Hamza connecté" "$tmp/tc.json"
TC=$(json "$tmp/tc.json" "d['accessToken']")
wo_version() { call GET "/work-orders/$WO" "$TC" - "$tmp/wo.json" > /dev/null; json "$tmp/wo.json" "d['summary']['version']"; }
expect "$(call POST "/work-orders/$WO/transitions" "$TC" "{\"to\":\"IN_PROGRESS\",\"version\":$(wo_version)}" "$tmp/s1.json")" 200 \
  "OT démarré" "$tmp/s1.json"
expect "$(call POST "/work-orders/$WO/labor" "$TC" "{\"startedAt\":\"$(now_iso -25)\",\"finishedAt\":\"$(now_iso -1)\"}" "$tmp/l.json")" 200 \
  "temps saisi" "$tmp/l.json"
expect "$(call GET /failure-codes "$TC" - "$tmp/fc.json")" 200 "codes de panne" "$tmp/fc.json"
CAUSE=$(json "$tmp/fc.json" "[c['id'] for c in d if c['type']=='CAUSE'][0]")
REMEDY=$(json "$tmp/fc.json" "[c['id'] for c in d if c['type']=='REMEDY'][0]")
expect "$(call PUT "/work-orders/$WO/report" "$TC" "{\"causeCodeId\":\"$CAUSE\",\"remedyCodeId\":\"$REMEDY\",\"actionReport\":\"Joint remplace (test e2e)\",\"version\":$(wo_version)}" "$tmp/r.json")" 200 \
  "rapport saisi" "$tmp/r.json"
expect "$(call POST "/work-orders/$WO/transitions" "$TC" "{\"to\":\"DONE\",\"machineRestartedAt\":\"$(now_iso 0)\",\"version\":$(wo_version)}" "$tmp/s2.json")" 200 \
  "OT terminé avec l'heure de remise en marche" "$tmp/s2.json"
ok "temps d'arrêt : $(json "$tmp/s2.json" "d['downtimeMinutes']") min"

step "Responsable : clôture"
call GET "/work-orders/$WO" "$MG" - "$tmp/wo.json" > /dev/null
expect "$(call POST "/work-orders/$WO/transitions" "$MG" "{\"to\":\"CLOSED\",\"version\":$(json "$tmp/wo.json" "d['summary']['version']")}" "$tmp/s3.json")" 200 \
  "OT clôturé" "$tmp/s3.json"
expect "$(call GET "/equipment/$EQ" "$MG" - "$tmp/st.json")" 200 "lecture de l'état" "$tmp/st.json"
[ "$(json "$tmp/st.json" "d['status']")" = "RUNNING" ] || fail "l'équipement devrait être RUNNING"
ok "équipement de nouveau en marche (RUNNING)"

printf '\nParcours de bout en bout réussi par %s\n' "$BASE"
