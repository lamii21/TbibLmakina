# ADR 0014 — Application mobile du technicien : base locale, file d'opérations et synchronisation simple

- **Statut** : Acceptée
- **Date** : 2026-12-08
- **Exigences** : EF-40 à EF-45, EI-04, EI-07, ENF-01 à ENF-06, ENF-11, ENF-20, ENF-22, §7.1

## Contexte

Le technicien travaille au pied des machines, souvent sans réseau (sous-sol, atelier blindé). Le cahier des charges fait du hors ligne l'exigence centrale : **aucune saisie ne doit être perdue** (EF-43). La phase 6 livre l'application Flutter du technicien ; la phase 7 livrera la synchronisation incrémentale, la résolution des conflits et l'envoi en arrière-plan. L'architecture de la phase 6 doit donc déjà permettre la phase 7 sans réécriture.

## Décision

### 1. L'interface ne parle jamais à l'API

```
UI (écrans, riverpod)  ──►  repositories  ──►  base locale drift (SQLCipher)
                                   │
                                   └──►  pending_operations  ──►  SyncService  ──►  client API (dio)
```

- Les écrans lisent des flux drift et écrivent par les repositories. Un repository écrit la donnée locale **et** l'opération à envoyer **dans la même transaction SQLite** : une saisie ne peut pas exister sans son opération, ni l'inverse.
- Seul `SyncService` appelle l'API. Gestion d'état `flutter_riverpod`, navigation `go_router`, secrets dans `flutter_secure_storage`.
- **Base chiffrée** (ENF-22) : drift sur SQLCipher, clé aléatoire de 256 bits générée au premier lancement et gardée dans `flutter_secure_storage` (Keystore Android).
- Les identifiants des objets créés sur le téléphone sont des UUID v7 (ENF-01, ADR 0002), acceptés tels quels par l'API.

### 2. La file `pending_operations`

