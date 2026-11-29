# CLAUDE.md — TbibLmakina

GMAO web + mobile hors ligne pour PME industrielles marocaines. PFA 5IIR option DDSI, EMSI Rabat 2026-2027.
Équipe : **ELJABRI Lamiae** et **TEMMAR Inass**. Encadrant : Pr. El Mehdi El Graoui.
Référence fonctionnelle : [docs/Cahier_des_charges_TbibLmakina.pdf](docs/Cahier_des_charges_TbibLmakina.pdf) (v1.0). Les exigences portent des identifiants `EF-xx` (fonctionnelles), `ENF-xx` (non fonctionnelles) et `EI-xx` (fonctionnalités innovantes) : cite-les dans les commits, les tests et les PR.

## Contexte métier (10 lignes)

1. « Tbib lmakina » = « le médecin de la machine » en darija ; slogan « Tbib lmakina, ta bla réseau ». Objectif : passer d'une maintenance subie à une maintenance pilotée, mesurable et anticipée.
2. Acteurs : responsable maintenance (web), technicien (mobile, hors ligne), opérateur de production (portail web mobile + QR), magasinier (web), direction (web), administrateur (web), prestataire externe (lien sécurisé temporaire).
3. Six modules, une seule API et une seule base : Équipements, Interventions (DI/OT), Préventif, Stock, Application mobile technicien, Pilotage.
4. **DI** (demande d'intervention) : signalement d'une panne par un opérateur (scan QR, photo, urgence) ; le responsable la valide, la rejette avec motif ou la transforme en OT.
5. **OT** (ordre de travail) : intervention planifiée et affectée. Statuts : Nouveau → Planifié → En cours → En attente de pièce → Terminé → Clôturé, plus Annulé avant exécution.
6. **Plan préventif** : règle qui génère automatiquement des OT, par calendrier (tous les N jours/semaines/mois), par compteur, ou en mode mixte (« le premier atteint »).
7. **Compteur** : mesure d'usage d'un équipement (heures de marche, cycles, km), saisie manuelle, import CSV ou simulateur IoT MQTT.
8. **MTBF** = temps de bon fonctionnement ÷ nombre de pannes. **MTTR** = temps total de réparation ÷ nombre d'interventions. **Disponibilité** = MTBF ÷ (MTBF + MTTR). Ces indicateurs imposent d'horodater le début et la fin de chaque panne et de chaque intervention (EF-16).
9. Le hors ligne est l'exigence centrale : aucune saisie technicien ne doit être perdue (SQLite chiffrée, file d'opérations idempotente, synchro incrémentale).
10. Le module IA (FastAPI) aide à la décision : détection d'anomalies (option A) ou risque de panne à 7 jours (option B), plus un copilote RAG (pgvector) et un rapport mensuel rédigé par IA.

