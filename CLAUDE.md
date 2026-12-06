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

## Sécurité et authentification (phase 1)

- **Access token** : JWT HS256, durée 15 min, signé par l'API (secret `JWT_SECRET`, au moins 32 caractères). Il contient `sub` (id utilisateur), `roles` et `perms`. Une modification de rôle prend donc effet au plus tard 15 min après.
- **Refresh token** : jeton opaque aléatoire dont seul le **hash SHA-256** est stocké (table `refresh_tokens`). Il est **renouvelé à chaque usage** (rotation). Si un jeton déjà renouvelé est présenté de nouveau, l'API considère qu'il a été volé et révoque toute sa famille (`REFRESH_TOKEN_REUSED`).
  - **Web** (mode par défaut) : le refresh token est placé dans un cookie `tbl_refresh` HttpOnly, Secure, SameSite=Strict, limité au chemin `/api/auth`, valable **7 jours**. L'attribut Secure ne peut être retiré que pour une démo en HTTP (`DEMO_ALLOW_HTTP_COOKIE=true`, profil `demo` uniquement : `InsecureCookieGuard` bloque le démarrage sinon). Un vrai déploiement se fait en HTTPS. L'access token est gardé **en mémoire seulement**, jamais dans localStorage. Au rechargement de la page, la session est restaurée par `POST /api/auth/refresh`.
  - **Mobile** (en-tête `X-Client: mobile` sur login, refresh et logout) : le refresh token est renvoyé dans le **corps** de la réponse et l'app le stocke dans `flutter_secure_storage`. Il est valable **30 jours**, car un technicien peut rester plusieurs jours hors ligne.
- **Connexion opérateur par matricule + PIN (ADR 0008)** :
  - `POST /api/auth/pin-login` (public) : PIN à 4 chiffres haché en Argon2id, réservé à un compte OPERATOR qui a un matricule (`users.employee_number`) ; défini par l'admin (`PUT/DELETE /api/admin/users/{id}/pin`), PIN triviaux refusés par `user/PinPolicy` (y compris pour le seeder) ;
  - réponse identique que le matricule existe ou non, verrouillage 15 min après 5 échecs (compteur distinct du mot de passe ; matricules inconnus verrouillés en mémoire), limitation par IP 20 échecs / 10 min (429 + `Retry-After`, `PinLoginThrottle`, en mémoire : perdu au redémarrage, instance unique) ;
  - le jeton porte `auth_method=pin` et **seulement** le rôle OPERATOR, même pour un compte multi-rôles ; `SecurityConfig` le revérifie à chaque requête ; refresh de 30 jours qui conserve la portée (`refresh_tokens.auth_method`) ;
  - l'IP vient de `RemoteIpValve` (`forward-headers-strategy: native`, proxys de confiance seulement) ; nginx écrase `X-Forwarded-For` ; le port 8080 est publié sur **127.0.0.1** : le téléphone passe par `PUBLIC_HOST:3000/api`. Ne jamais revenir à la stratégie `framework`.
- **Endpoints** :
  - `POST /api/auth/login`, `/pin-login`, `/refresh` et `/logout` sont publics ;
  - `GET /api/auth/me` renvoie le profil, les rôles et les permissions, à partir desquels le menu web est construit ;
  - `POST /api/admin/users/{id}/revoke-sessions` déconnecte à distance un mobile perdu.
- **Mots de passe** :
  - hachés en **Argon2id** ;
  - au moins 10 caractères, dont une lettre et un chiffre ;
  - compte **verrouillé 15 min après 5 échecs** (`ACCOUNT_LOCKED`, 423) ;
  - un e-mail inconnu coûte le même temps de calcul qu'un mauvais mot de passe.
