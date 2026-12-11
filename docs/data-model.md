# Modèle de données — TbibLmakina

> Statut : **validé et implémenté** (phase 1, migrations V2 à V7). Les tables sont créées dans l'ordre des dépendances :
> V2 identité, V3 référentiel technique (fournisseurs, équipements, compteurs, pièces), V4 préventif,
> V5 interventions, V6 achats et mouvements de stock, V7 audit. Toute évolution passe par une nouvelle migration (V8+).
>
> **V8 (phase 2, module Équipements)** : index uniquement, sans nouvelle table. Nom de compteur unique par équipement (`uq_meters_equipment_name`, utilisé par l'import CSV), index `(meter_id, read_at)` pour retrouver le relevé précédent et le suivant, index sur la criticité des équipements.
>
> **V9 et V10 (phase 3, module Interventions)** :
> - V9 : `users.employee_number` (matricule, unique parmi les comptes actifs), `pin_hash` (Argon2id), `pin_updated_at`, `pin_failed_attempts` et `pin_locked_until` (verrouillage distinct de celui du mot de passe), contrainte « pas de PIN sans matricule » ; `refresh_tokens.auth_method` (`PASSWORD` / `PIN`), ADR 0008 ;
> - V10 : tables `lockout_checklist_items` (modèle de consignation, 5 étapes standard insérées) et `work_order_lockout_steps` (copie sur l'OT), colonne `work_orders.loto_completed_by`, table `notifications`, index de la charge par technicien et des arrêts ouverts, ADR 0009.

> **V13 (phase 5, module Stock)** : vocabulaire aligné sur le module, sans nouvelle table (ADR 0013).
> - `parts` : `unit_price` devient `average_unit_cost` (PMP, `numeric(14,4)`) ; `location` est remplacé par `warehouse` / `aisle` / `bin` et `critical` par `criticality` (A/B/C) ; ajout de `category`, `safety_stock`, `photo_attachment_id` et du cache `quantity_reserved` ;
> - `stock_movements` : types `RECEIPT` / `ISSUE` / `RETURN` / `ADJUSTMENT` (au lieu de `IN` / `OUT`), `unit_cost` obligatoire en `numeric(14,4)` ;
> - `purchase_requests` : statuts `DRAFT` / `SENT` / `RECEIVED` / `CANCELLED`, `approved_*` renommés `sent_*`, colonnes de réception et d'annulation, une seule demande ouverte par pièce ;
> - `work_order_parts` : une ligne par pièce et par OT, `unit_cost` supprimé (le coût est celui des mouvements) ;
> - notifications `STOCK_BELOW_MINIMUM` et `WORK_ORDER_RESERVATION_TRANSFERRED`.

> **V14 et V15 (phase 6, application mobile, ADR 0014)** :
> - V14 : notification `STOCK_DISCREPANCY` (sortie saisie hors ligne refusée au retour du réseau, à régulariser par inventaire) ;
> - V15 : table `push_devices` (jeton FCM unique parmi les appareils actifs, plateforme `ANDROID` / `IOS`, `last_seen_at`), pour les notifications push (EF-45).

Conventions communes (non répétées dans les diagrammes) : sauf exceptions signalées, chaque table porte aussi
`created_at timestamptz`, `updated_at timestamptz`, `version bigint` et `deleted_at timestamptz`.

- Toutes les clés primaires sont des `uuid` v7 (ADR 0002).
- Les montants sont en `numeric(12,2)`, en MAD.
- Les énumérations sont des `varchar` + `CHECK`, ce qui est plus simple à faire évoluer avec Flyway qu'un type `ENUM` PostgreSQL.
- Les contraintes uniques métier sont partielles (`WHERE deleted_at IS NULL`).

Exceptions :
- les tables de liaison `user_roles`, `part_suppliers` et `equipment_parts`, qui n'ont pas d'existence propre ;
- `audit_log`, qui est en ajout seul et immuable : ni `updated_at`, ni `version`, ni `deleted_at`.

## 1. Organisation, utilisateurs, équipements

```mermaid
erDiagram
    organization {
        uuid id PK
        varchar name
        varchar ice "identifiant commun de l'entreprise"
        varchar currency "MAD"
        varchar timezone "Africa/Casablanca"
    }
    sites {
        uuid id PK
        varchar code UK
        varchar name
        varchar city
        varchar address
    }
    areas {
        uuid id PK
        uuid site_id FK
        uuid parent_id FK "atelier parent d'une ligne"
        varchar code
        varchar name
        varchar type "WORKSHOP | LINE"
        numeric production_value_per_hour "MAD/h, défaut de la ligne"
    }
    users {
        uuid id PK
        varchar email UK
        varchar password_hash "Argon2id"
        varchar first_name
        varchar last_name
        varchar phone
        varchar preferred_language "fr | ar"
        uuid site_id FK "null = tous les sites"
        numeric hourly_rate "coût main-d'oeuvre EF-51"
        boolean active
        int failed_login_attempts
        timestamptz locked_until
        timestamptz last_login_at
    }
    roles {
        uuid id PK
        varchar code UK "ADMIN | MAINTENANCE_MANAGER | TECHNICIAN | OPERATOR | STOREKEEPER | MANAGEMENT"
        varchar label_fr
        varchar label_ar
    }
    user_roles {
        uuid user_id PK
        uuid role_id PK
    }
    refresh_tokens {
        uuid id PK
        uuid user_id FK
        varchar token_hash UK "SHA-256, jamais le jeton en clair"
        uuid family_id "détection de réutilisation"
        varchar client_type "WEB (7 j, cookie) | MOBILE (30 j, corps)"
        varchar revoked_reason "ROTATED | LOGOUT | REUSE_DETECTED | ADMIN_REVOKED | USER_DISABLED"
        timestamptz expires_at
        timestamptz revoked_at
        uuid replaced_by_id FK
        varchar device_label
    }
    suppliers {
        uuid id PK
        varchar name
        varchar ice
        varchar contact_name
        varchar phone
        varchar email
        int lead_time_days "EI-14"
    }
    equipment {
        uuid id PK
        uuid area_id FK
        uuid parent_id FK "sous-ensemble, profondeur illimitée"
        varchar code UK
        varchar name
        varchar family "PRESS | COMPRESSOR | CONVEYOR | CNC_LATHE ..."
        varchar brand
        varchar model
        varchar serial_number
        date commissioning_date
        char criticality "A | B | C"
        varchar status "RUNNING | DOWN | UNDER_MAINTENANCE | OUT_OF_SERVICE"
        numeric production_value_per_hour "MAD/h, prioritaire sur la ligne (EI-11)"
        uuid supplier_id FK
        date warranty_end_date
        varchar qr_token UK "contenu du QR code (EF-04)"
    }
    attachments {
        uuid id PK
        varchar storage_key "clé objet MinIO"
        varchar file_name
        varchar content_type
        bigint size_bytes
        varchar checksum_sha256
        varchar kind "PHOTO_BEFORE | PHOTO_AFTER | SIGNATURE | LOTO_PROOF | VIDEO | DOCUMENT"
        uuid uploaded_by FK
        uuid work_request_id FK "nullable"
        uuid work_order_id FK "nullable"
    }
    equipment_documents {
        uuid id PK
        uuid equipment_id FK
        uuid attachment_id FK
        varchar doc_type "MANUAL | SCHEMATIC | PHOTO | SAFETY"
        varchar title
    }
    meters {
        uuid id PK
        uuid equipment_id FK
        varchar name
        varchar kind "COUNTER (cumulatif) | GAUGE (température...)"
        varchar unit "h | cycles | km | °C"
        numeric current_value
        timestamptz last_reading_at
    }
    meter_readings {
        uuid id PK
        uuid meter_id FK
        numeric value
        timestamptz read_at
        varchar source "MANUAL | CSV | IOT"
        uuid recorded_by FK "nullable si IOT"
    }

    sites ||--o{ areas : contient
    areas |o--o{ areas : "atelier > ligne"
    areas ||--o{ equipment : regroupe
    equipment |o--o{ equipment : "sous-ensemble"
    suppliers |o--o{ equipment : fournit
    sites |o--o{ users : rattache
    users ||--o{ user_roles : a
    roles ||--o{ user_roles : attribue
    users ||--o{ refresh_tokens : possede
    equipment ||--o{ equipment_documents : documente
    attachments ||--|| equipment_documents : fichier
    equipment ||--o{ meters : mesure
    meters ||--o{ meter_readings : releve
```

## 2. Interventions (DI / OT)

```mermaid
erDiagram
    failure_codes {
        uuid id PK
        varchar type "SYMPTOM | CAUSE | REMEDY"
        varchar code UK
        varchar label_fr
        varchar label_ar
        varchar equipment_family "nullable = toutes familles"
    }
    work_requests {
        uuid id PK
        varchar number UK "DI-2026-000123, attribué par le serveur"
        uuid equipment_id FK
        uuid requested_by FK
        text description
        varchar urgency "LOW | MEDIUM | HIGH | CRITICAL"
        boolean equipment_stopped
        timestamptz observed_at "début de panne constaté"
        uuid symptom_code_id FK
        varchar source "QR | WEB | VOICE | WHATSAPP"
        varchar status "NEW | ACCEPTED | REJECTED | CONVERTED"
        uuid reviewed_by FK
        timestamptz reviewed_at
        text rejection_reason
    }
    work_orders {
        uuid id PK
        varchar number UK "OT-2026-000123"
        uuid equipment_id FK
        uuid work_request_id FK "nullable"
        uuid preventive_plan_id FK "nullable"
        varchar type "CORRECTIVE | PREVENTIVE | IMPROVEMENT | INSPECTION"
        varchar priority "LOW | MEDIUM | HIGH | CRITICAL"
        varchar status "NEW | PLANNED | IN_PROGRESS | WAITING_PARTS | DONE | CLOSED | CANCELLED"
        varchar title
        text description
        timestamptz planned_start
        timestamptz due_at
        int estimated_minutes
        text_array required_skills
        timestamptz downtime_start "arrêt machine : MTBF / disponibilité"
        timestamptz downtime_end
        timestamptz actual_start
        timestamptz actual_end
        uuid symptom_code_id FK
        uuid cause_code_id FK
        uuid remedy_code_id FK
        text action_report
        numeric external_cost "sous-traitance EF-51"
        boolean loto_required "EI-07"
        timestamptz loto_completed_at
        uuid created_by FK
        uuid closed_by FK
        timestamptz closed_at
    }
    work_order_assignments {
        uuid id PK
        uuid work_order_id FK
        uuid technician_id FK
        boolean lead
    }
    work_order_status_history {
        uuid id PK
        uuid work_order_id FK
        varchar from_status
        varchar to_status
        uuid changed_by FK
        timestamptz changed_at
        text comment
    }
    work_order_labor {
        uuid id PK
        uuid work_order_id FK
        uuid technician_id FK
        timestamptz started_at "MTTR"
        timestamptz finished_at "CHECK > started_at"
        numeric hourly_rate "figé au moment de la saisie"
        text notes
    }
    work_order_tasks {
        uuid id PK
        uuid work_order_id FK
        uuid plan_task_id FK "nullable"
        int position
        varchar label
        boolean requires_measurement
        numeric min_value
        numeric max_value
        numeric measured_value
        boolean done
        uuid done_by FK
        timestamptz done_at
    }
    work_order_parts {
        uuid id PK
        uuid work_order_id FK
        uuid part_id FK
        numeric quantity_reserved "EF-33"
        numeric quantity_consumed "cache des sorties nettes"
    }

    work_requests |o--o| work_orders : "transformée en"
    work_orders ||--o{ work_order_assignments : affecte
    work_orders ||--o{ work_order_status_history : trace
    work_orders ||--o{ work_order_labor : temps
    work_orders ||--o{ work_order_tasks : checklist
    work_orders ||--o{ work_order_parts : pieces
    failure_codes |o--o{ work_requests : symptome
    failure_codes |o--o{ work_orders : "symptome / cause / remede"
```

`work_orders` et `work_requests` référencent aussi `equipment` et `users`. `work_orders` référence également `preventive_plans`. Les pièces jointes sont reliées aux DI/OT par `attachments.work_request_id` et `attachments.work_order_id`.

## 3. Préventif, stock, achats, audit

```mermaid
erDiagram
    preventive_plans {
        uuid id PK
        uuid equipment_id FK
        varchar name
        varchar trigger_type "CALENDAR | METER | MIXED"
        int interval_value
        varchar interval_unit "DAY | WEEK | MONTH"
        uuid meter_id FK "nullable"
        numeric meter_interval
        int lead_time_days "anticipation EF-22"
        varchar default_priority
        int estimated_minutes
        date next_due_date
        numeric next_due_meter_value
        timestamptz last_generated_at
        boolean active
    }
    plan_tasks {
        uuid id PK
        uuid plan_id FK
        int position
        varchar label
        boolean requires_measurement
        varchar unit
        numeric min_value
        numeric max_value
    }
    parts {
        uuid id PK
        varchar reference UK
        varchar name
        text description
        varchar category "BEARING, BELT, FILTER..."
        varchar warehouse "magasin"
        varchar aisle "allée"
        varchar bin "casier"
        varchar unit
        numeric average_unit_cost "PMP, 4 décimales"
        numeric min_stock "seuil d'alerte EF-32"
        numeric safety_stock "EI-14"
        numeric reorder_quantity
        numeric quantity_on_hand "cache : somme des mouvements"
        numeric quantity_reserved "cache : réservations des OT ouverts"
        char abc_class "A | B | C (EF-34)"
        char criticality "A | B | C"
        uuid preferred_supplier_id FK
        uuid photo_attachment_id FK
    }
    part_suppliers {
        uuid part_id PK
        uuid supplier_id PK
        varchar supplier_reference
        numeric unit_price
        int lead_time_days
    }
    equipment_parts {
        uuid equipment_id PK
        uuid part_id PK
    }
    stock_movements {
        uuid id PK
        uuid part_id FK
        varchar type "RECEIPT | ISSUE | RETURN | ADJUSTMENT"
        numeric quantity "> 0, le sens vient du type ; seul ADJUSTMENT est signé"
        numeric unit_cost "prix d'achat, PMP du moment ou coût des sorties"
        uuid work_order_id FK "ISSUE et RETURN"
        uuid purchase_request_id FK "nullable"
        uuid performed_by FK
        timestamptz occurred_at
        text reason
    }
    purchase_requests {
        uuid id PK
        varchar number UK "DA-2026-000045"
        uuid part_id FK
        uuid supplier_id FK
        numeric quantity
        varchar status "DRAFT | SENT | RECEIVED | CANCELLED"
        boolean auto_generated "seuil franchi"
        numeric unit_price
        uuid requested_by FK
        uuid sent_by FK
        timestamptz sent_at
        uuid received_by FK
        timestamptz received_at
        numeric received_quantity
        timestamptz cancelled_at
    }
    audit_log {
        uuid id PK
        varchar entity_type
        uuid entity_id
        varchar action "CREATE | UPDATE | DELETE | STATUS_CHANGE | LOGIN | LOGIN_FAILED"
        uuid actor_id FK
        timestamptz occurred_at
        jsonb changes "avant / après"
        varchar ip_address
        varchar prev_hash "chaînage EI-09"
        varchar hash
    }

    preventive_plans ||--o{ plan_tasks : etapes
    parts ||--o{ part_suppliers : "achetee chez"
    parts ||--o{ equipment_parts : "compatible avec"
    parts ||--o{ stock_movements : mouvemente
    parts ||--o{ purchase_requests : reapprovisionne
    purchase_requests |o--o{ stock_movements : "reception"
```

`preventive_plans` référence `equipment` et `meters`. `plan_tasks` est copiée dans `work_order_tasks` lors de la génération d'un OT. `part_suppliers` et `purchase_requests` référencent `suppliers`. `stock_movements` référence `work_orders`.

## Contraintes notables

- `work_orders` : `downtime_end >= downtime_start`, `actual_end >= actual_start` (indispensables à MTBF/MTTR), OT préventif ⇒ `preventive_plan_id`, une DI donne au plus un OT.
- `work_order_labor` : `finished_at > started_at` (`finished_at` NULL = chronomètre en cours).
- `stock_movements` : une sortie (`ISSUE`) et un retour (`RETURN`) sont toujours liés à un OT, un ajustement porte son motif, chaque mouvement est valorisé (`unit_cost` obligatoire).
- `parts` : `quantity_on_hand >= 0` (filet de sécurité sous la règle du service), une seule demande d'achat ouverte par pièce (`uq_purchase_requests_open_part`), une ligne de réservation par pièce et par OT (`uq_work_order_parts`).
- `preventive_plans` : champs obligatoires selon le déclencheur (calendrier / compteur / mixte).
- `audit_log` : trigger qui refuse tout UPDATE ou DELETE.
- Numéros lisibles `DI-`, `OT-`, `DA-` : séquences PostgreSQL dédiées (affichage uniquement).

## Phase 3 : consignation et notifications (V10)

```mermaid
erDiagram
    lockout_checklist_items {
        uuid id PK
        int position
        varchar label_fr
        varchar label_ar
        varchar equipment_family "NULL = toutes"
        boolean active
    }
    work_order_lockout_steps {
        uuid id PK
        uuid work_order_id FK
        uuid item_id FK
        int position
        varchar label_fr "figé à la copie"
        varchar label_ar
        uuid checked_by FK
        timestamptz checked_at
    }
    notifications {
        uuid id PK
        uuid recipient_id FK
        varchar type "WORK_REQUEST_CREATED, WORK_REQUEST_REJECTED, WORK_ORDER_ASSIGNED"
        varchar entity_type
        uuid entity_id
        jsonb payload
        timestamptz read_at
    }
    lockout_checklist_items |o--o{ work_order_lockout_steps : "copiée dans"
    work_orders ||--o{ work_order_lockout_steps : consignation
    users ||--o{ notifications : recoit
```

Règles de temps d'arrêt, d'état de l'équipement et de consignation : ADR 0009.

## Phase 4 : préventif, télémétrie et alertes (V11, V12)

```mermaid
erDiagram
    preventive_plans {
        uuid id PK
        varchar trigger_type "CALENDAR, METER, MIXED"
        date start_date "référence sans réalisation"
        numeric meter_start_value
        text_array required_skills
        uuid default_technician_id FK
        date next_due_date "cache (tri, filtre retard)"
    }
    plan_tasks {
        uuid id PK
        varchar task_type "CHECK, MEASURE, PHOTO"
        varchar unit
        numeric min_value
        numeric max_value
    }
    work_order_tasks {
        uuid id PK
        varchar task_type
        numeric measured_value
        boolean out_of_range
        uuid photo_attachment_id FK
        uuid work_request_id FK "DI depuis l'étape"
    }
    meters {
        uuid id PK
        varchar telemetry_key "runHours, cycles, temperature"
        numeric alert_low "jauges"
        numeric alert_high
    }
    meter_readings {
        uuid id PK
        numeric value "moyenne de la minute (IoT, jauge)"
        numeric max_value "maximum de la minute"
    }
    telemetry_inbox {
        uuid message_id PK
        timestamptz received_at "purgé après 1 h"
    }
    alerts {
        uuid id PK
        varchar type "THRESHOLD_HIGH, THRESHOLD_LOW"
        varchar status "NEW, ACKNOWLEDGED, RESOLVED"
        numeric threshold
        numeric peak_value
        uuid raised_reading_id FK
        uuid resolved_reading_id FK
        uuid work_request_id FK
    }
    preventive_plans ||--o{ plan_tasks : gamme
    preventive_plans ||--o{ work_orders : genere
    work_orders ||--o{ work_order_tasks : "gamme copiée"
    meters ||--o{ alerts : declenche
    meter_readings |o--o{ alerts : "relevés figés"
    alerts |o--o| work_requests : "DI source IOT"
```

- `work_orders.created_by` et `work_order_status_history.changed_by` sont NULL pour l'acteur système (OT préventif généré), `ck_work_orders_system_creator` le réserve aux OT préventifs (ADR 0010).
- `uq_work_orders_open_preventive` : au plus un OT préventif ouvert par plan ; `meter_value_at_completion` et `completion_reading_id` figent le compteur au passage DONE.
- `uq_alerts_open` : au plus une alerte ouverte par compteur et par sens (ADR 0011).
- Relevés IoT purgés physiquement après 90 jours, sauf ceux référencés par `work_orders.completion_reading_id` ou une alerte (ADR 0012).

## Phase 7 : synchronisation hors ligne (V16, ADR 0015)

- `changed_at timestamptz` (trigger `sync_touch`, `now()` = début de transaction) + index sur : `work_orders`, `work_order_assignments`, `work_order_tasks`, `work_order_lockout_steps`, `work_order_labor`, `work_order_parts`, `attachments`, `stock_movements`, `parts`, `equipment`, `meters`, `failure_codes`, `equipment_documents`, `equipment_parts`.
- `sync_tombstones` (`id` bigint identity, `entity` ∈ `WORK_ORDER_ASSIGNMENT`, `EQUIPMENT_PART`, `entity_id`, `parent_id`, `user_id`, `changed_at`) : traces des retraits, alimentées par trigger (affectation retirée, lien pièce ↔ équipement supprimé physiquement), purgées après 30 jours.
- `sync_conflicts` : `work_order_id`, `task_id`, `technician_id`, `operation_id`, `kind` (`FIELD`, `LATE_UPDATE`, `STATUS_ROLLBACK`, `CANCELLED_WORK`, `LATE_ADDITION`), `field`, `base_value`, `mobile_value`, `server_value`, `payload` jsonb, `status` (`OPEN`/`RESOLVED`), `resolution` (`KEEP_SERVER`/`TAKE_MOBILE`), `resolved_by`, `resolved_at`, `resolution_comment` + champs communs. `uq_sync_conflicts_operation` : un conflit par opération et par champ.
- `work_order_status_history.work_order_version` : version de l'OT sur laquelle la transition a été faite (détection d'un retour en arrière depuis la base du mobile).
- `notifications.type` accepte `SYNC_CONFLICT`.

## Hors phase 1 (migrations ajoutées avec leur module)

Ces tables seront ajoutées par une migration dans la phase de leur module :
- `knowledge_chunks` (pgvector, copilote EI-02) ;
- `contractor_access_links` (prestataire externe) ;
- `device_tokens` (FCM) (`notifications` est créée par V10, `alerts` par V12, `sync_conflicts` par V16) ;
- `inspection_rounds` (EI-08) ;
- `equipment.plan_x` / `plan_y` (plan d'atelier EI-10).