### Repères du cahier des charges
- Résolution des conflits de synchro (§7.1) :
  - champs simples : fusion champ par champ ;
  - statut d'OT : la transition la plus avancée gagne ;
  - pièces, photos, temps : ajout seul ;
  - stock : recalculé côté serveur à partir des mouvements (le mobile n'envoie jamais une quantité) ;
  - conflit réel non fusionnable : validation manuelle par le responsable.
- RBAC (§3.1) appliqué **côté API**. Un technicien ne lit et ne modifie que **ses** OT ; un opérateur ne voit que **ses** DI.
- Priorités MoSCoW (§9.3) :
  - **Must** : modules 1 à 6, hors ligne + synchro, RBAC, indicateurs, 1 option IA, EI-02 copilote, EI-04 mode gants FR/AR, EI-07 consignation LOTO, EI-10 plan d'atelier, EI-11 coût de l'arrêt, EI-15 simulateur IoT ;
  - aucune fonctionnalité Could avant que le socle Must soit validé.
- Terminologie alignée sur NF EN 13306. Vocabulaire d'interface possible : fiche équipement = « dossier médical », état = « bilan de santé » (vert / orange / rouge), score IA = « risque de maladie ».

## Stack

| Brique | Techno |
|--------|--------|
| `api/` | Spring Boot 3.3, Java 21, Maven (wrapper `mvnw`) : Web, Data JPA, Security, Validation, Flyway, PostgreSQL, Lombok, springdoc-openapi, Actuator. Tests : JUnit 5, MockMvc, Testcontainers |
| `web/` | React 18, TypeScript, Vite, React Router 6, TanStack Query 5, Tailwind CSS 4, shadcn/ui, i18next (fr + ar RTL). Tests : Vitest + Testing Library |
| `mobile/` | Flutter (Android en priorité), package `ma.emsi.tbiblmakina`. Prévu : SQLite (drift) + SQLCipher, FCM |
| `ai/` | Python 3.11, FastAPI, scikit-learn, pytest, ruff |
| `simulator/` | Python 3.11, paho-mqtt (simulateur IoT, EI-15) |
| Infra | PostgreSQL 16 + pgvector, Mosquitto (MQTT), MinIO (fichiers S3), Docker Compose, GitHub Actions |

**Charte graphique** : bleu nuit `#0F2A3D` (primaire) et orange `#F28C28` (accent). Elle est définie dans `web/src/index.css` (`@theme`) et `mobile/lib/theme.dart`. L'interface prévoit des thèmes clair et sombre (ENF-33).

## Structure du monorepo

```
api/          API Spring Boot — package racine ma.emsi.tbiblmakina, un sous-package par module métier
  src/main/resources/db/migration/   migrations Flyway (V<n>__description.sql)
web/          back-office React — src/pages, src/components/ui (shadcn), src/i18n/locales/{fr,ar}.json, src/lib/api.ts
mobile/       application Flutter technicien — lib/, test/
ai/           service IA — app/api (routes), app/models (ML), app/services, data/, notebooks/, tests/
simulator/    simulateur IoT MQTT — simulator/, tests/
infra/        configuration des services tiers (mosquitto.conf)
docs/         cahier des charges, ADR (docs/adr/)
.github/workflows/ci.yml   CI : un job par brique (filtré par chemin)
```

## Commandes utiles

```bash
# Tout lancer (Postgres, API, web, IA, Mosquitto, MinIO)
cp .env.example .env            # facultatif : des valeurs par défaut existent
docker compose up --build -d
curl http://localhost:8080/api/health
docker compose logs -f api
docker compose down             # -v pour effacer aussi les volumes (base, fichiers)

# API (JDK 21 requis)
cd api && ./mvnw spring-boot:run          # nécessite Postgres : docker compose up -d postgres
cd api && ./mvnw test                     # tests unitaires
cd api && ./mvnw verify                   # + tests d'intégration *IT (Testcontainers, Docker requis)

# Migrations : Flyway s'exécute automatiquement au démarrage de l'API.
# Nouvelle migration = nouveau fichier api/src/main/resources/db/migration/V<n+1>__description.sql
cd api && ./mvnw flyway:info              # état des migrations sur la base locale (-Dflyway.password=... si .env modifié)

# Web
cd web && npm ci && npm run dev           # http://localhost:5173 (proxy /api → localhost:8080)
cd web && npm run lint && npm run build && npm test

# IA / simulateur
cd ai && python -m venv .venv && .venv/Scripts/activate && pip install -r requirements-dev.txt   # (bin/activate sous Linux/macOS)
cd ai && pytest && ruff check .
cd ai && uvicorn app.main:app --reload    # http://localhost:8000/docs
cd simulator && pytest && python -m simulator.main

# Mobile
cd mobile && flutter pub get && flutter analyze && flutter test
cd mobile && flutter run                  # émulateur ou téléphone Android
```

URLs locales (Docker) :
- web : http://localhost:3000
- API : http://localhost:8080
- Swagger : http://localhost:8080/swagger-ui.html
- IA : http://localhost:8000/docs
- MinIO console : http://localhost:9090
- MQTT : localhost:1883

**Windows** : `npm test` passe par `web/scripts/run-vitest.mjs`, qui corrige la casse de la lettre de lecteur (`c:` contre `C:`). Sans ce script, Vitest se charge deux fois et tous les tests échouent. Lance toujours Vitest via `npm test`, jamais avec `npx vitest`.

## Conventions

- **Langue** : code, noms de tables, colonnes, endpoints et commits techniques en **anglais** ; interface utilisateur en **français et arabe** (RTL), avec l'anglais en option. Aucun texte d'interface en dur : tout passe par i18next (web) ou les localisations Flutter (mobile).
- **Identifiants** : UUID v7, générables côté client (mobile hors ligne). Pas de séquence ni de `@GeneratedValue`. L'API accepte l'id fourni, ce qui rend les créations idempotentes. Voir [ADR 0002](docs/adr/0002-uuid-v7.md).
- **Champs communs** sur chaque entité : `id`, `created_at`, `updated_at`, `version` (`@Version`, verrouillage optimiste) et `deleted_at`. Horodatages en `timestamptz`, en UTC.
- **Suppression logique uniquement** : on renseigne `deleted_at`, jamais de `DELETE` physique. Les lectures filtrent `deleted_at IS NULL`. Voir [ADR 0003](docs/adr/0003-soft-delete.md).
- **Schéma** : uniquement via des **migrations Flyway** (`ddl-auto: validate`). On ne modifie jamais une migration déjà appliquée : on en ajoute une nouvelle.
- **DTO séparés des entités** : les contrôleurs n'exposent jamais une entité JPA. Les DTO sont des `record`, validés avec Bean Validation.
- **Tests obligatoires pour la logique métier** : indicateurs, synchro, préventif, stock, RBAC. Cible : couverture d'au moins 70 % sur la logique métier (ENF-40), plus des tests d'intégration de la synchro avec scénarios de conflit (ENF-41).
- Le temps passe par une `Clock` injectée (bean `ClockConfig`), jamais par `Instant.now()` directement, pour garder les calculs testables.
- Sécurité : l'API est sans état. Seuls `/api/health`, `/actuator/health` et la documentation OpenAPI sont publics. JWT, refresh token (ENF-20) et RBAC (ENF-21) sont à venir.
- Toute décision structurante fait l'objet d'une ADR dans `docs/adr/`.

## Règles de travail

1. **Toujours proposer un plan avant de coder** : fichiers touchés, approche, tests prévus. Attendre la validation.
2. **Ne jamais casser une fonctionnalité existante** : les tests existants doivent rester verts, et les migrations et contrats d'API restent rétrocompatibles.
3. **Lancer les tests avant de dire qu'une tâche est finie**, pour chaque brique modifiée (`./mvnw verify`, `npm run lint && npm run build && npm test`, `pytest`, `flutter analyze && flutter test`), et rapporter le résultat réel.
