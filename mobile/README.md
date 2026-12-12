# TbibLmakina — application du technicien

Application Android du technicien de maintenance (EF-40 à EF-45), **hors ligne d'abord** : l'interface ne
lit et n'écrit que la base locale chiffrée. La synchronisation est la seule à parler à l'API.
Décisions : [ADR 0014](../docs/adr/0014-application-mobile-hors-ligne.md) et
[ADR 0015](../docs/adr/0015-synchronisation-incrementale-et-conflits.md) (synchronisation).

- Phase 6a : connexion, « Mes OT du jour », synchronisation, scan QR hors ligne, dossier de l'équipement
  (compteurs, historique, documents, pièces compatibles), saisie de relevés.
- Phase 6b : exécution des OT hors ligne. Transitions (copie restreinte de la machine à états, vérifiée
  contre le contrat de l'API), consignation des machines de criticité A (étapes, photo de preuve),
  chronomètre et temps saisis, gamme (case, mesure avec seuils, photo), sortie et retour de pièces,
  rapport (codes de panne, compte rendu, heure de remise en marche), photos avant/après, signature,
  passage à Terminé avec la liste de ce qui manque, DI rapide depuis le dossier d'une machine.
  Notifications push préparées mais inactives tant qu'aucun projet Firebase n'est configuré.
- Phase 7b-1 : synchronisation robuste. Téléchargement incrémental (`/api/sync/changes`, curseur, 410 =
  téléchargement complet sans toucher à la file), version et valeurs de base gelées à la saisie (fusion
  champ par champ et retour en arrière détectés par le serveur), envoi en parallèle de 4 OT au plus,
  conflits et retrait d'un OT affichés sur la fiche.

## Lancer l'application

Prérequis : Flutter **3.47.9** (canal stable), Android SDK, un téléphone Android (mode développeur et
débogage USB activés) ou un émulateur. La pile Docker du dépôt doit tourner (`docker compose up -d` à la
racine), avec les données de démo.

L'adresse de l'API se choisit à la compilation avec `--dart-define=API_BASE_URL=...` :

| Cas | Commande | `API_BASE_URL` |
|---|---|---|
| Téléphone branché en USB (par défaut) | `adb reverse tcp:3000 tcp:3000` puis `flutter run` | `http://localhost:3000/api` |
| Émulateur Android | `flutter run --dart-define=API_BASE_URL=http://10.0.2.2:3000/api` | `10.0.2.2` = le PC vu de l'émulateur |
| Téléphone sur le même Wi-Fi | `flutter run --dart-define=API_BASE_URL=http://<PUBLIC_HOST>:3000/api` | IP du PC (`scripts/detect-ip`) |

- L'API passe par nginx (port 3000) : le port 8080 n'est publié que sur `127.0.0.1` du PC.
- Par USB, les documents et photos (URL signées de MinIO) passent par `adb reverse tcp:9000 tcp:9000`
  quand `PUBLIC_HOST=localhost` ; avec l'IP Wi-Fi du PC, le téléphone doit être sur ce Wi-Fi.

**« Pas de connexion au serveur » alors que la pile tourne ?** Le tunnel `adb reverse` disparaît après
un débranchement du câble, un `adb kill-server` ou un redémarrage du PC. Vérifier, puis recréer :

```bash
adb reverse --list                # doit lister tcp:3000 (et tcp:9000)
adb reverse tcp:3000 tcp:3000     # API (nginx)
adb reverse tcp:9000 tcp:9000     # MinIO : documents et photos (MINIO_API_PORT si modifié)
```

Puis « Synchroniser » dans l'app : un tunnel recréé n'est pas un retour du réseau pour Android.
Couper le Wi-Fi ne coupe pas le tunnel USB : pour tester le hors ligne par USB,
`adb reverse --remove tcp:3000`.
- Le HTTP n'est autorisé qu'en debug et profile (`android/app/src/{debug,profile}/AndroidManifest.xml`).
  Une version release doit parler à une API en HTTPS.
- `--dart-define=DOCUMENT_CACHE_MB=200` règle la taille du cache des documents (200 Mo par défaut).

Compte de démo technicien : `imane.berrada@atlas-demo.test` / `Demo@2026!` (liste complète dans le
README racine). Seuls les comptes TECHNICIAN sont acceptés.

## Architecture

```
lib/
  app/          providers Riverpod, routeur go_router (redirection selon la session), MaterialApp
  core/         configuration, UUID v7, QR, écart d'horloge, heures de l'usine (Africa/Casablanca)
  data/
    local/      base drift chiffrée par SQLCipher (clé de 256 bits dans le Keystore), secrets
    remote/     client dio : en-tête X-Client: mobile, refresh unique avec rotation, erreurs RFC 9457
    queue/      file pending_operations, rejeu par groupe d'envoi (ordre) et groupe de blocage (refus), un gestionnaire par type
    push/       enregistrement facultatif du jeton de notification (PUT/DELETE /api/me/push-device)
    sync/       synchronisation : envoi de la file puis flux incrémental /api/sync/changes
    repositories/  ce que lisent et écrivent les écrans
  ui/           écrans (connexion, Mes OT, synchro, scan, équipement, OT, réglages)
  l10n/         textes FR / AR (ARB) et code généré
```

Règles à respecter :

- **Une saisie = une écriture locale + une opération dans la file, dans la même transaction.** Les
  identifiants des objets créés sur le téléphone sont des UUID v7 : un renvoi ne crée pas de doublon.
- **Une opération ne quitte la file qu'après une réponse 2xx.** Ni une erreur réseau, ni une session
  expirée, ni un redémarrage ne la suppriment. Une session expirée redemande la connexion, sans toucher à
  la base locale (CLAUDE.md, phase 7).
- Les opérations d'un même **groupe d'envoi** partent une à une dans l'ordre de saisie. Toutes celles
  d'un OT, sorties et retours de pièces compris, ont `work-order:<id>` ; jusqu'à 4 groupes (OT différents,
  compteurs, DI) partent en parallèle (ENF-12). Un refus du serveur (4xx) met l'opération en échec et
  bloque **son groupe de blocage** seulement (`work-order:<id>`, `part:<id>`, `meter:<id>`) : une sortie
  de pièce refusée ne bloque jamais le rapport ni le passage à Terminé (ADR 0014, ADR 0015).
- Une transition envoie la version lue **au moment de la saisie** (`base_version`, jamais relue), et le
  rapport et la gamme envoient les valeurs lues avant la saisie (`payload.base`). Le serveur fusionne champ
  par champ ; un conflit réel est gardé (`X-Sync-Conflict`) et tranché par le responsable.
- Les horodatages saisis sur le téléphone sont corrigés de l'écart d'horloge mesuré sur l'en-tête `Date`
  de l'API, au moment de l'envoi. Au-delà de 5 minutes, l'app avertit le technicien.
- Une base locale appartient à un technicien. Un autre compte n'est accepté que si la file est vide.
- Les statuts d'OT proposés viennent des `allowedTransitions` du serveur ; après un changement de statut
  local pas encore envoyé, de la copie restreinte `core/work_order_state_machine.dart`, que
  `test/core/work_order_state_machine_test.dart` compare à `docs/contracts/work-order-transitions.json`.
- Photos et signature : fichier dans le stockage privé de l'app (JPEG de 1600 px au plus, qualité 80,
  redimensionné par `image_picker`), envoyé par la file avec son `id` client, supprimé après le 2xx.
