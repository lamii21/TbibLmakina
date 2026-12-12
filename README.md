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
| [simulator/](simulator/) | Simulateur IoT : 10 machines (heures, cycles, température) | Python 3.11, paho-mqtt |

Services d'infrastructure : PostgreSQL + pgvector, Mosquitto (MQTT) et MinIO (photos et documents).

## Prérequis

- Pour lancer le projet : **Docker Desktop** (ou Docker Engine avec Compose v2). C'est tout.
- Pour développer :
  - JDK 21 (Maven est fourni par `./mvnw`) ;
  - Node.js 22 ;
  - Python 3.11 ;
  - Flutter 3.47.9, canal stable (versions de référence : [docs/CONTRIBUTING.md](docs/CONTRIBUTING.md#versions-de-référence-toute-léquipe-et-la-ci)).

## Démarrage en une commande

```bash
docker compose up --build
```

Puis ouvrir :

| Service | URL |
|---------|-----|
| Back-office web | http://localhost:3000 (affiche « API connectée ») |
| API — health check | http://localhost:8080/api/health (sur le PC uniquement) |
| API — Swagger UI | http://localhost:8080/swagger-ui (sur le PC uniquement) |
| Service IA | http://localhost:8000/docs |
| Console MinIO | http://localhost:9090 |
| Broker MQTT | `localhost:1883` (WebSocket `9001`), sur le PC uniquement, comptes dans `.env` |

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

Gardez ces valeurs dans `.env` plutôt que dans une variable de session : `MINIO_API_PORT` sert aussi à construire les liens signés des documents. Si MinIO et l'API sont lancés avec des ports différents, les documents ne s'ouvrent plus (connexion refusée).

### Scanner les QR codes avec un téléphone

**Pour scanner les QR avec un téléphone : PC et téléphone sur le même Wi-Fi, lancer `detect-ip`, puis réimprimer les étiquettes.**

Les étiquettes QR (module Équipements) contiennent l'adresse du portail, et les documents s'ouvrent par des liens MinIO signés. Avec la valeur par défaut `localhost`, un téléphone ne peut rien ouvrir, car `localhost` désigne alors le téléphone lui-même. Il faut donc donner l'adresse IP du PC sur le Wi-Fi :

```powershell
.\scripts\detect-ip.ps1          # Windows (PowerShell)
```
```bash
./scripts/detect-ip.sh            # Linux, macOS, Git Bash
```

Le script détecte l'IPv4 du PC, en ignorant les cartes virtuelles WSL, VMware et VirtualBox, et écrit `PUBLIC_HOST=192.168.x.y` dans `.env` (créé à partir de `.env.example` s'il n'existe pas). On peut aussi imposer l'adresse : `detect-ip.ps1 -Ip 192.168.1.25` ou `detect-ip.sh 192.168.1.25`. Ensuite :

1. `docker compose up -d` pour recréer l'API avec la nouvelle adresse ;
2. réimprimer les étiquettes, car les anciennes pointent vers l'ancienne adresse (la fiche équipement signale un QR code en `localhost`) ;
3. si le téléphone n'atteint pas `http://IP_DU_PC:3000`, autoriser les ports 3000 et 9000 dans le pare-feu, pour le réseau privé.

Les ports du web et de MinIO sont publiés sur toutes les interfaces (0.0.0.0) par `docker-compose.yml`. Celui de l'API (8080) est publié sur **127.0.0.1 seulement** : depuis le Wi-Fi, l'API se joint par le web, `http://IP_DU_PC:3000/api` (relais nginx). C'est ce qui rend fiable la limitation des essais de PIN ([ADR 0008](docs/adr/0008-connexion-operateur-par-pin.md)). En HTTP sur le réseau local, le téléphone refuse le cookie de session, qui est marqué Secure. La connexion fonctionne, mais chaque rechargement de page redemande le mot de passe. Pour une démonstration seulement, mettre `DEMO_ALLOW_HTTP_COOKIE=true` dans `.env` :

- la variable n'agit que dans le profil Spring `demo` ;
- elle est désactivée par défaut ;
- l'API **refuse de démarrer** si on l'active dans un autre profil.

Voir [ADR 0006](docs/adr/0006-fichiers-qr-et-adresse-publique.md).

**Test de bout en bout de la phase 3** (PC, sans téléphone) : `./scripts/e2e-phase3.sh` rejoue par `http://PUBLIC_HOST:3000/api` le parcours opérateur (PIN, QR, DI machine arrêtée + photo), responsable (notification, transformation en OT) et technicien (démarrage, temps, rapport, remise en marche), puis la clôture. Il vérifie aussi que le port 8080 est fermé sur le Wi-Fi. À lancer sur des données de démo fraîches (`./scripts/demo-reset.sh --yes`).

### Tester sur un téléphone Android par câble

Sans Wi-Fi commun, ou sur un réseau qui isole les appareils (Wi-Fi d'école, d'entreprise), le téléphone peut joindre le PC par le câble USB. `adb reverse` fait suivre `localhost:3000` (web) et `localhost:9000` (photos et documents dans MinIO) du téléphone vers le PC.

1. **Activer le débogage USB** sur le téléphone : *Paramètres > À propos du téléphone > Informations sur le logiciel*, toucher 7 fois *Numéro de version* pour faire apparaître les *Options de développement*, puis y activer *Débogage USB*.
2. **Installer `adb`** sur le PC (Android SDK Platform-Tools, fourni avec Android Studio ou téléchargeable seul), brancher le téléphone et accepter l'empreinte du PC sur l'écran du téléphone.
3. **Vérifier que le téléphone est vu** :
   ```bash
   adb devices          # doit afficher le numéro de série suivi de « device » (pas « unauthorized »)
   ```
4. **Faire suivre les ports** :
   ```bash
   adb reverse tcp:3000 tcp:3000    # web et API (relais nginx /api)
   adb reverse tcp:9000 tcp:9000    # MinIO : photos, signatures, documents (URL signées)
   adb reverse --list               # contrôle
   ```
   Avec d'autres valeurs de `WEB_PORT` ou `MINIO_API_PORT` dans `.env`, faire suivre ces ports-là.
5. **Mettre `PUBLIC_HOST=localhost`** dans `.env`, puis `docker compose up -d`. Les QR codes pointent alors vers `http://localhost:3000/q/...` et les URL signées vers `http://localhost:9000`, deux adresses que le téléphone atteint par le câble. Réimprimer les étiquettes si elles ont été générées avec une autre adresse.
6. Sur le téléphone, ouvrir **http://localhost:3000/portal** dans Chrome (ou scanner une étiquette).

À savoir :
- les redirections sont perdues quand on débranche le câble ou que `adb` redémarre : relancer les deux commandes `adb reverse` ;
- `http://localhost` est un contexte sûr pour Chrome, qui accepte donc le cookie de session `Secure` sans HTTPS : `DEMO_ALLOW_HTTP_COOKIE` n'est en principe pas nécessaire par câble. Si un rechargement redemande quand même le PIN, le mettre à `true` comme pour le Wi-Fi ;
- pour revenir au Wi-Fi : `adb reverse --remove-all`, puis `detect-ip` et `docker compose up -d`.

L'application mobile du technicien utilise le même tunnel : voir [mobile/README.md](mobile/README.md).

### Remettre la démo à zéro

```powershell
.\scripts\demo-reset.ps1        # Windows ; -Yes pour ne pas demander confirmation
```
```bash
./scripts/demo-reset.sh          # Linux, macOS, Git Bash ; --yes pour ne pas demander confirmation
```

Le script :

1. supprime et recrée la base PostgreSQL ;
2. vide le bucket MinIO ;
3. redémarre l'API, qui rejoue les migrations et réinsère la PME fictive.

Les autres services restent en place. Toutes les saisies faites depuis sont perdues (relevés, documents, comptes créés). Pour tout effacer, y compris les volumes : `docker compose down -v`.

### Dates et fuseau horaire

- Tous les horodatages sont stockés en UTC (`timestamptz`) et l'API renvoie de l'ISO 8601 UTC.
- Le web affiche toujours l'heure de l'usine (`Africa/Casablanca`), quel que soit le réglage du poste.
- Le décalage horaire du Maroc change selon les années. Gardez les images à jour avec `docker compose build --pull`. Les tags utilisés (`eclipse-temurin:21-jre`, `nginx:1.30-alpine`, `node:22-alpine`) sont reconstruits par leurs éditeurs avec les correctifs et la tzdata récente, sans changer de version. Dependabot propose chaque mois, en une PR par écosystème, les mises à jour mineures et correctifs ; les mises à jour majeures sont ignorées ([ADR 0007](docs/adr/0007-politique-de-versions-dependabot.md)). L'API trace au démarrage la version de sa base tz (`Time zones: ... tzdb=...`).

## Déploiement réel

La configuration Docker fournie sert au **développement et à la démonstration**. Un vrai déploiement se fait **en HTTPS**, derrière un reverse proxy avec un certificat TLS :

- `PUBLIC_HOST` est alors un nom de domaine ;
- le cookie de session reste Secure, donc `DEMO_ALLOW_HTTP_COOKIE` reste à `false` et le profil `demo` est retiré de `SPRING_PROFILES_ACTIVE` ;
- `JWT_SECRET`, `POSTGRES_PASSWORD` et `MINIO_ROOT_PASSWORD` sont définis avec des valeurs fortes ;
- MinIO est servi lui aussi en HTTPS, car les liens signés des documents utilisent `MINIO_PUBLIC_ENDPOINT`.

## Comptes de démonstration

Au premier démarrage, le profil `demo` (actif par défaut) crée une PME **fictive**, Atlas Emboutissage SARL. Elle comprend :
- 2 sites (Casablanca et Tanger) ;
- 6 lignes de production ;
- 40 équipements : presses, tours et centres CNC, compresseurs, convoyeurs, robots de soudure, four, groupe électrogène… ;
- les 12 comptes ci-dessous ;
- 7 demandes d'intervention et 8 ordres de travail couvrant tous les statuts, dont 2 OT planifiés sur des machines critiques (consignation à faire) et 14 codes de panne ;
- 8 plans préventifs ;
- un **historique de référence** de 12 mois : environ 50 OT clôturés (60 % de correctifs avec temps d'arrêt, 40 % de préventifs), générés à partir d'une graine fixe. Trois machines « à problème » (CAS-PRS-02, TNG-CNV-02, CAS-TRN-03) concentrent les pannes ;
- 6 fournisseurs, 40 pièces détachées rattachées aux équipements et 12 mois de mouvements de stock. Trois pièces sont sous le seuil : le filtre séparateur attendu par l'OT en attente de pièce, avec une demande d'achat envoyée, et deux pièces avec un brouillon automatique.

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

**Portail opérateur** (scan d'un QR code, `/q/<jeton>`) : connexion par **matricule + PIN**, sans e-mail.

| Opérateur | Matricule | PIN |
|---|---|---|
| Fatima Zahra Idrissi (Casablanca) | `OP-0001` | `4739` |
| Omar Bennani (Tanger) | `OP-0002` | `4739` |

Le PIN de démo se change avec `DEMO_PIN` ; un PIN trivial (0000, 1234, 2580…) est refusé. Après 5 PIN faux, le compte est verrouillé 15 minutes ; après 20 échecs depuis la même adresse en 10 minutes, cette adresse doit attendre (le portail affiche « Trop d'essais, réessayez dans X minutes »). Sous Docker Desktop, tous les téléphones du Wi-Fi partagent ce budget (voir l'ADR 0008).

Le portail se signale en 3 écrans (machine arrêtée ? urgence → description, photo, heure du constat → vérification), puis l'opérateur suit ses demandes sur `/portal`. Un responsable ou un technicien qui scanne un QR se connecte par e-mail ; le responsable est renvoyé vers la fiche de l'équipement.

**Démonstration au téléphone en HTTP** : mettez `DEMO_ALLOW_HTTP_COOKIE=true` dans `.env` puis `docker compose up -d`. Sinon, le navigateur du téléphone refuse le cookie de session (attribut `Secure` sur une adresse `http://`), et un rechargement de page redemande le PIN ou le mot de passe.

Les personnes, l'entreprise et les fournisseurs sont fictifs. Le domaine `.test` est réservé et ne reçoit pas d'e-mails. Pour réinitialiser les données : `docker compose down -v && docker compose up --build`.

> ⚠️ Ces comptes et le secret JWT par défaut servent **uniquement à la démonstration**. Avant tout déploiement réel, retirez le profil `demo` et définissez `JWT_SECRET`, `POSTGRES_PASSWORD` et `MINIO_ROOT_PASSWORD`.

## Développement

Les commandes de lancement, de test et de migration de chaque brique, les versions de référence et les conventions du projet sont décrites dans [docs/CONTRIBUTING.md](docs/CONTRIBUTING.md).

```bash
cd api && ./mvnw verify                               # API
cd web && npm ci && npm run lint && npm run build && npm test   # Web
cd web && npm run e2e                                           # Web, rendu et captures (pile Docker lancée)
# Pile isolée sur un autre port : E2E_BASE_URL=http://localhost:13000 et ajouter cette origine
# à CORS_ALLOWED_ORIGINS, sinon l'API répond 403.
cd ai && pip install -r requirements-dev.txt && pytest          # IA
cd mobile && flutter analyze && flutter test                    # Mobile
```

La CI GitHub Actions ([.github/workflows/ci.yml](.github/workflows/ci.yml)) exécute ces mêmes vérifications à chaque push et pull request.

Les vérifications à faire à la main (téléphone, navigateur, scan QR, câble USB) sont regroupées par phase dans [docs/recette-manuelle.md](docs/recette-manuelle.md), exécutée en fin de projet.

## Modules livrés

| Phase | Module | Exigences | Contenu |
|---|---|---|---|
| 1 | Socle de l'API | ENF-20, ENF-21 | Authentification JWT + refresh token, RBAC, utilisateurs, sites, ateliers et lignes, audit, données de démo |
| 2 | Équipements | EF-01 à EF-07 | Arborescence illimitée, fiches, recherche, documents MinIO, étiquettes QR (A4 Avery L7160), compteurs et relevés (saisie, import CSV), historique |
| 3a | Interventions (API) | EF-10 à EF-18, EI-07 | Connexion opérateur par matricule + PIN, DI (QR, photo, machine à l'arrêt), validation / rejet / transformation en OT, machine à états des OT avec historique, affectation et charge, rapport (codes de panne, temps, photos, signature), consignation LOTO bloquante, temps d'arrêt, notifications |
| 3b | Interventions (web) | EF-10 à EF-18, EI-07 | Portail opérateur `/q/<jeton>` (pavé PIN, DI en 3 écrans, mes demandes), boîte de réception des DI, liste et Kanban des OT (colonnes interdites grisées), planning semaine × technicien par glisser-déposer, fiche OT (rapport, temps, photos, signature, consignation, réouverture, historique), cloche de notifications, administration des codes de panne, du modèle de consignation et des PIN — en français et en arabe |
| 4a | Préventif et IoT (API, simulateur) | EF-20 à EF-24, EI-15 | Plans préventifs (calendrier, compteur, mixte) et gammes (case à cocher, mesure avec seuils, photo), génération automatique des OT toutes les 15 min sans doublon, échéances et retards, charge prévisionnelle sur 3 mois, télémétrie MQTT (un relevé par minute, rétention 90 jours), alertes de température avec DI, simulateur de 10 machines (dérive, arrêt, mode accéléré) |
| 4b | Préventif et IoT (web) | EF-20 à EF-24, EI-15 | Liste des plans (retards en rouge, OT ouvert), fiche (échéance calculée, rythme du compteur, OT générés, « générer maintenant »), formulaire avec éditeur de gamme par glisser-déposer (souris, tactile, clavier), calendrier de charge sur 3 mois, onglet Préventif de l'équipement, courbe des compteurs (bande min-max, seuils d'alerte) et réglages de télémétrie, page des alertes (prise en compte, DI depuis l'alerte) et pastille d'en-tête, gamme à remplir sur l'OT (mesure hors seuil en rouge, DI en un clic) — en français et en arabe |
| 5a | Stock (API) | EF-30 à EF-34, EI-14 | Catalogue de pièces (catégorie, emplacement magasin/allée/casier, criticité, photo, fournisseurs avec délai et prix, équipements compatibles), journal des mouvements (entrée, sortie sur OT, retour, inventaire) avec stock jamais négatif sous accès concurrent, PMP recalculé à chaque entrée, réservations sur les OT et transfert d'urgence, coût des pièces imputé à l'OT et à l'équipement, alerte de seuil au magasinier et demande d'achat automatique unique (brouillon → envoyée → reçue), point de commande dynamique avec sa formule, valorisation et classes ABC |
| 5b | Stock (web) | EF-30 à EF-34, EI-14 | Catalogue filtrable (catégorie, magasin, sous le seuil), fiche pièce (physique / réservé / disponible, journal des mouvements, fournisseurs, équipements compatibles, OT qui réservent, point de commande avec sa formule), réception rapide par scan ou saisie de la référence, inventaire avec écart et motif, demandes d'achat (envoi, réception, annulation), tableau des alertes de stock, onglet Pièces de l'OT (réserver, sortir, retourner, transfert d'urgence, coût) et de l'équipement — en français et en arabe, montants en MAD |
| 7a | Synchronisation hors ligne (API) | ENF-01 à ENF-06, ENF-41, §7.1 | Téléchargement incrémental `GET /api/sync/changes` (curseur sûr face aux transactions longues, 410 après 30 jours), retrait des OT désaffectés et des liens supprimés (traces purgées à 30 jours), fusion champ par champ avec la valeur lue, « la transition la plus avancée gagne » sauf retour en arrière décidé au bureau, travail sur OT annulé et ajouts tardifs signalés, conflits tranchés par le responsable du site (`/api/sync-conflicts`) — ADR 0015 |
| 7b-1 | Synchronisation hors ligne (mobile) | ENF-01 à ENF-06, ENF-12, §7.1 | Base locale v2 (migration testée), téléchargement incrémental, version et valeurs de base figées à la saisie, envoi en parallèle par OT (ordre de l'OT gardé, pièces comprises), OT retiré gardé tant qu'il a des saisies à envoyer, bandeaux « conflit en attente » et « retiré de cet OT » — ADR 0015 |
| 7b-2 | Conflits de synchronisation (web) | §7.1, ENF-41 | Page des conflits (ouverts, tranchés, par OT), panneau par nature (champ, transition refusée, ajout tardif) avec l'effet exact de chaque décision, commentaire exigé pour rejouer une transition, ajouts liés à une annulation tranchés avec elle, pastille et bandeau sur la fiche OT, notification — en français et en arabe — ADR 0015 |

**Simulateur IoT** (profil Compose `iot`, activé par `COMPOSE_PROFILES=iot` dans `.env.example`) : 10 machines publient toutes les 5 s. Pilotage pendant une démo :

```bash
docker compose exec simulator python -m simulator.ctl drift CAS-PRS-01 --rate 3   # la température monte de 3 °C/min (seuil 60 °C)
docker compose exec simulator python -m simulator.ctl reset CAS-PRS-01            # fin de la dérive
docker compose exec simulator python -m simulator.ctl stop TNG-CMP-01             # arrêt, puis restart
docker compose exec simulator python -m simulator.ctl accelerate --scale 1440     # 1 minute = 1 jour pour les compteurs
```

`./scripts/e2e-iot.sh` rejoue le scénario complet : en mode accéléré, la vidange de CAS-CMP-01 (due dans 48 h de marche) génère un OT préventif ; une dérive de CAS-PRS-01 lève une alerte, notifie la responsable, qui crée une DI.

**Import CSV des relevés** (fiche équipement, onglet Compteurs) : une ligne par relevé, `equipment_code;meter_name;value;read_at`, séparateur `;` ou `,`, virgule décimale acceptée, dates ISO 8601 ou `30/11/2026 08:00` (heure de Casablanca). L'import est en tout ou rien : la moindre ligne invalide, par exemple un compteur qui recule, bloque tout l'import et chaque erreur est listée avec son numéro de ligne.

```csv
equipment_code;meter_name;value;read_at
CAS-PRS-01;Heures de marche;24512,5;30/11/2026 08:00
```

## À faire plus tard

| Sujet | Détail | Phase prévue |
|---|---|---|
| Taille du bundle web | Vite signale un bundle JavaScript de plus de 500 Ko (polices Inter et Noto Sans Arabic comprises). Prévoir un découpage par page (`React.lazy`) et une réduction des sous-ensembles de polices. | Phase 10 |