- **RBAC (ENF-21)** :
  - `security/Permission.java` contient les permissions dérivées de la matrice §3.1 et `RolePermissions.java` les associe aux rôles ;
  - `RolePermissionsTest` recopie la matrice du cahier des charges : il faut le mettre à jour en même temps que la matrice ;
  - écarts assumés à la matrice, chacun justifié par une ADR : `STOCK_ISSUE` pour le magasinier (ADR 0004) et `METER_READING_CREATE` pour le technicien, le responsable et l'admin (ADR 0005) ;
  - chaque endpoint protégé porte `@PreAuthorize("hasAuthority('…')")`, et `SecurityConfig` double ces contrôles par des règles d'URL (`/api/admin/**` réservé à ADMIN, écritures sur `/api/sites` et `/api/areas` réservées à `REFERENTIAL_MANAGE`) ;
  - les règles « les siens / les siennes » (`*_ASSIGNED`, `*_OWN`) doivent **en plus** être filtrées dans le service du module, sur `CurrentUser.requireId()`.
- **Référentiels** : sites et ateliers/lignes sont en **lecture pour tout utilisateur authentifié** ; création, modification et suppression sont réservées à ADMIN.
- **Mobile hors ligne, règle impérative pour la phase 7** : si le refresh token a expiré ou a été révoqué au retour du réseau, l'app **redemande la connexion SANS JAMAIS supprimer les opérations en attente** de la file locale. Ces opérations sont envoyées après la reconnexion. Une erreur d'authentification ne doit jamais vider la base SQLite locale.

## Module Équipements (phase 2, EF-01 à EF-07)

- **Arborescence** : site > atelier/ligne (`areas`) > machine > sous-ensembles (`equipment.parent_id`, profondeur illimitée). Un sous-ensemble est **dans la même zone que son parent**, sans cycle (`INVALID_HIERARCHY`). Déplacer une machine dans une autre zone déplace tout son sous-arbre. `GET /api/equipment/tree` construit l'arbre en mémoire à partir de 3 requêtes plates.
- **QR codes (ADR 0006)** :
  - le QR contient `PORTAL_BASE_URL/q/<qr_token>`, et `GET /api/equipment/by-qr/{token}` résout le scan ;
  - `qr_token` est un jeton aléatoire de 128 bits, généré par le serveur et jamais modifiable par le client ;
  - **phases 6-7 : l'app mobile doit recevoir le `qr_token` dans les données synchronisées** (il est déjà dans `EquipmentResponse`), pour retrouver l'équipement scanné **hors ligne**, sans appel réseau ;
  - les étiquettes suivent le gabarit Avery L7160 (A4, 3 × 7) ; `startPosition` réutilise une planche entamée.
- **Adresse publique** :
  - `PUBLIC_HOST` (`.env`) est l'IP du PC sur le Wi-Fi ; compose en déduit `PORTAL_BASE_URL` et `MINIO_PUBLIC_ENDPOINT` ;
  - `scripts/detect-ip.ps1` / `.sh` la renseigne ;
  - après un changement de réseau : `docker compose up -d`, puis réimprimer les étiquettes ;
  - ne jamais restreindre les ports 3000 et 9000 à 127.0.0.1.
- **Fichiers** :
  - envoi multipart à l'API, qui vérifie le type réel par les octets magiques (PDF, PNG, JPEG, WebP), limite à 20 Mo et calcule le SHA-256 ;
  - stockage dans MinIO via l'interface `storage/FileStorage` ; lecture par URL signée de 10 min ;
  - les tests d'intégration utilisent `support/InMemoryFileStorage`, MinIO n'y est pas requis.
- **Compteurs (EF-06)** :
  - un compteur `COUNTER` ne recule jamais : un relevé est ≥ au précédent dans le temps, et ≤ au suivant s'il est antidaté (422 `METER_READING_DECREASING`) ; une jauge `GAUGE` n'est pas concernée ;
  - toute source passe par `MeterService.record(...)`, sous verrou pessimiste du compteur. Le simulateur IoT (phase 4) l'appellera avec `source = IOT` et `recordedBy = null`, comme acteur système ;
  - la saisie est idempotente si l'`id` du relevé est fourni ;
  - l'import CSV est en tout ou rien (`CSV_INVALID` + `errors[]` avec `line`).
