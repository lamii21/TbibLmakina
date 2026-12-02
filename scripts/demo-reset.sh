#!/usr/bin/env bash
# Remet les données de démonstration dans leur état initial.
#
# Supprime puis recrée la base PostgreSQL et vide le bucket MinIO (documents), puis redémarre
# l'API : Flyway recrée le schéma et le profil « demo » réinsère la PME fictive (2 sites,
# 40 équipements, 12 comptes). Les autres services et leurs volumes ne sont pas touchés.
# Toutes les saisies faites depuis (relevés, documents, utilisateurs créés...) sont PERDUES.
#
# Usage : ./scripts/demo-reset.sh          (demande confirmation)
#         ./scripts/demo-reset.sh --yes    (sans confirmation)
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
cd "$root"

env_value() {
  local value=""
  if [ -f .env ]; then
    value="$(grep -E "^[[:space:]]*$1=" .env | tail -n 1 | cut -d= -f2- | tr -d '\r' || true)"
  fi
  printf '%s' "${value:-$2}"
}

if [ -z "$(docker compose ps -q postgres)" ]; then
  echo "PostgreSQL ne tourne pas : lancez d'abord docker compose up -d" >&2
  exit 1
fi

if [ "${1:-}" != "--yes" ]; then
  echo "Toutes les données de la base de démo et les documents MinIO vont être supprimés."
  read -r -p "Continuer ? (oui/non) " answer
  case "$answer" in
    oui | o | yes | y) ;;
    *) echo "Abandon."; exit 1 ;;
  esac
fi

echo "1/4 Arrêt de l'API"
docker compose stop api

echo "2/4 Suppression et recréation de la base"
# Variables lues DANS le conteneur postgres (POSTGRES_USER, POSTGRES_DB) : pas de mot de passe ici.
docker compose exec -T postgres sh -c 'dropdb -U $POSTGRES_USER --force --if-exists $POSTGRES_DB && createdb -U $POSTGRES_USER -O $POSTGRES_USER $POSTGRES_DB'

echo "3/4 Vidage du bucket MinIO"
bucket="$(env_value MINIO_BUCKET tbiblmakina)"
docker compose run --rm --no-deps minio-init rm --recursive --force "local/$bucket" >/dev/null 2>&1 \
  || echo "   (bucket $bucket déjà vide ou MinIO arrêté : ignoré)"

echo "4/4 Redémarrage de l'API (migrations Flyway + données de démo)"
docker compose up -d api
health=""
for _ in $(seq 1 60); do
  sleep 3
  health="$(docker inspect --format '{{.State.Health.Status}}' tbiblmakina-api-1)"
  [ "$health" = healthy ] && break
done
if [ "$health" != healthy ]; then
  echo "L'API n'est pas redevenue saine (état : $health). Voir : docker compose logs api" >&2
  exit 1
fi

IFS='|' read -r equipment users readings < <(echo \
  'select (select count(*) from equipment), (select count(*) from users), (select count(*) from meter_readings)' \
  | docker compose exec -T postgres sh -c 'psql -U $POSTGRES_USER -d $POSTGRES_DB -tA' | tr -d '\r')
echo
echo "Base de démo réinitialisée : $equipment équipements, $users utilisateurs, $readings relevés."
if [ "$equipment" = 0 ]; then
  echo "Aucun équipement : le profil Spring « demo » est-il actif (SPRING_PROFILES_ACTIVE) ?"
fi
