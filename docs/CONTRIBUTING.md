# Contribuer à TbibLmakina

Ce guide réunit les règles de travail, les conventions de code et d'API, les versions de référence et les commandes de chaque brique. Le lancement de la pile et les comptes de démo sont décrits dans le [README](../README.md) ; les décisions d'architecture dans [docs/adr/](adr/) ; le schéma de la base dans [docs/data-model.md](data-model.md).

Référence fonctionnelle : [cahier des charges v1.0](Cahier_des_charges_TbibLmakina.pdf). Les exigences portent des identifiants `EF-xx` (fonctionnelles), `ENF-xx` (non fonctionnelles) et `EI-xx` (fonctionnalités innovantes) : citez-les dans les commits, les tests et les PR.

## Règles de travail

1. **Ne jamais casser une fonctionnalité existante** : les tests existants restent verts ; migrations et contrats d'API restent rétrocompatibles.
2. **Lancer les tests de chaque brique modifiée avant de déclarer une tâche finie** (`./mvnw verify`, `npm run lint && npm run build && npm test`, `pytest`, `flutter analyze && flutter test`) et rapporter le résultat réel.
3. Une branche par sujet, une PR vers `main`, CI verte avant fusion.
4. Toute décision structurante fait l'objet d'une ADR dans [docs/adr/](adr/).
5. Priorités MoSCoW (§9.3 du cahier des charges) : aucune fonctionnalité *Could* avant que le socle *Must* soit validé.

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

On change une de ces versions volontairement, dans une PR dédiée, en mettant à jour ce tableau. **Dependabot** ([ADR 0007](adr/0007-politique-de-versions-dependabot.md)) ignore les mises à jour majeures et regroupe chaque mois les mineures et correctifs en une PR par écosystème ; on ne fusionne jamais une de ses PR qui changerait une version de ce tableau. Si l'analyse signale du code déprécié, on **corrige le code** ; on ne change pas de canal.

## Commandes

```bash
# Pile complète (Postgres, API, web, IA, Mosquitto, MinIO ; simulateur IoT avec le profil iot)
cp .env.example .env            # facultatif : des valeurs par défaut existent (.env.example active COMPOSE_PROFILES=iot)
./scripts/detect-ip.sh          # ou .\scripts\detect-ip.ps1 : PUBLIC_HOST = IP Wi-Fi
docker compose up --build -d
curl http://localhost:8080/api/health
docker compose logs -f api

# API (JDK 21)
cd api && ./mvnw spring-boot:run          # nécessite Postgres : docker compose up -d postgres
cd api && ./mvnw test                     # tests unitaires
cd api && ./mvnw verify                   # + tests d'intégration *IT (Testcontainers, Docker requis)
cd api && ./mvnw flyway:info              # état des migrations (-Dflyway.password=... si .env modifié)

# Web
cd web && npm ci && npm run dev           # http://localhost:5173 (proxy /api → localhost:8080)
cd web && npm run lint && npm run build && npm test
cd web && npm run e2e                     # Playwright sur la pile Docker (:3000, démo fraîche)

# IA / simulateur
cd ai && python -m venv .venv && .venv/Scripts/activate && pip install -r requirements-dev.txt   # bin/activate sous Linux/macOS
cd ai && pytest && ruff check .
cd ai && uvicorn app.main:app --reload    # http://localhost:8000/docs
cd simulator && pytest && ruff check . && python -m simulator.main
docker compose exec simulator python -m simulator.ctl drift CAS-PRS-01 --rate 3   # pilotage pendant une démo
./scripts/e2e-iot.sh                      # bout en bout phase 4 (profil iot, démo fraîche), en local

# Mobile
cd mobile && flutter pub get && flutter analyze && flutter test
cd mobile && flutter run
```

Flyway s'exécute au démarrage de l'API. Nouvelle migration = nouveau fichier `api/src/main/resources/db/migration/V<n+1>__description.sql`.

**Windows** : `npm test` passe par `web/scripts/run-vitest.mjs`, qui corrige la casse de la lettre de lecteur (`c:` contre `C:`). Sans ce script, Vitest se charge deux fois et tous les tests échouent : lancez toujours Vitest via `npm test`, jamais `npx vitest`.