- Chiffres latins pour les codes, numéros, quantités et heures, y compris en arabe (widget `Ltr`).
- Boutons et zones tactiles d'au moins 56 dp (mode gants, EI-04).

## Code généré

Les fichiers générés sont commités ; la CI vérifie qu'ils sont à jour.

```bash
dart run build_runner build --delete-conflicting-outputs   # base drift (lib/data/local/database.g.dart)
flutter gen-l10n                                           # textes (lib/l10n/gen/), depuis lib/l10n/app_*.arb
```

Les dates sont stockées en texte ISO 8601 UTC (`build.yaml`) et relues en UTC.

Changer le schéma de la base : incrémenter `schemaVersion`, puis lancer `dart run drift_dev make-migrations`.
Il fige le schéma dans `drift_schemas/` et génère `lib/data/local/database.steps.dart` et
`test/drift/default/generated/`. Écrire ensuite l'étape `from<N>To<N+1>` et compléter
`test/drift/default/migration_test.dart`.

## Tests

```bash
flutter analyze
flutter test --coverage
```

Le scénario de recette de la phase 6b (OT de CAS-TRN-03 exécuté hors ligne jusqu'à Terminé, puis
synchronisé ; la sortie de pièce refusée reste en échec sans bloquer le reste) est écrit une fois dans
`test/support/offline_execution_scenario.dart` et tourne deux fois :

```bash
flutter test test/integration                       # sur le PC et en CI (comprise dans flutter test)
flutter test integration_test -d <id de l'appareil>  # sur le téléphone (flutter devices), vrai SQLCipher Android
```

Bout en bout contre la vraie pile Docker (données de démo, hors CI), sur deux techniciens et le bureau :

```bash
E2E_API_URL=http://localhost:8080/api flutter test test/e2e
```

Les tests de l'hôte utilisent la même bibliothèque SQLCipher que le téléphone (hook de `package:sqlite3`,
`hooks.user_defines` dans `pubspec.yaml`) : le chiffrement de la base est testé sur le PC et en CI.
