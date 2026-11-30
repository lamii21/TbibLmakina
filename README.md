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
| API — Swagger UI | http://localhost:8080/swagger-ui |
| Service IA | http://localhost:8000/docs |
| Console MinIO | http://localhost:9090 |
| Broker MQTT | `localhost:1883` (WebSocket `9001`) |

Les valeurs par défaut conviennent au développement. Pour les modifier, copiez `.env.example` vers `.env`.

### Ports déjà utilisés

Si un autre projet occupe déjà un port (8080, 9000, 5432…), `docker compose up` échoue avec « port is already allocated ». Décalez seulement les ports exposés sur votre machine, dans `.env` :

```bash
API_PORT=8088
MINIO_API_PORT=9100
MINIO_CONSOLE_PORT=9190
MQTT_WS_PORT=9011
POSTGRES_PORT=5433
```

Les services continuent de communiquer entre eux sur leurs ports internes ; le web, servi sur le port 3000, relaie `/api` vers l'API.

## Comptes de démonstration

Au premier démarrage, le profil `demo` (actif par défaut) crée une PME **fictive**, Atlas Emboutissage SARL. Elle comprend :
- 2 sites (Casablanca et Tanger) ;
- 6 lignes de production ;
- 40 équipements : presses, tours et centres CNC, compresseurs, convoyeurs, robots de soudure, four, groupe électrogène… ;
- les 12 comptes ci-dessous.

**Mot de passe commun à tous les comptes : `Demo@2026!`**

| Rôle | Nom | E-mail | Site |
|---|---|---|---|
| Administrateur | Youssef El Amrani | `youssef.elamrani@atlas-demo.test` | Tous |
| Responsable maintenance | Khadija Benjelloun | `khadija.benjelloun@atlas-demo.test` | Casablanca |
| Responsable maintenance | Rachid Tazi | `rachid.tazi@atlas-demo.test` | Tanger |
| Technicien | Hamza Ouazzani | `hamza.ouazzani@atlas-demo.test` | Casablanca |
| Technicien | Soufiane Alaoui | `soufiane.alaoui@atlas-demo.test` | Casablanca |
| Technicien | Imane Berrada | `imane.berrada@atlas-demo.test` | Casablanca |
| Technicien | Mehdi Chraibi | `mehdi.chraibi@atlas-demo.test` | Tanger |
| Technicien | Ayoub Lahlou | `ayoub.lahlou@atlas-demo.test` | Tanger |
| Opérateur de production | Fatima Zahra Idrissi | `fatimazahra.idrissi@atlas-demo.test` | Casablanca |
| Opérateur de production | Omar Bennani | `omar.bennani@atlas-demo.test` | Tanger |
| Magasinier | Nadia Fassi | `nadia.fassi@atlas-demo.test` | Casablanca |
| Direction | Karim Sefrioui | `karim.sefrioui@atlas-demo.test` | Tous |

Les personnes, l'entreprise et les fournisseurs sont fictifs. Le domaine `.test` est réservé et ne reçoit pas d'e-mails. Pour réinitialiser les données : `docker compose down -v && docker compose up --build`.

> ⚠️ Ces comptes et le secret JWT par défaut servent **uniquement à la démonstration**. Avant tout déploiement réel, retirez le profil `demo` et définissez `JWT_SECRET`, `POSTGRES_PASSWORD` et `MINIO_ROOT_PASSWORD`.

## Développement

Les commandes de lancement, de test et de migration de chaque brique, ainsi que les conventions du projet, sont décrites dans [CLAUDE.md](CLAUDE.md).

```bash
cd api && ./mvnw verify                               # API
cd web && npm ci && npm run lint && npm run build && npm test   # Web
cd ai && pip install -r requirements-dev.txt && pytest          # IA
cd mobile && flutter analyze && flutter test                    # Mobile
```

La CI GitHub Actions ([.github/workflows/ci.yml](.github/workflows/ci.yml)) exécute ces mêmes vérifications à chaque push et pull request.

## À faire plus tard

| Sujet | Détail | Phase prévue |
|---|---|---|
| Taille du bundle web | Vite signale un bundle JavaScript de plus de 500 Ko (polices Inter et Noto Sans Arabic comprises). Prévoir un découpage par page (`React.lazy`) et une réduction des sous-ensembles de polices. | Phase 10 |