- **Historique (EF-05)** :
  - `GET /api/equipment/{id}/history` agrège déjà les tables DI, OT et stock (SQL en lecture) ;
  - il applique les règles « les siens / les siennes » ;
  - les coûts ne sont visibles qu'avec `KPI_READ_ALL`.
- **Composants web réutilisables** (`web/src/components/`) : `DataTable` (tri serveur, pagination, sélection), `FormField` (libellé, aide et erreur reliés en ARIA), `StatusBadge` (tons success/danger/warning/neutral/info), `PageHeader`, `TreeView` (clavier, RTL), `ui/tabs`. Pour le statut d'un équipement : `components/equipment/EquipmentStatusBadge`.

## Module Interventions (phase 3, EF-10 à EF-18, EI-07)

- **DI** (`intervention/request/`) : création par `equipmentId` ou `qrToken`, numéro `DI-AAAA-NNNNNN` (séquence globale, année du fuseau de l'organisation), photos (5 max), accept / reject (motif obligatoire, demandeur notifié) / convert (au plus un OT). Un opérateur ne voit que **ses** DI (404 sinon).
- **OT** (`intervention/order/`) :
  - `WorkOrderStateMachine` : classe pure, **à réutiliser telle quelle par la synchro (phase 7)** ; 9 transitions dont la réouverture DONE → IN_PROGRESS (VALIDATE + commentaire) ; 409 `INVALID_TRANSITION`, 422 `TRANSITION_PRECONDITION_FAILED` (`reason`), `isMoreAdvanced` pour « la transition la plus avancée gagne » ;
  - le statut ne change que par `WorkOrderService.transition` (historique `work_order_status_history`) ; `allowedTransitions` par OT et par utilisateur (Kanban) ;
  - règle « les siens » dans `WorkOrderAccess` : un technicien ne lit et ne modifie que les OT qui lui sont affectés (404 sinon) ; un technicien ne saisit que ses propres temps.
- **Temps d'arrêt (ADR 0009)** : début = `observed_at` de la DI « machine à l'arrêt » (aucun arrêt sinon) ; fin = heure de remise en marche saisie au passage **DONE**, où l'équipement repasse RUNNING ; la clôture valide seulement le rapport ; correction possible jusqu'à la clôture ; réouverture avec « machine de nouveau à l'arrêt » = fin effacée + DOWN. L'équipement ne repasse RUNNING que si aucun autre arrêt (DI ou OT) n'est ouvert (`EquipmentStatusUpdater`, verrou pessimiste).
- **Consignation (EI-07)** : criticité A ⇒ check-list copiée depuis le modèle admin (`/api/admin/lockout-checklist`) ; PLANNED → IN_PROGRESS refusé (422 `LOCKOUT_REQUIRED`) tant que toutes les étapes ne sont pas cochées avec une photo `LOTO_PROOF` ; criticité réévaluée au démarrage.
- **Fichiers** : photos, signature et preuve LOTO via `attachment/AttachmentUploadService` (images seulement, même contrôle que les documents), en ajout seul.
- **Notifications** (`notification/`) : écrites dans la transaction métier ; DI créée → responsables du site, DI rejetée → demandeur, OT affecté → technicien ; l'acteur n'est jamais notifié.
- **Codes de panne** : `/api/failure-codes` (lecture pour tous, écriture `REFERENTIAL_MANAGE`).
- Aucune nouvelle valeur dans `Permission` : la matrice §3.1 suffit, les droits fins sont dans la machine à états.
- **Web (phase 3b)** :
  - portail opérateur hors du back-office : `/q/:token` et `/portal` (`pages/portal/`), connexion matricule + PIN intégrée (`PinPad`), DI en 3 écrans avec un `id` UUID v7 client (`lib/uuid.ts`) pour qu'un renvoi ne crée pas de doublon ; une session PIN qui ouvre `/` est renvoyée vers `/portal` ;
  - erreurs : `ApiError.details` garde les propriétés RFC 9457 (`reason`, `lockedUntil`, `retryAfterSeconds`, en-tête `Retry-After`) ; `errorMessage` traduit `errors.reasons.<REASON>` ; le portail affiche le 429 en minutes (`pinLoginError`) ;
  - Kanban et planning avec `@dnd-kit/core` (souris, tactile et clavier) ; les colonnes autorisées viennent **uniquement** de `allowedTransitions` renvoyé par l'API (`kanbanColumnState`), jamais d'une copie de la machine à états côté web ; les champs exigés par une transition sont dans `transitionNeeds` (`TransitionDialog`, `useTransitionFlow`) ;
  - planning : jours calculés dans le fuseau de l'usine (`lib/planning.ts`), `PUT /schedule` garde l'heure murale et remplace le technicien de la ligne de départ ;
  - cloche : sondage de `/api/notifications/unread-count` toutes les 30 s (pas de WebSocket).
  - Kanban : Clôturé et Annulé masqués par défaut (bouton « Afficher les OT terminés », préférence dans `lib/preferences.ts`, localStorage en try/catch) ; les 5 colonnes actives tiennent à 1440 px. La carte glissée passe par `DragOverlay` (Kanban, planning) pour ne pas être rognée par le conteneur défilant ;
  - RTL des composants Radix : `components/AppDirection` (DirectionProvider) à la racine. `@radix-ui/react-direction` est épinglé à la version exacte qu'utilise `@radix-ui/react-tabs` : deux copies = deux contextes, et les onglets restent en LTR (`AppDirection.test.tsx`) ;
  - texte mixte français/arabe : isoler les codes et matricules (`<bdi dir="ltr">`), séparateurs et unités via i18next (`common.listSeparator`, `formatMinutes(min, t)`).

## Conventions d'API

- **Erreurs** : toutes au format **RFC 9457** (`application/problem+json`), avec en plus `code` (clé stable, par exemple `VALIDATION_FAILED`, `ACCESS_DENIED` ou `CONCURRENT_MODIFICATION`), `timestamp` et `traceId` (identique à l'en-tête `X-Request-Id`). Une erreur de validation ajoute `errors[]`, avec `field`, `message` et `constraint` pour chaque champ. Les codes sont listés dans `common/error/ErrorCodes.java`, et l'interface traduit `errors.<CODE>`. Une erreur métier se lève avec `ApiException`, jamais avec `ResponseStatusException`.
- **Pagination** : paramètres `?page=0&size=20&sort=champ,asc` (taille maximale 100). La réponse est un `PageResponse<T>` (`content`, `page`, `size`, `totalElements`, `totalPages`, `sort`). Les champs triables sont dans une **liste blanche par endpoint** (`Pagination.sanitize`) ; un champ non autorisé renvoie 400 `INVALID_SORT_PROPERTY`.
- **Création** : l'`id` (UUID v7) est facultatif ; s'il est fourni, il est généré côté client. La réponse est `201` avec un en-tête `Location`.
- **Modification** (`PUT`) : le corps est complet et contient obligatoirement la `version` lue. Si elle ne correspond plus, l'API renvoie 409 `CONCURRENT_MODIFICATION`.
- **Suppression** : `DELETE` fait une suppression logique et renvoie 204. Si l'élément est encore référencé, l'API renvoie 409 `RESOURCE_IN_USE`.
- **Audit** : chaque création, modification, suppression ou connexion est tracée via `AuditService`. La table `audit_log` est en ajout seul et un trigger bloque tout UPDATE ou DELETE. Ne jamais y écrire de secret.
- **Swagger** : http://localhost:8080/swagger-ui. Appeler `/api/auth/login`, puis coller `accessToken` dans **Authorize**.

## Données de démo (profil Spring `demo`, actif par défaut dans docker compose)

- Le seeder est `api/.../demo/DemoDataSeeder.java`. Il est idempotent : il ne fait rien si une organisation existe déjà.
- Contenu : Atlas Emboutissage SARL (démo), 2 sites (CAS Casablanca, TNG Tanger), 4 ateliers, 6 lignes, 40 équipements avec compteurs, 3 fournisseurs et 12 utilisateurs couvrant les 6 rôles. Tous ces noms sont fictifs. La phase 3 ajoute 7 DI, 8 OT (tous les statuts) et 12 codes de panne (`DemoInterventionsSeeder`).
- Opérateurs du portail : matricules `OP-0001` et `OP-0002`, PIN commun `4739` (`DEMO_PIN`, validé par `PinPolicy`).
- Les comptes sont de la forme `prenom.nom@atlas-demo.test`, avec le mot de passe commun `Demo@2026!` (variable `DEMO_PASSWORD`). La liste complète est dans le README.
- Pour remettre la démo dans son état initial sans toucher aux autres services : `scripts/demo-reset.ps1` (ou `.sh`, `-Yes` / `--yes` pour ne pas demander confirmation). Pour tout effacer : `docker compose down -v && docker compose up --build`.

## Stack

| Brique | Techno |
|--------|--------|
| `api/` | Spring Boot 3.3, Java 21, Maven (wrapper `mvnw`) : Web, Data JPA, Security, Validation, Flyway, PostgreSQL, Lombok, springdoc-openapi, Actuator. Tests : JUnit 5, MockMvc, Testcontainers |
| `web/` | React 18, TypeScript, Vite, React Router 7 (mode déclaratif), TanStack Query 5, Tailwind CSS 4, shadcn/ui, i18next (fr + ar RTL). Tests : Vitest + Testing Library |
| `mobile/` | Flutter (Android en priorité), package `ma.emsi.tbiblmakina`. Prévu : SQLite (drift) + SQLCipher, FCM |
| `ai/` | Python 3.11, FastAPI, scikit-learn, pytest, ruff |
| `simulator/` | Python 3.11, paho-mqtt (simulateur IoT, EI-15) |
| Infra | PostgreSQL 16 + pgvector, Mosquitto (MQTT), MinIO (fichiers S3), Docker Compose, GitHub Actions |

**Charte graphique** : bleu nuit `#0F2A3D` (primaire) et orange `#F28C28` (accent). Elle est définie dans `web/src/index.css` (`@theme`) et `mobile/lib/theme.dart`. L'interface prévoit des thèmes clair et sombre (ENF-33).

## Structure du monorepo

```
api/          API Spring Boot — package racine ma.emsi.tbiblmakina, un sous-package par module métier
  common/       BaseEntity (champs communs), UuidV7, erreurs RFC 9457, PageResponse, Pagination
  security/     JWT, SecurityConfig, Permission + RolePermissions (matrice §3.1), CurrentUser
  auth/ user/ site/ area/ organization/ audit/ demo/   modules de la phase 1
  equipment/ (qr/, document/, history/) meter/ storage/ attachment/ supplier/   module Équipements (phase 2)
  intervention/ (request/, order/) failurecode/ lockout/ notification/   module Interventions (phase 3)
  src/main/resources/db/migration/   migrations Flyway (V1 init, V2 identité, V3 référentiel technique,
                                     V4 préventif, V5 interventions, V6 stock, V7 audit, V8 module équipements,
                                     V9 PIN opérateur, V10 consignation + notifications) — schéma : docs/data-model.md
  src/test/.../support/AbstractIntegrationTest.java   base des tests Testcontainers (*IT)
web/          back-office React — src/pages (dont portal/, work-requests/, work-orders/), src/components/ui (shadcn), src/components/layout (menu par permissions, cloche),
              src/auth (AuthProvider, guards), src/lib/http.ts (jeton en mémoire + refresh), src/i18n/locales/{fr,ar}.json
mobile/       application Flutter technicien — lib/, test/
ai/           service IA — app/api (routes), app/models (ML), app/services, data/, notebooks/, tests/
simulator/    simulateur IoT MQTT — simulator/, tests/
infra/        configuration des services tiers (mosquitto.conf)
docs/         cahier des charges, ADR (docs/adr/)
.github/workflows/ci.yml   CI : un job par brique (filtré par chemin)
```

## Versions de référence (toute l'équipe et la CI)

| Outil | Version | Où elle est fixée |
|---|---|---|
| Java | **21** (Temurin) | `api/pom.xml` (`java.version`), CI `setup-java` |
| Maven | 3.9.9 via `./mvnw` | `api/.mvn/wrapper/maven-wrapper.properties` |
| Node.js | **22** | CI `setup-node`, image `node:22-alpine` |
| Python | **3.11** | CI `setup-python`, image `python:3.11-slim` |
| Flutter | **3.47.9, canal stable** (Dart 3.13.7) | CI `subosito/flutter-action` (`flutter-version`) |
| PostgreSQL | 16 + pgvector | `docker-compose.yml`, Testcontainers (`pgvector/pgvector:pg16`) |
| Testcontainers | 1.21.4 (au moins 1.21 : Docker récent, API ≥ 1.40) | `api/pom.xml` |
| React Router | **7** (`react-router-dom`, mode déclaratif : `BrowserRouter` + `Routes`) | `web/package.json` |

On change une de ces versions volontairement, dans une PR dédiée, en mettant à jour ce tableau. **Dependabot** (`.github/dependabot.yml`, ADR 0007) ignore les mises à jour majeures et regroupe chaque mois les mineures et correctifs en une PR par écosystème ; on ne fusionne jamais une de ses PR qui changerait une version de ce tableau. Les alertes et correctifs de sécurité sont activés sur le dépôt. Si l'analyse signale du code déprécié, on **corrige le code** ; on ne change pas de canal.

## Commandes utiles

```bash
# Tout lancer (Postgres, API, web, IA, Mosquitto, MinIO)
cp .env.example .env            # facultatif : des valeurs par défaut existent
./scripts/detect-ip.sh          # ou .\scripts\detect-ip.ps1 : PUBLIC_HOST = IP Wi-Fi (QR scannables au téléphone)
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
cd web && npm run e2e                    # Playwright sur la pile Docker (:3000, données de démo fraîches) : rendu fr/ar, Kanban, captures docs/screenshots/phase-3b (WebP)
                                         # autre port (pile isolée) : E2E_BASE_URL=http://localhost:13000 et ajouter cette origine à CORS_ALLOWED_ORIGINS, sinon l'API répond 403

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
- API : http://localhost:8080 (publiée sur 127.0.0.1 ; depuis le Wi-Fi : http://PUBLIC_HOST:3000/api)
- Swagger : http://localhost:8080/swagger-ui
- IA : http://localhost:8000/docs
- MinIO console : http://localhost:9090
- MQTT : localhost:1883

**Windows** : `npm test` passe par `web/scripts/run-vitest.mjs`, qui corrige la casse de la lettre de lecteur (`c:` contre `C:`). Sans ce script, Vitest se charge deux fois et tous les tests échouent. Lance toujours Vitest via `npm test`, jamais avec `npx vitest`.

**JDK local** : la référence est le JDK 21. Avec un JDK plus récent, par exemple un JDK 24 seul installé, Mockito (Byte Buddy) refuse d'instrumenter les classes et les tests unitaires échouent. Il faut alors installer un JDK 21, ou lancer `./mvnw verify -DargLine="-Dnet.bytebuddy.experimental=true"`. La CI utilise Temurin 21.

## Conventions

- **Langue** : code, noms de tables, colonnes, endpoints et commits techniques en **anglais** ; interface utilisateur en **français et arabe** (RTL), avec l'anglais en option. Aucun texte d'interface en dur : tout passe par i18next (web) ou les localisations Flutter (mobile).
- **Identifiants** : UUID v7, générables côté client (mobile hors ligne). Pas de séquence ni de `@GeneratedValue`. L'API accepte l'id fourni, ce qui rend les créations idempotentes. Voir [ADR 0002](docs/adr/0002-uuid-v7.md).
- **Champs communs** sur chaque entité : `id`, `created_at`, `updated_at`, `version` (`@Version`, verrouillage optimiste) et `deleted_at`. Horodatages en `timestamptz`, en UTC.
- **Suppression logique uniquement** : on renseigne `deleted_at`, jamais de `DELETE` physique. Les lectures filtrent `deleted_at IS NULL`. Voir [ADR 0003](docs/adr/0003-soft-delete.md).
- **Schéma** : uniquement via des **migrations Flyway** (`ddl-auto: validate`). On ne modifie jamais une migration déjà appliquée : on en ajoute une nouvelle.
- **DTO séparés des entités** : les contrôleurs n'exposent jamais une entité JPA. Les DTO sont des `record`, validés avec Bean Validation.
- **Tests obligatoires pour la logique métier** : indicateurs, synchro, préventif, stock, RBAC. Cible : couverture d'au moins 70 % sur la logique métier (ENF-40), plus des tests d'intégration de la synchro avec scénarios de conflit (ENF-41).
- Le temps passe par une `Clock` injectée (bean `ClockConfig`), jamais par `Instant.now()` directement, pour garder les calculs testables.
- **Dates et fuseaux** :
  - **stockage** : tout horodatage est en UTC, dans une colonne `timestamptz` (jamais `timestamp` sans fuseau), et circule dans l'API en `Instant` (ISO 8601 UTC). `date` est réservé aux dates de calendrier sans heure (mise en service, garantie, échéance) ;
  - **calcul** : `Clock.systemUTC()`, Hibernate `jdbc.time_zone: UTC`, JVM et conteneurs en `TZ=UTC`. Une date locale reçue d'un utilisateur, par exemple dans un CSV, s'interprète dans le fuseau de l'organisation (`organization.timezone`, `Africa/Casablanca`), jamais dans celui du serveur ;
  - **affichage** : le web affiche toujours dans `APP_TIME_ZONE = 'Africa/Casablanca'` (`web/src/lib/format.ts`, `formatDate`, `formatDateTime`), quel que soit le fuseau du poste. Les champs `datetime-local` passent par `toDateTimeLocalValue` / `fromDateTimeLocalValue`. Jamais de `toLocaleString()` ni de `Intl.DateTimeFormat` sans `timeZone` ;
  - **tests** : ne jamais coder en dur le décalage de Casablanca, car il dépend de la version de la base tz (le Maroc change de règles). Utiliser un décalage fixe (`ZoneOffset.ofHours(1)`, `Etc/GMT-1`) ;
  - **images** : la base tz doit être à jour. Java utilise celle de son JRE (version tracée au démarrage par `TimeZoneReport`), le navigateur la sienne, et les images installent `tzdata`. Reconstruire avec `docker compose build --pull`, car les tags de version (`21-jre`, `1.30-alpine`, `22-alpine`) sont republiés avec la tzdata à jour. Dependabot suit Docker, Maven, npm et GitHub Actions selon l'ADR 0007.
- Sécurité : l'API est sans état. Seuls `/api/health`, `/actuator/health`, la documentation OpenAPI et `/api/auth/login|refresh|logout` sont publics. JWT, refresh token (ENF-20) et RBAC (ENF-21) sont en place (voir « Sécurité et authentification »).
- Toute décision structurante fait l'objet d'une ADR dans `docs/adr/`.

## Règles de travail

1. **Toujours proposer un plan avant de coder** : fichiers touchés, approche, tests prévus. Attendre la validation.
2. **Ne jamais casser une fonctionnalité existante** : les tests existants doivent rester verts, et les migrations et contrats d'API restent rétrocompatibles.
3. **Lancer les tests avant de dire qu'une tâche est finie**, pour chaque brique modifiée (`./mvnw verify`, `npm run lint && npm run build && npm test`, `pytest`, `flutter analyze && flutter test`), et rapporter le résultat réel.