**JDK local** : avec un JDK plus récent que 21 (par exemple 24), Mockito (Byte Buddy) refuse d'instrumenter les classes. Installez un JDK 21, ou lancez `./mvnw verify -DargLine="-Dnet.bytebuddy.experimental=true"`.

## Conventions de code

- **Langue** : code, tables, colonnes, endpoints et commits techniques en **anglais** ; interface en **français et arabe** (RTL), anglais en option. Aucun texte d'interface en dur : tout passe par i18next (web) ou les localisations Flutter (mobile). Terminologie alignée sur NF EN 13306.
- **Identifiants** : UUID v7, générables côté client (mobile hors ligne). Pas de séquence ni de `@GeneratedValue` ; l'API accepte l'id fourni, ce qui rend les créations idempotentes ([ADR 0002](adr/0002-uuid-v7.md)).
- **Champs communs** sur chaque entité : `id`, `created_at`, `updated_at`, `version` (`@Version`, verrouillage optimiste), `deleted_at`.
- **Suppression logique uniquement** : on renseigne `deleted_at`, jamais de `DELETE` physique ; les lectures filtrent `deleted_at IS NULL` ([ADR 0003](adr/0003-soft-delete.md)).
- **Schéma** : uniquement par migrations Flyway (`ddl-auto: validate`). On ne modifie jamais une migration déjà appliquée.
- **DTO** : des `record` validés par Bean Validation ; un contrôleur n'expose jamais une entité JPA.
- **Tests** obligatoires pour la logique métier (indicateurs, synchro, préventif, stock, RBAC) : couverture ≥ 70 % (ENF-40), tests d'intégration de la synchro avec scénarios de conflit (ENF-41). Base des tests d'intégration : `support/AbstractIntegrationTest` (Testcontainers) ; `support/InMemoryFileStorage` remplace MinIO.
- **Temps** : toujours via la `Clock` injectée (bean `ClockConfig`), jamais `Instant.now()`.

### Dates et fuseaux

- **Stockage** : tout horodatage en UTC, colonne `timestamptz` (jamais `timestamp` sans fuseau), `Instant` ISO 8601 UTC dans l'API. `date` est réservé aux dates de calendrier (mise en service, garantie, échéance).
- **Calcul** : `Clock.systemUTC()`, Hibernate `jdbc.time_zone: UTC`, JVM et conteneurs en `TZ=UTC`. Une date locale saisie par un utilisateur (CSV…) s'interprète dans le fuseau de l'organisation (`organization.timezone`, `Africa/Casablanca`), jamais celui du serveur.
- **Affichage** : le web affiche toujours dans `APP_TIME_ZONE = 'Africa/Casablanca'` (`web/src/lib/format.ts` : `formatDate`, `formatDateTime`). Les champs `datetime-local` passent par `toDateTimeLocalValue` / `fromDateTimeLocalValue`. Jamais de `toLocaleString()` ni d'`Intl.DateTimeFormat` sans `timeZone`.
- **Tests** : ne jamais coder en dur le décalage de Casablanca (il dépend de la version de la base tz) ; utiliser un décalage fixe (`ZoneOffset.ofHours(1)`, `Etc/GMT-1`).
- **Images** : reconstruire avec `docker compose build --pull` pour une tzdata à jour ; l'API trace sa version au démarrage (`TimeZoneReport`).

## Conventions d'API

