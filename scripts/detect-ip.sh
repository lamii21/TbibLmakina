#!/usr/bin/env bash
# Détecte l'adresse IPv4 locale du PC et la place dans PUBLIC_HOST (fichier .env).
#
# Les QR codes imprimés contiennent l'URL du portail (http://PUBLIC_HOST:3000/q/...) et les
# documents s'ouvrent par des URL signées MinIO (http://PUBLIC_HOST:9000/...). Pour qu'un
# téléphone sur le même Wi-Fi puisse les ouvrir, PUBLIC_HOST doit être l'IP du PC sur ce
# réseau, et non localhost (qui, sur le téléphone, désigne le téléphone lui-même).
#
# Usage : ./scripts/detect-ip.sh              (détection automatique)
#         ./scripts/detect-ip.sh 192.168.1.30 (adresse imposée)
# Ensuite : docker compose up -d, puis réimprimer les étiquettes QR.
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
env_file="$root/.env"
ip="${1:-}"

detect() {
  case "$(uname -s)" in
    MINGW* | MSYS* | CYGWIN*)
      # Git Bash sous Windows : on réutilise la détection PowerShell.
      powershell.exe -NoProfile -ExecutionPolicy Bypass -File "$(cygpath -w "$root/scripts/detect-ip.ps1")" -PrintOnly | tr -d '\r'
      return
      ;;
    Darwin)
      local iface
      iface="$(route -n get default 2>/dev/null | awk '/interface:/ { print $2 }')"
      [ -n "$iface" ] && ipconfig getifaddr "$iface"
      return
      ;;
  esac
  # WSL : l'IP de la machine virtuelle n'est pas joignable depuis le Wi-Fi, on demande à Windows.
  if grep -qi microsoft /proc/version 2>/dev/null && command -v powershell.exe >/dev/null; then
    powershell.exe -NoProfile -ExecutionPolicy Bypass -File "$(wslpath -w "$root/scripts/detect-ip.ps1")" -PrintOnly | tr -d '\r'
    return
  fi
  # Linux : adresse source de la route par défaut.
  if command -v ip >/dev/null; then
    ip -4 route get 1.1.1.1 2>/dev/null | awk '{ for (i = 1; i <= NF; i++) if ($i == "src") { print $(i + 1); exit } }'
    return
  fi
  hostname -I 2>/dev/null | awk '{ print $1 }'
}

if [ -z "$ip" ]; then
  ip="$(detect || true)"
fi
if [ -z "$ip" ]; then
  echo "Aucune adresse IPv4 locale trouvée. Le PC est-il connecté au Wi-Fi ? Sinon : $0 192.168.x.y" >&2
  exit 1
fi
octet='(25[0-5]|2[0-4][0-9]|1?[0-9]?[0-9])'
if ! printf '%s' "$ip" | grep -Eq "^($octet\.){3}$octet$"; then
  echo "Adresse IPv4 invalide : $ip" >&2
  exit 1
fi

if [ ! -f "$env_file" ]; then
  cp "$root/.env.example" "$env_file"
  echo ".env créé à partir de .env.example"
fi

# Remplace la ligne PUBLIC_HOST= (ou l'ajoute) sans dépendre de sed -i (GNU / BSD).
tmp="$(mktemp)"
awk -v ip="$ip" '
  /^[[:space:]]*PUBLIC_HOST=/ { print "PUBLIC_HOST=" ip; done = 1; next }
  { print }
  END { if (!done) print "PUBLIC_HOST=" ip }
' "$env_file" > "$tmp"
mv "$tmp" "$env_file"

cat <<EOF
PUBLIC_HOST=$ip enregistré dans .env

  Portail (QR codes)   : http://$ip:3000
  Fichiers (MinIO)     : http://$ip:9000

Étapes suivantes :
  1. docker compose up -d            (recrée l'API avec la nouvelle adresse)
  2. Réimprimer les étiquettes QR    (les anciennes pointent vers l'ancienne adresse)
  3. Téléphone et PC sur le même Wi-Fi ; si le téléphone n'accède pas au portail,
     autoriser les ports 3000 et 9000 dans le pare-feu (réseau privé).
EOF
