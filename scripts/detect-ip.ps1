<#
.SYNOPSIS
    Détecte l'adresse IPv4 locale du PC et la place dans PUBLIC_HOST (fichier .env).

.DESCRIPTION
    Les QR codes imprimés contiennent l'URL du portail (http://PUBLIC_HOST:3000/q/...) et les
    documents s'ouvrent par des URL signées MinIO (http://PUBLIC_HOST:9000/...). Pour qu'un
    téléphone sur le même Wi-Fi puisse les ouvrir, PUBLIC_HOST doit être l'IP du PC sur ce
    réseau, et non localhost (qui, sur le téléphone, désigne le téléphone lui-même).

    Après exécution : docker compose up -d   (recrée l'API avec la nouvelle adresse)
    puis réimprimer les étiquettes QR.

.PARAMETER Ip
    Adresse à utiliser au lieu de la détection automatique (ex. 192.168.1.25).

.PARAMETER PrintOnly
    Affiche seulement l'adresse détectée, sans modifier .env (utilisé par detect-ip.sh).

.EXAMPLE
    .\scripts\detect-ip.ps1
.EXAMPLE
    .\scripts\detect-ip.ps1 -Ip 192.168.1.30
#>
param(
    [string]$Ip,
    [switch]$PrintOnly
)

$ErrorActionPreference = 'Stop'

function Find-LanAddress {
    # Interface active avec une passerelle par défaut, en excluant les cartes virtuelles
    # (WSL, Hyper-V, Docker, VirtualBox, VMware, VPN) ; la métrique la plus basse l'emporte.
    $virtual = 'vEthernet|WSL|Docker|VirtualBox|VMware|Hyper-V|Loopback|Tailscale|ZeroTier|VPN'
    $candidates = Get-NetIPConfiguration |
        Where-Object { $_.IPv4DefaultGateway -and $_.NetAdapter.Status -eq 'Up' -and $_.InterfaceAlias -notmatch $virtual } |
        Sort-Object { ($_.IPv4DefaultGateway | Select-Object -First 1).RouteMetric + $_.NetIPv4Interface.InterfaceMetric }
    foreach ($candidate in $candidates) {
        $address = $candidate.IPv4Address | Where-Object { $_.IPAddress -notlike '169.254.*' } | Select-Object -First 1
        if ($address) {
            return $address.IPAddress
        }
    }
    return $null
}

if (-not $Ip) {
    $Ip = Find-LanAddress
    if (-not $Ip) {
        Write-Error "Aucune adresse IPv4 locale trouvée. Le PC est-il connecté au Wi-Fi ? Sinon : .\scripts\detect-ip.ps1 -Ip 192.168.x.y"
    }
}
if ($Ip -notmatch '^((25[0-5]|2[0-4]\d|1?\d?\d)\.){3}(25[0-5]|2[0-4]\d|1?\d?\d)$') {
    Write-Error "Adresse IPv4 invalide : $Ip"
}

if ($PrintOnly) {
    Write-Output $Ip
    exit 0
}

$root = Split-Path -Parent $PSScriptRoot
$envFile = Join-Path $root '.env'
if (-not (Test-Path $envFile)) {
    Copy-Item (Join-Path $root '.env.example') $envFile
    Write-Host ".env créé à partir de .env.example"
}

$lines = [System.Collections.Generic.List[string]]@(Get-Content $envFile)
$index = $lines.FindIndex([Predicate[string]] { param($l) $l -match '^\s*PUBLIC_HOST=' })
if ($index -ge 0) {
    $lines[$index] = "PUBLIC_HOST=$Ip"
} else {
    $lines.Add("PUBLIC_HOST=$Ip")
}
# UTF-8 sans BOM : docker compose lirait sinon un nom de variable corrompu sur la première ligne.
[System.IO.File]::WriteAllLines($envFile, $lines, (New-Object System.Text.UTF8Encoding $false))

Write-Host "PUBLIC_HOST=$Ip enregistré dans .env"
Write-Host ""
Write-Host "  Portail (QR codes)   : http://${Ip}:3000"
Write-Host "  Fichiers (MinIO)     : http://${Ip}:9000"
Write-Host ""
Write-Host "Étapes suivantes :"
Write-Host "  1. docker compose up -d            (recrée l'API avec la nouvelle adresse)"
Write-Host "  2. Réimprimer les étiquettes QR    (les anciennes pointent vers l'ancienne adresse)"
Write-Host "  3. Téléphone et PC sur le même Wi-Fi ; si le téléphone n'accède pas au portail,"
Write-Host "     autoriser les ports 3000 et 9000 dans le pare-feu Windows (réseau privé)."