- **Erreurs** au format **RFC 9457** (`application/problem+json`), avec `code` (clé stable listée dans `common/error/ErrorCodes.java`, traduite par l'interface sous `errors.<CODE>`), `timestamp` et `traceId` (= en-tête `X-Request-Id`). Une erreur de validation ajoute `errors[]` (`field`, `message`, `constraint`). Une erreur métier se lève avec `ApiException`, jamais `ResponseStatusException`.
- **Pagination** : `?page=0&size=20&sort=champ,asc` (taille max 100), réponse `PageResponse<T>`. Champs triables en liste blanche par endpoint (`Pagination.sanitize`) ; sinon 400 `INVALID_SORT_PROPERTY`.
- **Création** : `id` UUID v7 facultatif (fourni par le client) ; réponse `201` + en-tête `Location`.
- **Modification** (`PUT`) : corps complet avec la `version` lue ; sinon 409 `CONCURRENT_MODIFICATION`.
- **Suppression** : `DELETE` logique, 204 ; 409 `RESOURCE_IN_USE` si l'élément est encore référencé.
- **Audit** : chaque création, modification, suppression ou connexion passe par `AuditService`. `audit_log` est en ajout seul (un trigger bloque UPDATE et DELETE). Ne jamais y écrire de secret.
- **Swagger** : http://localhost:8080/swagger-ui (appeler `/api/auth/login`, puis coller `accessToken` dans **Authorize**).

## Sécurité

- **Access token** : JWT HS256 de 15 min (`JWT_SECRET`, ≥ 32 caractères) avec `sub`, `roles`, `perms`. Gardé **en mémoire seulement** côté web, jamais dans localStorage.
- **Refresh token** opaque, seul son hash SHA-256 est stocké, rotation à chaque usage ; un jeton réutilisé révoque toute sa famille (`REFRESH_TOKEN_REUSED`).
  - Web : cookie `tbl_refresh` HttpOnly, Secure, SameSite=Strict, chemin `/api/auth`, 7 jours. Secure ne se retire que pour une démo HTTP (`DEMO_ALLOW_HTTP_COOKIE=true`, profil `demo` seulement, sinon `InsecureCookieGuard` bloque le démarrage).
  - Mobile (`X-Client: mobile`) : refresh dans le corps de la réponse, stocké dans `flutter_secure_storage`, 30 jours.
- **Connexion opérateur par matricule + PIN** : voir [ADR 0008](adr/0008-connexion-operateur-par-pin.md). Le jeton porte `auth_method=pin` et seulement le rôle OPERATOR. L'IP client vient de `RemoteIpValve` (`forward-headers-strategy: native`) : ne jamais revenir à la stratégie `framework`.
- **Mots de passe** : Argon2id, ≥ 10 caractères dont une lettre et un chiffre, verrouillage 15 min après 5 échecs (423 `ACCOUNT_LOCKED`).
- **RBAC (ENF-21)**, appliqué côté API :
  - `security/Permission.java` dérive de la matrice §3.1 et `RolePermissions.java` l'associe aux rôles ; `RolePermissionsTest` recopie la matrice et se met à jour avec elle ;
  - écarts assumés : `STOCK_ISSUE` pour le magasinier ([ADR 0004](adr/0004-sorties-de-stock.md)), `METER_READING_CREATE` pour technicien, responsable et admin ([ADR 0005](adr/0005-releves-de-compteur.md)) ;
  - chaque endpoint protégé porte `@PreAuthorize("hasAuthority('…')")`, doublé par des règles d'URL dans `SecurityConfig` ;
  - les règles « les siens » (`*_ASSIGNED`, `*_OWN`) sont **en plus** filtrées dans le service, sur `CurrentUser.requireId()` : un technicien ne voit que ses OT, un opérateur que ses DI (404 sinon).
- **Mobile hors ligne** : si le refresh token a expiré ou été révoqué au retour du réseau, l'app redemande la connexion **sans jamais supprimer les opérations en attente**. Une erreur d'authentification ne vide jamais la base SQLite locale.

## Règles par module

### Équipements (EF-01 à EF-07)

- Arborescence site > atelier/ligne > machine > sous-ensembles (`equipment.parent_id`, profondeur illimitée). Un sous-ensemble est dans la zone de son parent, sans cycle (`INVALID_HIERARCHY`) ; déplacer une machine déplace son sous-arbre.
- QR codes ([ADR 0006](adr/0006-fichiers-qr-et-adresse-publique.md)) : `PORTAL_BASE_URL/q/<qr_token>`, jeton aléatoire de 128 bits généré par le serveur. L'app mobile reçoit le `qr_token` dans les données synchronisées pour résoudre un scan **hors ligne**.
- Fichiers : multipart vers l'API, type vérifié par les octets magiques (PDF, PNG, JPEG, WebP), 20 Mo max, SHA-256 ; stockage MinIO via `storage/FileStorage`, lecture par URL signée de 10 min.
- Compteurs (EF-06) : un `COUNTER` ne recule jamais (422 `METER_READING_DECREASING`) ; toute source passe par `MeterService.record(...)` sous verrou pessimiste ; saisie idempotente si l'`id` est fourni ; import CSV en tout ou rien (`CSV_INVALID`).
- Historique (EF-05) : applique les règles « les siens » ; coûts visibles seulement avec `KPI_READ_ALL`.

### Interventions (EF-10 à EF-18, EI-07)

- `WorkOrderStateMachine` est une classe pure, **à réutiliser telle quelle par la synchro** ; `isMoreAdvanced` implémente « la transition la plus avancée gagne ». Le statut ne change que par `WorkOrderService.transition`.
- Temps d'arrêt, consignation LOTO et réouverture : [ADR 0009](adr/0009-cycle-de-vie-ot-temps-arret-consignation.md).
- Notifications écrites dans la transaction métier ; l'acteur n'est jamais notifié.
- Web : les colonnes Kanban autorisées viennent **uniquement** de `allowedTransitions` renvoyé par l'API, jamais d'une copie de la machine à états côté web. `@radix-ui/react-direction` est épinglé à la version exacte qu'utilise `@radix-ui/react-tabs` (sinon les onglets restent en LTR). Texte mixte français/arabe : isoler codes et matricules dans `<bdi dir="ltr">`.

### Préventif (EF-20 à EF-24)

- Échéance calculée par la classe pure `PreventiveSchedule` (calendrier, compteur projeté au rythme moyen des 30 derniers jours, mixte « le premier atteint ») ; la référence est la dernière réalisation (`actual_end`, `meter_value_at_completion` figé au passage DONE), sinon `start_date` / `meter_start_value`.
- Génération ([ADR 0010](adr/0010-generation-preventive-et-acteur-systeme.md)) : tâche toutes les 15 min (1 min en profil demo) sous verrou consultatif PostgreSQL, puis verrou du plan ; au plus un OT préventif ouvert par plan (index unique partiel, idempotence testée en concurrence). L'acteur système est un `created_by` / `changed_by` NULL. La gamme (`plan_tasks`) est copiée dans `work_order_tasks` ; DONE exige toutes les étapes faites (`TASKS_INCOMPLETE`).
- Les tâches planifiées sont coupées dans les tests (`app.scheduling.enabled=false`) : les tests appellent directement `PreventiveGenerator`, `TelemetryPipeline` et `TelemetryRetentionService`.
- Charge prévisionnelle : `GET /api/preventive/forecast` (92 jours au plus), un OT ouvert remplace la première occurrence de son plan.

### Télémétrie et alertes (EI-15)

- Contrat MQTT, idempotence, agrégation et rétention : [ADR 0012](adr/0012-telemetrie-mqtt.md). Compteurs en **incréments** appliqués sous le verrou du compteur ; valeur courante mise à jour à chaque message ; **un relevé persisté par minute et par compteur** (≈ 43 000 relevés par jour pour 10 machines × 3 mesures) ; relevés IoT de plus de 90 jours supprimés physiquement (exception assumée à l'ADR 0003), sauf ceux liés à un OT ou à une alerte.
- `MinuteAggregator` et le reliquat sous le millième des heures de marche sont en mémoire : **une seule instance** de l'API, comme `PinLoginThrottle`.
- Alertes ([ADR 0011](adr/0011-alertes-de-seuil.md)) : droits des DI, aucune nouvelle permission ; au plus une alerte ouverte par compteur et par sens ; résolution automatique d'une alerte prise en compte avec une hystérésis de 2 unités.
- Mosquitto refuse l'anonyme : comptes `api` (lecture) et `simulator` (publication + pilotage) générés par `infra/mosquitto/entrypoint.sh`. Ports 1883 et 9001 sur 127.0.0.1.

### Stock (EF-30 à EF-34, EI-14)

- Journal, PMP, réservations, seuil et demandes d'achat : [ADR 0013](adr/0013-stock-journal-pmp-reservations.md). Une quantité en stock n'est **jamais écrite directement** : tout mouvement passe par `StockLedger` (verrou pessimiste de la pièce), qui recalcule les caches `quantity_on_hand` et `quantity_reserved` à partir du journal. Un test qui vérifie un stock compare aussi au journal (`StockTestSupport.ledgerSum`).
- Sortie limitée au disponible plus la réservation de l'OT (409 `INSUFFICIENT_STOCK`) ; technicien sur ses OT, magasinier sur tout OT ouvert ([ADR 0004](adr/0004-sorties-de-stock.md)) ; transfert de réservation d'urgence réservé à `STOCK_VALIDATE`, motif obligatoire.
- Une seule demande d'achat ouverte par pièce (index unique partiel) ; la quantité automatique vient du point de commande dynamique (`ReorderCalculator`, classe pure, EI-14).
- Coûts (PMP, valeur des sorties, `partsCost` de l'OT) visibles seulement avec `KPI_READ_ALL` ou `KPI_READ_STOCK`.

### Historique de référence de la démo

- `DemoHistorySeeder` (environ 50 OT clôturés sur 12 mois, graine fixe `DemoHistorySeeder.SEED`) et `DemoStockSeeder` (40 pièces, 12 mois de mouvements) constituent **l'historique de référence** du projet, utilisé par les indicateurs (phase 8) et l'IA (phase 9).
- Le générateur de données de l'IA (phase 9) **étend** cet historique, avec la même graine et les mêmes équipements. Il ne crée pas d'historique concurrent. Ne changez pas la graine : modifier l'historique se fait dans une PR dédiée qui met à jour `DemoDataIT`.
- Les machines à problème (CAS-PRS-02, TNG-CNV-02, CAS-TRN-03) doivent rester en tête du Pareto (`DemoDataIT.seedsTheReferenceHistory`).

### Application mobile du technicien (EF-40 à EF-45, ADR 0014)

- L'interface ne parle **jamais** à l'API : elle lit et écrit la base locale drift (SQLCipher) par des repositories. Chaque saisie écrit la donnée locale **et** son opération dans `pending_operations`, dans la même transaction. Seul `SyncService` appelle l'API.
- Toute opération de la file doit être **rejouable sans doublon** : `id` client (UUID v7) sur les créations, y compris les photos (`?id=` sur les envois de fichiers), corps complet sur les `PUT`, transition déjà appliquée traitée comme un succès. Le chronomètre tourne sur le téléphone et part par `POST …/labor` (jamais `labor/start|stop`).
- Une erreur d'authentification ne vide **jamais** la base locale ni la file ; un autre technicien ne peut pas se connecter tant que des opérations du précédent attendent.
- Les sorties et retours de pièces ont leur propre groupe dans la file (un par pièce) : un refus `INSUFFICIENT_STOCK` ne bloque pas l'OT, et l'API prévient les magasiniers (`STOCK_DISCREPANCY`).
- Les horodatages saisis sur le téléphone sont corrigés de l'écart d'horloge mesuré sur l'en-tête `Date` de l'API.
- Le mobile copie seulement les transitions d'exécution de la machine à états. **Après une modification de `WorkOrderStateMachine`**, régénérer le contrat et le committer : `cd api && ./mvnw test -Dtest=WorkOrderTransitionsContractTest -Dcontract.update=true` (fichier `docs/contracts/work-order-transitions.json`, lu par les tests du mobile).
- Notifications push : Firebase facultatif des deux côtés (`FIREBASE_CREDENTIALS_FILE`, voir [infra/firebase/README.md](../infra/firebase/README.md)).

### Synchronisation hors ligne (§7.1)

- Champs simples : fusion champ par champ.
- Statut d'OT : la transition la plus avancée gagne.
- Pièces, photos, temps : ajout seul.
- Stock : recalculé côté serveur à partir des mouvements (le mobile n'envoie jamais une quantité).
- Conflit réel non fusionnable : validation manuelle par le responsable.

## Charte graphique

Bleu nuit `#0F2A3D` (primaire) et orange `#F28C28` (accent), définis dans `web/src/index.css` (`@theme`) et `mobile/lib/theme.dart`. Thèmes clair et sombre (ENF-33). Composants web réutilisables dans `web/src/components/` : `DataTable`, `FormField`, `StatusBadge`, `PageHeader`, `TreeView`, `ui/tabs`.
