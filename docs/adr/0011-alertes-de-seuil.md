# ADR 0011 — Alertes de seuil : un signalement émis par la machine

- **Statut** : Acceptée
- **Date** : 2026-12-06
- **Exigences** : EI-15, EF-10, EF-11, ENF-21, §5.5 (scénario de démonstration, étape 1)

## Contexte

Le simulateur IoT (EI-15) publie la température des machines. Quand elle dépasse un seuil, une alerte doit être créée, notifiée au responsable maintenance, prise en compte, et pouvoir donner une DI. La matrice des droits (§3.1) ne prévoit pas de ligne « alertes ».

## Décision

### Une alerte se traite comme une DI émise par la machine

Les permissions existantes des DI couvrent tous les besoins ; **`Permission` ne change pas** et `RolePermissionsTest` reste identique :

| Action | Permission | Rôles |
|---|---|---|
| Lire les alertes | `WORK_REQUEST_READ_ALL` | responsable, technicien, direction, admin |
| Prendre en compte | `WORK_REQUEST_VALIDATE` | responsable |
| Créer une DI depuis l'alerte | `WORK_REQUEST_CREATE` ou `WORK_REQUEST_VALIDATE` | technicien, responsable |

L'opérateur et le magasinier ne voient pas les alertes, exactement comme ils ne voient pas toutes les DI.

La DI créée depuis une alerte porte `source = IOT`, `observed_at` = début de l'alerte, `requested_by` = l'utilisateur qui clique, et l'alerte garde son lien (`alerts.work_request_id`). La chaîne du temps d'arrêt (ADR 0009 : début = DI « machine à l'arrêt ») reste donc intacte. La source `IOT` est refusée sur `POST /api/work-requests` : seule une alerte la produit.

Le même chemin sert à une étape de gamme hors seuil sur un OT préventif : « Créer une DI » depuis l'étape (source WEB ou MOBILE, lien `work_order_tasks.work_request_id`).

### Seuils et cycle de vie

- Le seuil se règle **sur le compteur de type GAUGE** de l'équipement (`meters.alert_high`, `meters.alert_low`), donc par équipement, via `PUT /api/meters/{id}/telemetry` (`EQUIPMENT_WRITE`). Ce point d'entrée séparé laisse inchangé le contrat de `PUT /api/meters/{id}`.
- Statuts : `NEW` → `ACKNOWLEDGED` → `RESOLVED`.
- **Au plus une alerte ouverte** (NEW ou ACKNOWLEDGED) par compteur et par sens (index unique partiel) : tant que la température reste haute, l'alerte existante est mise à jour (`peak_value`, `last_value_at`) au lieu d'en créer une toutes les 5 s.
- Une alerte **prise en compte** passe RESOLVED automatiquement quand la valeur revient dans les seuils avec une hystérésis (`TELEMETRY_ALERT_HYSTERESIS`, 2 unités par défaut). Une alerte **NEW** reste affichée tant que personne ne l'a vue, même si la valeur est redevenue normale ; la prendre en compte la résout alors immédiatement.
- Chaque déclenchement et chaque résolution persistent immédiatement un relevé, référencé par l'alerte (`raised_reading_id`, `resolved_reading_id`), ce qui l'exclut de la purge (ADR 0012).
- Notification `ALERT_RAISED` aux responsables du site de l'équipement, dans la transaction qui crée l'alerte.

## Conséquences

- Migration V12 : table `alerts`, colonnes `alert_high` / `alert_low` / `telemetry_key` sur `meters`, source `IOT` sur `work_requests`, types de notification.
- `AlertIT` vérifie les droits des 6 rôles, la déduplication, la prise en compte, la résolution et la création de DI.
- Le plan d'atelier (EI-10, phase ultérieure) pourra colorer en orange un équipement qui a une alerte ouverte, à partir de `GET /api/alerts?status=NEW,ACKNOWLEDGED`.
- Si la matrice §3.1 reçoit un jour une ligne « alertes », une nouvelle ADR remplacera celle-ci.
