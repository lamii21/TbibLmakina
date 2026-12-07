# ADR 0012 — Télémétrie MQTT : contrat, agrégation à la minute et rétention

- **Statut** : Acceptée
- **Date** : 2026-12-06
- **Exigences** : EI-15, EF-06, EF-21, ENF-21, §8 (le broker MQTT est isolé de l'API)

## Contexte

Le simulateur IoT (EI-15) fait vivre 10 machines virtuelles : heures de marche, cycles et température, publiés toutes les 5 s. L'API doit s'en servir pour le préventif par compteur (EF-21) et pour les alertes de seuil (ADR 0011), en respectant la règle « un compteur ne recule jamais » (EF-06, ADR 0005).

Enregistrer chaque message dans `meter_readings` donnerait 10 × 3 × 17 280 ≈ **518 000 relevés par jour**, ce qui est trop pour une GMAO, même avec une courbe agrégée.

## Décision

### Contrat

- Topic : `tbiblmakina/equipment/{code ou qrToken}/telemetry`, QoS 1.
- Contenu JSON :

  ```json
  { "messageId": "0193…", "ts": "2026-12-06T10:15:05Z", "running": true,
    "runHoursDelta": 0.00139, "cyclesDelta": 4, "temperature": 47.2 }
  ```

- **Compteurs en incréments**, pas en valeurs absolues : le simulateur ne connaît pas les valeurs en base (créées par le seeder, remises à zéro par `demo-reset`). L'API calcule `valeur courante + delta` sous le verrou pessimiste du compteur. Un delta négatif est rejeté et journalisé : la règle « ne recule jamais » est conservée.
- Le lien mesure ↔ compteur passe par `meters.telemetry_key` (`runHours`, `cycles`, `temperature`), unique par équipement. Une clé sans compteur correspondant est ignorée.
- Messages datés dans le futur (au-delà de 5 min de tolérance) : rejetés.

### Traitement d'un message

Dans **une transaction par message** :

1. **Idempotence** : `INSERT INTO telemetry_inbox (message_id, received_at) ON CONFLICT DO NOTHING`. Si la ligne existait, le message est une redélivrance QoS 1 : il est ignoré en entier (aucun incrément appliqué deux fois). La table est purgée des entrées de plus d'une heure (une redélivrance arrive en quelques secondes).
2. **Valeur courante** : pour chaque mesure, `meters.current_value` et `last_reading_at` sont mis à jour **à chaque message**. La valeur courante reste exacte à 5 s près et sert au préventif.
3. **Alerte** : la température est comparée aux seuils du compteur (ADR 0011).
4. **Agrégation** : la mesure est ajoutée au tampon de la minute en cours du compteur (`MinuteAggregator`, en mémoire).

Le message n'est acquitté (PUBACK) qu'après validation de la transaction ; la session MQTT est persistante (`cleanStart = false`, expiration 1 h), si bien que le broker garde les messages pendant un redémarrage de l'API.

### Un relevé persisté par minute et par compteur

- Quand une minute est terminée (premier message de la minute suivante, ou balayage toutes les 30 s pour une machine qui s'est tue), le tampon donne **un relevé** via `MeterService.record(..., source = IOT, recordedBy = null)` :
  - COUNTER : dernière valeur de la minute ;
  - GAUGE (température) : moyenne de la minute dans `value`, maximum dans la nouvelle colonne `meter_readings.max_value`.
- Le déclenchement et la résolution d'une alerte persistent en plus **immédiatement** un relevé de la valeur instantanée.
- Volume obtenu : **10 machines × 3 mesures × 1 440 minutes ≈ 43 000 relevés par jour** au plus (moins en pratique : toutes les machines n'ont pas de compteur de cycles), soit 12 fois moins qu'un relevé par message.
- Le tampon est en mémoire : un redémarrage perd au plus la minute en cours de la courbe, jamais la valeur courante (déjà en base). Comme `PinLoginThrottle`, il suppose **une seule instance** de l'API ; plusieurs instances devraient partager l'abonnement (abonnement partagé MQTT 5 `$share/…`).
- La règle COUNTER de `MeterService.record` compare désormais aussi un relevé à la valeur courante du compteur quand il est le plus récent : une saisie manuelle ne peut pas descendre sous une valeur reçue par l'IoT mais pas encore persistée.

### Rétention : exception assumée à la suppression logique (ADR 0003)

Une tâche quotidienne **supprime physiquement** les relevés `source = IOT` de plus de **90 jours** (`TELEMETRY_RETENTION`), par lots de 5 000. Sont conservés :

- tous les relevés `MANUAL` et `CSV` ;
- les relevés liés à un OT (`work_orders.completion_reading_id`) ;
- les relevés de déclenchement et de résolution d'alerte (`alerts.raised_reading_id`, `resolved_reading_id`).

C'est une **exception explicite** à l'ADR 0003 : un relevé IoT est une mesure technique en volume, et non une donnée métier saisie par quelqu'un ; aucune autre table ne le référence en dehors des liens ci-dessus. Une suppression logique ne réduirait pas le volume. `telemetry_inbox` est une table technique, purgée de la même façon.

### Sécurité du broker

- Mosquitto refuse les connexions anonymes. Deux comptes, créés au démarrage du conteneur à partir de `.env` : `api` (abonnement à `tbiblmakina/equipment/+/telemetry`) et `simulator` (publication de la télémétrie, lecture et écriture de `tbiblmakina/simulator/control`). Une ACL limite chaque compte à ses topics.
- Les ports 1883 et 9001 sont publiés sur **127.0.0.1** : le simulateur passe par le réseau Docker et le téléphone n'utilise pas MQTT.
- L'API démarre sans broker et se reconnecte automatiquement : la GMAO ne dépend pas de MQTT (§8).

## Conséquences

- Migration V12 : `meters.telemetry_key`, `meter_readings.max_value`, table `telemetry_inbox`, liens de relevés sur `alerts` ; V11 : `work_orders.completion_reading_id`.
- Dépendance Maven `org.eclipse.paho.mqttv5.client`.
- Tests : `MinuteAggregatorTest` (agrégation à la minute : dernière valeur, moyenne et maximum, changement de minute, balayage), `TelemetryIngestIT` (incrément, redélivrance, delta négatif, alerte), `MqttTelemetryIT` (réception réelle via un conteneur Mosquitto), `TelemetryRetentionIT` (purge à 90 jours, conservation des relevés manuels et liés).
- La courbe de la fiche équipement lit `GET /api/meters/{id}/readings/series` (agrégation `date_bin` côté SQL).
