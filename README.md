# TbibLmakina — طبيب الماكينة

> « Tbib lmakina, ta bla réseau » — le médecin de la machine, même sans réseau.

TbibLmakina est une **GMAO** (Gestion de Maintenance Assistée par Ordinateur) pensée pour les PME industrielles marocaines. Elle se compose de :
- un back-office web pour le responsable maintenance, le magasinier, la direction et l'administrateur ;
- une application mobile **hors ligne** pour les techniciens ;
- un portail de signalement par QR code pour les opérateurs ;
- un module d'IA d'aide à la décision.

Projet de Fin d'Année, 5IIR option DDSI, EMSI Rabat, 2026-2027.
Équipe : ELJABRI Lamiae, TEMMAR Inass. Encadrant : Pr. El Mehdi El Graoui.

Le cahier des charges est dans [docs/Cahier_des_charges_TbibLmakina.pdf](docs/Cahier_des_charges_TbibLmakina.pdf) et les décisions d'architecture dans [docs/adr/](docs/adr/).

## Architecture

| Dossier | Rôle | Stack |
|---------|------|-------|
| [api/](api/) | API principale (REST, synchro, règles métier) | Spring Boot 3.3, Java 21, PostgreSQL 16 + pgvector, Flyway |
| [web/](web/) | Back-office | React 18, TypeScript, Vite, Tailwind, shadcn/ui, i18next (FR/AR) |
| [mobile/](mobile/) | Application technicien hors ligne | Flutter (Android) |
| [ai/](ai/) | Service IA | Python 3.11, FastAPI, scikit-learn |
| [simulator/](simulator/) | Simulateur IoT de compteurs | Python, MQTT |

Services d'infrastructure : PostgreSQL + pgvector, Mosquitto (MQTT) et MinIO (photos et documents).

## Prérequis

- Pour lancer le projet : **Docker Desktop** (ou Docker Engine avec Compose v2). C'est tout.
- Pour développer :
  - JDK 21 (Maven est fourni par `./mvnw`) ;
  - Node.js 22 ;
  - Python 3.11 ;
  - Flutter (stable).

## Démarrage en une commande

```bash
docker compose up --build
```

Puis ouvrir :

| Service | URL |
|---------|-----|
| Back-office web | http://localhost:3000 (affiche « API connectée ») |
| API — health check | http://localhost:8080/api/health |
| API — Swagger UI | http://localhost:8080/swagger-ui.html |
| Service IA | http://localhost:8000/docs |
| Console MinIO | http://localhost:9090 |
| Broker MQTT | `localhost:1883` (WebSocket `9001`) |

Les valeurs par défaut conviennent au développement. Pour les modifier, copiez `.env.example` vers `.env`.

## Développement

Les commandes de lancement, de test et de migration de chaque brique, ainsi que les conventions du projet, sont décrites dans [CLAUDE.md](CLAUDE.md).

```bash
cd api && ./mvnw verify                               # API
cd web && npm ci && npm run lint && npm run build && npm test   # Web
cd ai && pip install -r requirements-dev.txt && pytest          # IA
cd mobile && flutter analyze && flutter test                    # Mobile
```

La CI GitHub Actions ([.github/workflows/ci.yml](.github/workflows/ci.yml)) exécute ces mêmes vérifications à chaque push et pull request.