| Colonne | Rôle |
|---|---|
| `id` | UUID v7 de l'opération |
| `seq` | ordre local strict (entier croissant) : la file est rejouée dans cet ordre (ENF-03) |
| `type`, `entity_type`, `entity_id` | quoi, sur quel objet |
| `group_id` | groupe de blocage (voir ci-dessous) |
| `base_version` | version serveur de l'objet au moment de la saisie (`PUT` à verrouillage optimiste) |
| `payload` | corps JSON de la requête (horodatages en heure du téléphone, corrigés à l'envoi) |
| `created_at`, `attempts`, `last_error`, `last_error_code`, `state` | suivi : `PENDING` ou `FAILED` |

**Idempotence de chaque type d'opération** : un rejeu après une coupure au mauvais moment (requête reçue, réponse perdue) ne crée jamais de doublon.

| Opération | Endpoint | Rejouable parce que… |
|---|---|---|
| Relevé de compteur | `POST /api/meters/{id}/readings` | `id` client (ADR 0005) |
| Temps passé | `POST /api/work-orders/{id}/labor` | `id` client ; le chronomètre tourne **sur le téléphone**, `labor/start` et `labor/stop` (heure du serveur, non rejouables) ne sont pas utilisés |
| Sortie, retour de pièce | `POST …/parts/issues`, `…/returns` | `id` client (ADR 0013) |
| DI | `POST /api/work-requests` | `id` client |
| Photo, signature, preuve LOTO, photo d'étape, photo de DI | `POST …/attachments`, `…/tasks/{id}/photo`, `…/photos` | `id` client ajouté en phase 6 : même id et même contenu → 200 avec la pièce jointe existante ; même id, autre contenu → 409 |
| Étape de gamme, étape de consignation, rapport | `PUT` | corps complet, même résultat à chaque envoi |
| Fin de consignation | `POST …/lockout/complete` | renvoie l'état si la consignation est déjà terminée |
| Transition | `POST …/transitions` | un 409 `INVALID_TRANSITION` dont le statut serveur est déjà la cible est traité comme un succès |

**Rejeu** :

- erreur réseau, délai dépassé ou 5xx : l'opération reste `PENDING`, `attempts` augmente, le rejeu s'arrête et reprendra plus tard ;
- 401 : tentative de refresh ; s'il échoue, l'application redemande la connexion (§4) ; `attempts` ne change pas ;
- 404, 409 (`CONCURRENT_MODIFICATION`, `INSUFFICIENT_STOCK`…) ou 422 : l'opération passe `FAILED`, **elle est conservée** et affichée dans l'écran Synchronisation avec son erreur et un bouton Réessayer ; les opérations suivantes **du même groupe** attendent, les autres groupes continuent ;
- versions : un `PUT` envoie la dernière version renvoyée par le serveur pour cet objet (rapport puis transition sur le même OT), ce qui garde le verrouillage optimiste sans inventer de conflit avec soi-même. Un 409 `CONCURRENT_MODIFICATION` signale une vraie modification concurrente (responsable au bureau) : `FAILED`, résolu à la main en phase 6, par fusion en phase 7.
- *Précisions de la phase 6b* :
  - la version acquittée est **enregistrée dans la base locale** (`server_version` de l'OT et de l'étape de gamme) à chaque réponse 2xx, et non gardée en mémoire le temps d'un rejeu : un rejeu coupé au milieu reprend avec la bonne version ;
  - réponse perdue : un 409 `CONCURRENT_MODIFICATION` sur le rapport ou une étape de gamme déclenche une relecture ; si le serveur contient déjà exactement la saisie, l'opération est acquittée. Un `INVALID_TRANSITION` dont le statut serveur est la cible est acquitté de même, puis l'OT est relu pour sa version ;
  - une opération `FAILED` sur `CONCURRENT_MODIFICATION` que le technicien choisit de « Réessayer » relit la version actuelle du serveur : il a décidé d'écraser la modification du bureau ;
  - une pièce jointe dont le fichier local a disparu (stockage effacé) passe `FAILED` avec `LOCAL_FILE_MISSING`.

**Groupes** : toutes les opérations d'un OT (statut, rapport, temps, photos, gamme, consignation) partagent le groupe de l'OT ; **les sorties et retours de pièces ont un groupe par pièce** (`part:<id>`). Une sortie refusée ne bloque donc ni le rapport ni le passage à Terminé (§7).

### 3. Synchronisation simple de la phase 6

Au démarrage, au retour au premier plan et sur le bouton « Synchroniser » : **envoi de la file, puis téléchargement**.

- Périmètre (ENF-06) :
  - tous les équipements du site du technicien, avec leur `qr_token` (ADR 0006) : un scan est résolu dans la base locale, sans réseau (ENF-11) ;
  - les OT ouverts du technicien (l'API ne renvoie que les siens), avec gamme, consignation, temps, photos, pièces ;
  - pour les machines de ces OT : compteurs, historique récent, liste des documents, pièces compatibles et leur disponible ; pour les autres machines, à la demande quand le réseau est là, puis en cache ;
  - codes de panne ; tableau des transitions (`GET /api/meta/work-order-transitions`).
- Un objet qui a encore des opérations en attente **garde ses valeurs locales** au téléchargement.
- Documents PDF : téléchargés à l'ouverture (URL signée de 10 min) puis gardés dans un cache limité à **200 Mo par défaut**, en évinçant les documents ouverts le moins récemment.
- Indicateur (EF-44) : vert = à jour, orange = N opérations en attente, rouge = au moins une opération `FAILED` ou dernière synchro en erreur.

### 4. Authentification mobile et reconnexion sans perte

- Connexion e-mail + mot de passe avec `X-Client: mobile` (ADR 0008) : refresh token de 30 jours dans le corps de la réponse, gardé dans `flutter_secure_storage` ; access token de 15 min en mémoire seulement. Rotation à chaque refresh.
- Si le refresh échoue (expiré, révoqué par `revoke-sessions`, `REFRESH_TOKEN_REUSED`), l'application **redemande la connexion sans jamais toucher à la base locale ni à `pending_operations`** ; la file part après la reconnexion. Une déconnexion volontaire avec des opérations en attente avertit et conserve la file.
- **Un seul technicien par base locale** : la base retient l'utilisateur qui l'a remplie. Si un autre compte se connecte alors que des opérations sont en attente, la connexion est refusée avec un message qui nomme le compte précédent, le nombre d'opérations et l'action à faire : « 3 opérations de Imane Berrada attendent l'envoi. Demandez à Imane Berrada de se reconnecter pour synchroniser. » Sans opération en attente, le cache de lecture est vidé et resynchronisé pour le nouveau compte.

### 5. Horloge du téléphone

L'heure d'un téléphone peut être fausse (réglage manuel, batterie retirée). Les horodatages saisis sur le téléphone fondent pourtant le MTTR et la disponibilité (EF-16).

- À chaque réponse de l'API, le client mesure l'écart entre l'en-tête `Date` du serveur et l'heure locale (milieu de l'aller-retour), et tient une **moyenne glissante** des dernières mesures, enregistrée dans `sync_state`.
- Les horodatages saisis sur le téléphone (début et fin des temps passés, heure de remise en marche, `observedAt` des DI, `readAt` des relevés, `occurredAt` des mouvements) sont **stockés en heure du téléphone et corrigés de l'écart connu au moment de l'envoi**.
- Au-delà de 5 minutes d'écart (la tolérance de l'API), l'application affiche « L'heure du téléphone est incorrecte ».

### 6. Machine à états : copie restreinte côté mobile

Le web n'utilise que les `allowedTransitions` renvoyés par l'API. Le mobile ne le peut pas : après un démarrage hors ligne, les transitions en cache correspondent encore à l'ancien statut. Le mobile contient donc une **copie restreinte aux transitions du droit EXECUTE** (PLANNED → IN_PROGRESS, IN_PROGRESS ⇄ WAITING_PARTS, IN_PROGRESS → DONE), avec leurs conditions (consignation, gamme complète, rapport, temps, heure de remise en marche).

- Un OT sans opération en attente suit les `allowedTransitions` du serveur ; la copie ne sert qu'après un changement de statut local.
- L'API publie le tableau complet par `GET /api/meta/work-order-transitions`, issu de `WorkOrderStateMachine` (conditions comprises), et une copie versionnée dans `docs/contracts/work-order-transitions.json` que `WorkOrderTransitionsContractTest` maintient identique au code. Un test du mobile vérifie que sa copie est un **sous-ensemble exact** de ce fichier : une modification de la machine à états casse le test mobile tant que la copie n'est pas mise à jour.
- L'API reste l'autorité : un refus au rejeu suit la règle du §2.

### 7. Pièces sorties hors ligne

Une sortie hors ligne peut être refusée au retour du réseau si le stock a été consommé entre-temps (409 `INSUFFICIENT_STOCK`). La pièce a pourtant été prise physiquement.

- Côté mobile : l'opération passe `FAILED` dans son groupe de pièce, visible dans l'écran Synchronisation ; le rapport et le passage à Terminé partent quand même.
- Côté API : une sortie refusée venant du mobile (`X-Client: mobile`) envoie aux magasiniers la notification `STOCK_DISCREPANCY` (OT, pièce, quantités demandée et disponible), une seule fois par mouvement, pour régulariser par un ajustement d'inventaire. Le mobile n'envoie jamais une quantité de stock (§7.1, ADR 0013).

### 8. Photos et signature

Redimensionnées à la prise de vue par `image_picker` (JPEG, 1600 px au plus, qualité 80 ; *phase 6b : remplace `flutter_image_compress`, une dépendance native de moins pour le même résultat*), stockées dans le répertoire privé de l'application, envoyées par la file avec leur `id` client. Le fichier local n'est supprimé qu'après la réponse 2xx.

### 9. Notifications push (EF-45)

`firebase_messaging` côté mobile, FCM HTTP v1 côté API. **Firebase est facultatif des deux côtés** : sans configuration, l'application et l'API fonctionnent normalement, sans push. L'API pousse les affectations d'OT après le commit, sur le canal « urgent » pour les priorités HIGH et CRITICAL ; le téléphone enregistre son jeton (`PUT /api/me/push-device`) et le retire à la déconnexion ; `revoke-sessions` retire tous les appareils de l'utilisateur.

*Phase 6b* : l'enregistrement du jeton (`data/push/push_registration.dart`) passe par une source abstraite (`PushTokenSource`). Le dépôt ne contient pas de projet Firebase (`google-services.json` est propre à chaque déploiement) : la source par défaut ne fournit aucun jeton, l'écran Réglages affiche « Non configurées » et l'application ne dépend pas de `firebase_messaging`. Brancher FCM = ajouter la dépendance et le fichier de configuration, puis fournir une `PushTokenSource` qui lit le jeton FCM ; rien d'autre ne change. L'enregistrement n'est jamais mis dans la file : un échec est réessayé au démarrage suivant.

## Conséquences

- La phase 7 garde la base locale, la file et le moteur de rejeu ; elle remplace le téléchargement complet par un flux incrémental et la règle « `FAILED` puis action manuelle » par la fusion du §7.1.
- **Limites assumées de la phase 6** :
  - une transition rejouée prend l'heure du serveur pour `actual_start` / `actual_end` ; l'heure de remise en marche, elle, vient du téléphone (corrigée de l'écart). L'horodatage client des transitions arrive en phase 7 ;
  - un téléphone n'a qu'un propriétaire de base locale à la fois : si un technicien perd son téléphone avec des opérations en attente, elles ne peuvent être envoyées que par lui ;
  - les photos en attente sont dans le stockage privé de l'application, hors de la base chiffrée ;
  - le téléchargement fait plusieurs appels par OT et par machine (suffisant pour une dizaine d'OT ouverts) ;
  - pas de synchronisation en arrière-plan : elle se fait application ouverte.
- La règle web « jamais de copie de la machine à états » reste vraie pour le web ; le mobile y déroge pour la seule raison du hors ligne, sous le contrôle du test de contrat.
