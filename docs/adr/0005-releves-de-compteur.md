# ADR 0005 — Relevés de compteur : technicien, responsable et administrateur

- **Statut** : Acceptée
- **Date** : 2026-12-01
- **Exigences** : EF-06, EF-21, EI-15, ENF-21

## Contexte

La matrice des droits du cahier des charges (§3.1) ne donne au technicien que la **lecture** sur les équipements (« L »). Or les relevés de compteur (heures de marche, cycles, km) sont saisis au pied de la machine, le plus souvent par le technicien, depuis l'application mobile et souvent hors ligne. Les plans préventifs par compteur (EF-21) dépendent de ces relevés : sans saisie terrain, ils ne se déclenchent pas.

Donner `EQUIPMENT_WRITE` au technicien serait excessif : il pourrait alors modifier la fiche équipement, la supprimer ou imprimer des étiquettes.

## Décision

Une permission dédiée, `METER_READING_CREATE`, autorise la **saisie et l'import CSV de relevés**. Elle est accordée :

- au **technicien** (terrain, mobile hors ligne) ;
- au **responsable maintenance** et à l'**administrateur** (bureau, corrections, import CSV).

L'opérateur, le magasinier et la direction ne saisissent pas de relevés. La création, la modification et la suppression des compteurs eux-mêmes restent réservées à `EQUIPMENT_WRITE`.

En phase 4, le **simulateur IoT MQTT** (EI-15) créera aussi des relevés, comme acteur « système ». Il ne passe pas par l'API REST ni par un compte utilisateur. Un consommateur MQTT côté API appellera `MeterService.record(..., source = IOT, recordedBy = null)`, qui applique exactement la même règle métier (un compteur ne recule pas) sous verrou du compteur. La colonne `meter_readings.recorded_by` est nullable pour cette raison.

## Conséquences

- `Permission.METER_READING_CREATE`, accordée par `RolePermissions` à TECHNICIAN, MAINTENANCE_MANAGER et ADMIN. `RolePermissionsTest` recopie la matrice avec cette ligne supplémentaire, et `meterReadingsAreEnteredByTechnicianManagerAndAdminOnly` fige ce choix.
- `POST /api/meters/{id}/readings` et `POST /api/meters/readings/import` portent `@PreAuthorize("hasAuthority('METER_READING_CREATE')")` ; `EquipmentRbacIT` le vérifie pour les 6 rôles.
- La saisie est idempotente si le client fournit l'`id` du relevé (UUID v7), ce que la file d'opérations du mobile fera.
- Le menu web montre « Saisir un relevé » et « Importer un CSV » selon cette permission, indépendamment de `EQUIPMENT_WRITE`.
