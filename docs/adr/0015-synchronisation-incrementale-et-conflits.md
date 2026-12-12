# ADR 0015 — Synchronisation incrémentale et résolution des conflits

- **Statut** : Acceptée
- **Date** : 2026-12-11
- **Exigences** : ENF-01 à ENF-06, ENF-12, ENF-41, §7.1 du cahier des charges
- **Complète** : ADR 0014 (file d'opérations du mobile), ADR 0009 (machine à états des OT)

## Contexte

La phase 6 a livré une file d'opérations idempotente : chaque saisie du technicien est rejouée vers les endpoints habituels jusqu'à un 2xx. Il manquait trois choses :

- un **téléchargement incrémental** : le téléphone relisait tout ;
- une règle quand deux personnes ont modifié la même donnée pendant la coupure ;
- un moyen de **retirer** du téléphone ce qui n'est plus à lui.

Le §7.1 du cahier des charges fixe les règles de fusion :

- fusion champ par champ ;
- pour le statut, la transition la plus avancée gagne ;
- ajout seul pour les pièces, les photos et les temps ;
- le stock est recalculé côté serveur ;
- validation manuelle d'un conflit réel.

La phase 7 est découpée en 7a (API, cette ADR) et 7b (mobile et page web des conflits). Pas d'endpoint `/sync/batch` : la file continue d'appeler les endpoints métier, qui restent la seule porte d'écriture.

## Décision

### 1. Horodatage de changement par trigger (V16)

- Les tables lues par le mobile reçoivent une colonne `changed_at timestamptz`. Un trigger `BEFORE INSERT OR UPDATE` la remplit avec `now()`, c'est-à-dire l'heure de **début** de la transaction.
- Cette heure ne dépend ni de l'horloge de la JVM, ni d'un oubli dans un service, ni d'une écriture SQL directe (seeders, purge, télémétrie).
- Tables concernées : `work_orders` et ses éléments (affectations, gamme, consignation, temps, pièces), `attachments`, `stock_movements`, `parts`, `equipment`, `meters`, `failure_codes`, `equipment_documents`, `equipment_parts`.

### 2. Curseur sûr : `GET /api/sync/changes?cursor=`

- Le curseur est opaque (`v1.<microsecondes>`). Le serveur le calcule **avant** les lectures : `min(début de la plus ancienne transaction ouverte sur la base, clock_timestamp())`.
- Une transaction longue commencée avant le téléchargement et validée après porte un `changed_at` antérieur au curseur rendu. Grâce au minimum, ce curseur reste antérieur à son début : la ligne est relue au téléchargement suivant au lieu d'être perdue. Un doublon est sans effet, car le mobile applique par `id` et `version`.
- Sans curseur, le téléchargement est **complet** (`full = true`) :
  - OT affectés au technicien et ouverts ;
  - équipements de son site, avec leur `qrToken` (scan hors ligne, ADR 0006) ;
  - codes de panne ;
  - ses conflits ouverts.
- Avec un curseur, seul ce qui a changé depuis est renvoyé. Un OT réapparaît aussi quand un de ses éléments change (temps, photo, pièce, étape, conflit), sans que sa propre ligne ait bougé.
- Un curseur de plus de **30 jours** (`app.sync.retention`) renvoie **410 `SYNC_CURSOR_EXPIRED`**. Le mobile repart alors d'un téléchargement complet **sans toucher à sa file** (règle de la phase 7, CLAUDE.md). Un curseur illisible renvoie 400 `SYNC_CURSOR_INVALID`.
- Endpoint réservé à `WORK_ORDER_READ_ASSIGNED` (technicien).

### 3. Suppressions : `sync_tombstones`

- Une suppression logique se voit par `deleted_at`. En revanche, une ligne **physiquement** supprimée, ou une affectation retirée, ne laisse rien à relire. Des triggers alimentent donc `sync_tombstones` (`entity`, `entity_id`, `parent_id`, `user_id`, `changed_at`) :
  - `WORK_ORDER_ASSIGNMENT` : une affectation retirée (suppression logique ou physique) laisse une trace pour le technicien concerné. Si celui-ci n'a plus d'affectation active sur l'OT, l'OT figure dans `removedWorkOrders` et **disparaît du téléphone** au téléchargement suivant. S'il est réaffecté entre-temps, l'OT n'est pas retiré ;
  - `EQUIPMENT_PART` : un lien pièce ↔ équipement est supprimé physiquement (`DELETE /api/parts/{id}/equipment/{equipmentId}`). L'équipement est signalé dans `equipmentDetails`, et le mobile recharge sa liste de pièces compatibles.
- **Purge** : les traces de plus de 30 jours sont supprimées chaque nuit (`SyncTombstonePurge`, cron `app.sync.purge-cron`). C'est la même durée que la rétention du curseur. Un téléphone qui aurait pu manquer une trace purgée a un curseur de plus de 30 jours : il reçoit 410 et se resynchronise complètement.
- Limite connue : un équipement déplacé vers un autre site ne laisse pas de trace pour l'ancien site. Il reste lisible sur le téléphone jusqu'au prochain téléchargement complet.

### 4. Fusion avec la valeur lue (`base`)

- Le mobile envoie, avec chaque modification de champs, la **valeur qu'il avait lue** avant la saisie (`base`). Pour chaque champ, la classe pure `ConflictResolver.mergeField(base, mobile, serveur)` décide :

| Situation | Résultat |
|---|---|
| mobile = base | champ non touché par le technicien : le serveur garde sa valeur |
| mobile = serveur | déjà égal |
| serveur = base ≠ mobile | appliqué (le bureau n'a rien changé) |
| base, mobile et serveur tous différents | **conflit `FIELD`** : le serveur garde sa valeur, le responsable tranche |

- S'applique au rapport (codes symptôme, cause et remède, compte rendu) et aux étapes de gamme (case, mesure, commentaire).
- Une modification qui arrive après la clôture devient `LATE_UPDATE` et n'est jamais appliquée seule.

### 5. Statut : « la plus avancée gagne », sauf retour en arrière

- Une transition rejouée porte `baseVersion`, la version de l'OT lue **au moment de la saisie hors ligne**, et `occurredAt`, l'heure réelle corrigée de l'écart d'horloge. `ConflictResolver.resolveStatus` décide :
  1. le serveur est déjà au statut visé : rien à faire ;
  2. l'OT a été **annulé** au bureau : conflit `CANCELLED_WORK`. Le travail hors ligne n'est pas perdu ; le responsable décide de réactiver l'OT ou non ;
  3. **cas A, retour en arrière** : le bureau a fait reculer l'OT **depuis la base du mobile** (réouverture DONE → IN_PROGRESS) et le mobile vise un statut plus avancé que l'actuel (DONE ou plus loin) : conflit `STATUS_ROLLBACK`. « La plus avancée gagne » ne s'applique que si le serveur a **avancé** depuis la base ; sinon, la décision du responsable serait annulée par un téléphone resté sur l'ancienne situation ;
  4. le serveur est plus avancé que la cible : la transition est **dépassée** (`X-Sync-Outcome: SUPERSEDED`) et sans effet ;
  5. sinon, la transition est appliquée avec ses règles habituelles (`WorkOrderStateMachine`, préconditions, temps d'arrêt).
- Le retour en arrière se détecte par `work_order_status_history.work_order_version` (nouvelle colonne) : existe-t-il depuis `baseVersion` une transition dont le rang de destination est inférieur au rang de départ ?
- Dans tous les cas de conflit, **les saisies du mobile sont conservées** (temps, photos, rapport) et la réponse est 200 avec l'en-tête `X-Sync-Conflict: <id>`. La file du mobile ne se bloque pas.
- `occurredAt` est refusé s'il est dans le futur au-delà de 5 min (422 `INVALID_TIME_RANGE`). Il est ramené à l'heure du serveur dans cette tolérance, et jamais avant la transition précédente.

### 6. Ajouts tardifs

- Temps, photos et pièces sont en ajout seul et idempotents par `id` client.
- Un ajout venant du mobile (`X-Client: mobile`) sur un OT déjà clôturé ou annulé est **enregistré** et signalé par un conflit `LATE_ADDITION`. « Garder le bureau » le retire par suppression logique ; « appliquer le mobile » le garde.
- **Technicien retiré de l'OT (7b)** :
  - ses ajouts venant du mobile (temps, photos, sorties et retours de pièces) sont acceptés comme `LATE_ADDITION` (valeur serveur `REMOVED_FROM_WORK_ORDER`), **seulement si** leur `occurredAt` (heure de la saisie, corrigée de l'écart d'horloge) est antérieur au retrait, c'est-à-dire au `changed_at` de la trace `WORK_ORDER_ASSIGNMENT` ;
  - un ajout daté après le retrait, ou sans heure, reste un 404 : le téléphone l'affiche « retiré de cet OT » ;
  - un temps sans `occurredAt` prend sa fin (`finishedAt`) comme heure ;
  - **Décision validée (2026-12-12)** : une sortie de pièce d'un technicien retiré est **conservée** même si le responsable choisit « Garder le bureau ». La sortie est un fait physique et le stock suit les mouvements (ADR 0013, le mobile n'envoie jamais une quantité). La correction passe par un **retour en magasin** sur l'OT si la pièce n'a pas servi. « Garder le bureau » ne fait que clore le conflit. Un temps ou une photo, eux, sont retirés (suppression logique).

### 7. Table `sync_conflicts` et décision du responsable

- Un conflit contient :
  - l'OT, l'étape éventuelle, le technicien et l'opération d'origine ;
  - la nature du conflit, le champ concerné et les valeurs de base, du mobile et du serveur ;
  - la charge utile de la transition ;
  - l'état `OPEN` / `RESOLVED`, avec la décision.
- Dédoublonnage : un seul conflit par `(operation_id, champ)`. Une opération rejouée (réponse perdue) renvoie le même identifiant.
- Les responsables du site sont notifiés (`SYNC_CONFLICT`) et l'acteur n'est pas notifié.
- `GET /api/sync-conflicts`, `GET /api/sync-conflicts/{id}` et `POST /api/sync-conflicts/{id}/resolve` (`KEEP_SERVER` ou `TAKE_MOBILE`, avec `version`) sont réservés à `WORK_ORDER_VALIDATE`, et filtrés sur le site du responsable (404 en dehors). Aucune nouvelle permission.
- « Appliquer le mobile » repasse par les règles métier. Une précondition non remplie (rapport incomplet…) refuse la décision, et le conflit reste ouvert. Un conflit déjà tranché renvoie 409 `CONFLICT_ALREADY_RESOLVED`.

### 7 bis. Page web des conflits (7b-2), décisions validées le 2026-12-12

- **Lecture** : la réponse ajoute, sans rien retirer :
  - `workOrderStatus`, le statut actuel de l'OT ;
  - `currentValue`, la valeur actuelle du champ, qui a pu changer depuis le conflit ;
  - `task` (`label`, `type`, `unit`), pour un conflit sur une étape de gamme ;
  - `subject`, pour un ajout tardif : temps (début, fin, minutes), photo (type, nom du fichier), mouvement (référence, désignation, quantité, sortie ou retour), `removedAt` et `discarded` ;
  - `linkedAdditions`, pour une annulation encore ouverte (voir plus bas).
- **Commentaire** : il est obligatoire **seulement** pour « Appliquer la saisie du technicien » sur une transition refusée (`STATUS_ROLLBACK`, `CANCELLED_WORK`), car il entre dans l'historique de l'OT, comme une réouverture. Sans commentaire, la réponse est 422 `TRANSITION_PRECONDITION_FAILED` avec `reason = COMMENT_REQUIRED`. Ailleurs, le commentaire reste facultatif.
- **OT clôturé** (`LATE_UPDATE`) : « Appliquer » reste autorisé. La page avertit que le rapport d'un OT clôturé sera modifié, et la décision est auditée.
- **Ajouts liés à une annulation** :
  - si un `CANCELLED_WORK` est tranché « Appliquer la saisie du technicien », l'OT est réactivé. Les `LATE_ADDITION` ouverts du même OT nés de l'annulation (`serverValue = CANCELLED`) sont alors tranchés « Appliquer » **dans la même transaction**, avec le commentaire « Suite à la réactivation de l'OT » et un audit chacun (`linkedTo` = le conflit d'annulation) ;
  - les ajouts d'un technicien retiré (`REMOVED_FROM_WORK_ORDER`) ne sont pas concernés ;
  - le panneau de l'annulation annonce cette conséquence sous le bouton (« et conserve les N ajouts liés ») ;
  - si l'annulation est tranchée « Garder la version du bureau », les ajouts liés restent ouverts, pour une décision au cas par cas.
- Tests : `SyncConflictReadIT`.

### 8. Côté mobile (7b)

- **Base gelée à la saisie** :
  - la transition envoie `baseVersion` = `pending_operations.base_version`, la version lue au moment de la saisie. Elle n'est jamais relue après un téléchargement ou un rejeu. Une version locale avancée par un téléchargement intermédiaire (OT rouvert au bureau entre-temps) ne masque donc pas le retour en arrière ;
  - le rapport et les étapes de gamme portent `payload.base` : les valeurs de la ligne locale lues **avant** l'écriture, dans la même transaction SQLite que l'opération. Après une saisie précédente non encore envoyée, la base est la valeur de cette saisie : la file part dans l'ordre, le serveur l'aura reçue juste avant.
- **Groupe d'envoi ≠ groupe de blocage** :
  - `pending_operations.send_group` (`work-order:<id>` pour toutes les opérations d'un OT, sorties et retours de pièces compris) fixe l'**ordre** : une à une, dans l'ordre de saisie ;
  - `group_id` (`part:<id>` pour une pièce) fixe l'**isolation des refus** : une sortie refusée bloque les suivantes de sa pièce, jamais le rapport ni Terminé ;
  - jusqu'à 4 groupes d'envoi (des OT différents) partent en parallèle (ENF-12). Une erreur réseau ou une session expirée arrête tous les groupes après leur requête en cours.
- **Téléchargement** :
  - `Downloader` lit `/sync/changes` et écrit le curseur **en dernier**, pour qu'un téléchargement interrompu reparte du curseur précédent ;
  - un 410 ou un curseur invalide relance un téléchargement complet, sans toucher à la file ;
  - un OT clôturé, annulé ou retiré est supprimé du téléphone, sauf s'il a encore des opérations dans la file. Retiré, il garde alors le bandeau « retiré de cet OT » (`work_orders.removed_at`) jusqu'à ce que la file soit vide pour lui ;
  - un changement de technicien sur le téléphone efface le curseur.
- **Conflits** :
  - l'en-tête `X-Sync-Conflict` enregistre le conflit dans la table locale `sync_conflicts`, et l'opération quitte la file (2xx) ;
  - le flux complète la nature du conflit et sa décision ;
  - la fiche OT affiche le nombre de conflits ouverts.
- **Base locale v2** : schémas figés dans `mobile/drift_schemas/` et migration testée (`test/drift/`). La CI vérifie que les schémas sont à jour.

## Conséquences

- Aucun endpoint d'écriture nouveau pour le mobile : la même validation, le même audit et les mêmes notifications s'appliquent en ligne et hors ligne.
- Le serveur ne fait jamais confiance à une quantité de stock venue du téléphone : le stock reste recalculé à partir des mouvements (ADR 0013).
- Un trigger par table synchronisée et une table de traces purgée à 30 jours. Le coût en écriture est négligeable (un horodatage, un index).
- **7b (mobile)** : livré, voir §8.
- **7b (web)**, à venir : page des conflits et badge `SYNC_CONFLICT`.
- Tests :
  - mobile : `sync_replay_test` (même OT envoyé dans l'ordre avec la parallélisation active, sortie refusée isolée, ENF-12 sur 10 OT, base gelée, en-tête de conflit, 404 après retrait), `downloader_test` (incrémental, 410, OT retiré gardé puis supprimé, conflits), test de migration v1 → v2, `test/e2e/sync_stack_test.dart` contre la vraie pile (`E2E_API_URL`, hors CI) ;
  - `RemovedTechnicianIT` : ajouts avant le retrait acceptés, ajouts après refusés ;
  - `ConflictResolverTest`, `ChangeCursorTest` (unitaires) ;
  - `SyncChangesIT` : complet puis incrémental, technicien retiré, lien supprimé, transaction longue, 410 et purge ;
  - `ConflictMergeIT` : champ, cas A, annulation, dépassé, `occurredAt`, périmètre du responsable ;
  - `TwoMobilesOfflineIT` : 20 opérations de deux techniciens rejouées deux fois, aucune perte, un seul conflit.
