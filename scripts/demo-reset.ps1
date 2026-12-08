<#
.SYNOPSIS
    Remet les données de démonstration dans leur état initial.

.DESCRIPTION
    Supprime puis recrée la base PostgreSQL et vide le bucket MinIO (documents), puis redémarre
    l'API : Flyway recrée le schéma et le profil « demo » réinsère la PME fictive (2 sites,
    40 équipements, 12 comptes). Les autres services et leurs volumes ne sont pas touchés.

    Toutes les saisies faites depuis (relevés, documents, utilisateurs créés...) sont PERDUES.

.PARAMETER Yes
    Ne pas demander de confirmation.

.EXAMPLE
    .\scripts\demo-reset.ps1
.EXAMPLE
    .\scripts\demo-reset.ps1 -Yes
#>
param([switch]$Yes)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

function Invoke-Compose {
    & docker compose @args
    if ($LASTEXITCODE -ne 0) { throw "docker compose $args a échoué (code $LASTEXITCODE)" }
}

function Get-EnvValue([string]$Name, [string]$Default) {
    $envFile = Join-Path $root '.env'
    if (Test-Path $envFile) {
        $line = Get-Content $envFile | Where-Object { $_ -match "^\s*$Name=" } | Select-Object -Last 1
        if ($line) { return ($line -split '=', 2)[1].Trim() }
    }
    return $Default
}

if (-not (docker compose ps -q postgres)) {
    throw 'PostgreSQL ne tourne pas : lancez d''abord docker compose up -d'
}

if (-not $Yes) {
    Write-Host 'Toutes les données de la base de démo et les documents MinIO vont être supprimés.' -ForegroundColor Yellow
    $answer = Read-Host 'Continuer ? (oui/non)'
    if ($answer -notin @('oui', 'o', 'yes', 'y')) { Write-Host 'Abandon.'; exit 1 }
}

Write-Host '1/5 Arrêt de l''API'
Invoke-Compose stop api

Write-Host '2/5 Suppression et recréation de la base'
# Variables lues DANS le conteneur postgres (POSTGRES_USER, POSTGRES_DB) : pas de mot de passe ici.
Invoke-Compose exec -T postgres sh -c 'dropdb -U $POSTGRES_USER --force --if-exists $POSTGRES_DB && createdb -U $POSTGRES_USER -O $POSTGRES_USER $POSTGRES_DB'

Write-Host '3/5 Vidage du bucket MinIO'
$bucket = Get-EnvValue 'MINIO_BUCKET' 'tbiblmakina'
& docker compose run --rm --no-deps minio-init rm --recursive --force "local/$bucket" | Out-Null
if ($LASTEXITCODE -ne 0) { Write-Host "   (bucket $bucket déjà vide ou MinIO arrêté : ignoré)" }

Write-Host '4/5 Redémarrage de l''API (migrations Flyway + données de démo)'
Invoke-Compose up -d api
$deadline = (Get-Date).AddMinutes(3)
do {
    Start-Sleep -Seconds 3
    $health = docker inspect --format '{{.State.Health.Status}}' tbiblmakina-api-1
} while ($health -ne 'healthy' -and (Get-Date) -lt $deadline)
if ($health -ne 'healthy') { throw "L'API n'est pas redevenue saine (état : $health). Voir : docker compose logs api" }

# SQL passé sur l'entrée standard : Windows PowerShell 5.1 transmet mal les guillemets imbriqués.
$counts = 'select (select count(*) from equipment), (select count(*) from users), (select count(*) from meter_readings)' |
    docker compose exec -T postgres sh -c 'psql -U $POSTGRES_USER -d $POSTGRES_DB -tA'
$equipment, $users, $readings = ("$counts".Trim() -split '\|')
Write-Host ''
Write-Host "Base de démo réinitialisée : $equipment équipements, $users utilisateurs, $readings relevés." -ForegroundColor Green
if ([int]$equipment -eq 0) {
    Write-Host 'Aucun équipement : le profil Spring « demo » est-il actif (SPRING_PROFILES_ACTIVE) ?' -ForegroundColor Yellow
}

# 5/5 Vérification de bout en bout, comme un navigateur : nginx (port web) → API → connexion d'un
# compte de démo. Détecte l'API encore en démarrage, un .env incohérent (CORS_ALLOWED_ORIGINS,
# WEB_PORT) ou des données de démo absentes, au lieu de les découvrir sur la page de connexion.
Write-Host '5/5 Vérification de la connexion via le serveur web'
$webPort = Get-EnvValue 'WEB_PORT' '3000'
$webUrl = "http://localhost:$webPort"
$demoPassword = Get-EnvValue 'DEMO_PASSWORD' 'Demo@2026!'
$deadline = (Get-Date).AddMinutes(2)
$ready = $false
do {
    try {
        $status = (Invoke-RestMethod -Uri "$webUrl/api/health" -TimeoutSec 5).status
        if ($status -eq 'UP') { $ready = $true } else { Start-Sleep -Seconds 2 }
    } catch { Start-Sleep -Seconds 2 }
} while (-not $ready -and (Get-Date) -lt $deadline)
if (-not $ready) {
    throw "$webUrl/api/health ne répond pas UP : le conteneur web tourne-t-il ? Voir : docker compose ps ; docker compose logs web"
}
$body = @{ email = 'imane.berrada@atlas-demo.test'; password = $demoPassword } | ConvertTo-Json
try {
    $login = Invoke-RestMethod -Method Post -Uri "$webUrl/api/auth/login" -ContentType 'application/json' `
        -Headers @{ Origin = $webUrl } -Body $body -TimeoutSec 10
} catch {
    $code = $_.Exception.Response.StatusCode.value__
    if ($code -eq 403) { throw "Connexion refusée (403) : ajoutez $webUrl à CORS_ALLOWED_ORIGINS dans .env, puis docker compose up -d api" }
    throw "La connexion de démo a échoué (HTTP $code) : $($_.Exception.Message)"
}
if (-not $login.accessToken) { throw 'La connexion de démo n''a pas renvoyé de jeton.' }
Write-Host ''
Write-Host "Prêt : connexion de démo vérifiée sur $webUrl (imane.berrada@atlas-demo.test)." -ForegroundColor Green
