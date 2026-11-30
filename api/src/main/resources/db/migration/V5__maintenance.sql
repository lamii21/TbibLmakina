-- V5 : interventions — codification des pannes, DI, OT et leurs détails, pièces jointes.

-- Numéros lisibles (DI-2026-000123...) attribués par le serveur.
-- Les identifiants techniques restent des UUID v7.
CREATE SEQUENCE work_request_number_seq;
CREATE SEQUENCE work_order_number_seq;
CREATE SEQUENCE purchase_request_number_seq;

-- EF-18 : listes paramétrables symptôme / cause / remède.
CREATE TABLE failure_codes (
    id                uuid PRIMARY KEY,
    type              varchar(10)  NOT NULL,
    code              varchar(32)  NOT NULL,
    label_fr          varchar(200) NOT NULL,
    label_ar          varchar(200),
    equipment_family  varchar(32),
    created_at        timestamptz  NOT NULL DEFAULT now(),
    updated_at        timestamptz  NOT NULL DEFAULT now(),
    version           bigint       NOT NULL DEFAULT 0,
    deleted_at        timestamptz,
    CONSTRAINT ck_failure_codes_type CHECK (type IN ('SYMPTOM', 'CAUSE', 'REMEDY'))
);
CREATE UNIQUE INDEX uq_failure_codes_code ON failure_codes (type, lower(code)) WHERE deleted_at IS NULL;

-- DI : demande d'intervention (EF-10, EF-11).
CREATE TABLE work_requests (
    id                 uuid PRIMARY KEY,
    number             varchar(20)  NOT NULL,
    equipment_id       uuid         NOT NULL REFERENCES equipment (id),
    requested_by       uuid         NOT NULL REFERENCES users (id),
    description        text         NOT NULL,
    urgency            varchar(10)  NOT NULL DEFAULT 'MEDIUM',
    equipment_stopped  boolean      NOT NULL DEFAULT false,
    observed_at        timestamptz  NOT NULL,
    symptom_code_id    uuid         REFERENCES failure_codes (id),
    source             varchar(10)  NOT NULL DEFAULT 'WEB',
    status             varchar(10)  NOT NULL DEFAULT 'NEW',
    reviewed_by        uuid         REFERENCES users (id),
    reviewed_at        timestamptz,
    rejection_reason   text,
    created_at         timestamptz  NOT NULL DEFAULT now(),
    updated_at         timestamptz  NOT NULL DEFAULT now(),
    version            bigint       NOT NULL DEFAULT 0,
    deleted_at         timestamptz,
    CONSTRAINT ck_work_requests_urgency CHECK (urgency IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    CONSTRAINT ck_work_requests_source CHECK (source IN ('QR', 'WEB', 'MOBILE', 'VOICE', 'WHATSAPP')),
    CONSTRAINT ck_work_requests_status CHECK (status IN ('NEW', 'ACCEPTED', 'REJECTED', 'CONVERTED')),
    CONSTRAINT ck_work_requests_rejection CHECK (status <> 'REJECTED' OR rejection_reason IS NOT NULL)
);
CREATE UNIQUE INDEX uq_work_requests_number ON work_requests (number);
CREATE INDEX ix_work_requests_equipment ON work_requests (equipment_id);
CREATE INDEX ix_work_requests_requested_by ON work_requests (requested_by);
CREATE INDEX ix_work_requests_status ON work_requests (status) WHERE deleted_at IS NULL;

-- OT : ordre de travail (EF-12 à EF-16).
-- downtime_start/end : arrêt de la machine (MTBF, disponibilité).
-- actual_start/end : intervention ; le détail par technicien est dans work_order_labor (MTTR).
CREATE TABLE work_orders (
    id                  uuid PRIMARY KEY,
    number              varchar(20)    NOT NULL,
    equipment_id        uuid           NOT NULL REFERENCES equipment (id),
    work_request_id     uuid           REFERENCES work_requests (id),
    preventive_plan_id  uuid           REFERENCES preventive_plans (id),
    type                varchar(12)    NOT NULL,
    priority            varchar(10)    NOT NULL DEFAULT 'MEDIUM',
    status              varchar(15)    NOT NULL DEFAULT 'NEW',
    title               varchar(200)   NOT NULL,
    description         text,
    planned_start       timestamptz,
    due_at              timestamptz,
    estimated_minutes   integer,
    required_skills     text[]         NOT NULL DEFAULT '{}',
    downtime_start      timestamptz,
    downtime_end        timestamptz,
    actual_start        timestamptz,
    actual_end          timestamptz,
    symptom_code_id     uuid           REFERENCES failure_codes (id),
    cause_code_id       uuid           REFERENCES failure_codes (id),
    remedy_code_id      uuid           REFERENCES failure_codes (id),
    action_report       text,
    external_cost       numeric(12, 2) NOT NULL DEFAULT 0,
    loto_required       boolean        NOT NULL DEFAULT false,
    loto_completed_at   timestamptz,
    created_by          uuid           NOT NULL REFERENCES users (id),
    closed_by           uuid           REFERENCES users (id),
    closed_at           timestamptz,
    created_at          timestamptz    NOT NULL DEFAULT now(),
    updated_at          timestamptz    NOT NULL DEFAULT now(),
    version             bigint         NOT NULL DEFAULT 0,
    deleted_at          timestamptz,
    CONSTRAINT ck_work_orders_type CHECK (type IN ('CORRECTIVE', 'PREVENTIVE', 'IMPROVEMENT', 'INSPECTION')),
    CONSTRAINT ck_work_orders_priority CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    CONSTRAINT ck_work_orders_status CHECK (status IN ('NEW', 'PLANNED', 'IN_PROGRESS', 'WAITING_PARTS', 'DONE', 'CLOSED', 'CANCELLED')),
    CONSTRAINT ck_work_orders_downtime CHECK (downtime_end IS NULL OR (downtime_start IS NOT NULL AND downtime_end >= downtime_start)),
    CONSTRAINT ck_work_orders_actual CHECK (actual_end IS NULL OR (actual_start IS NOT NULL AND actual_end >= actual_start)),
    CONSTRAINT ck_work_orders_estimated CHECK (estimated_minutes IS NULL OR estimated_minutes > 0),
    CONSTRAINT ck_work_orders_external_cost CHECK (external_cost >= 0),
    CONSTRAINT ck_work_orders_preventive CHECK (type <> 'PREVENTIVE' OR preventive_plan_id IS NOT NULL),
    CONSTRAINT ck_work_orders_closed CHECK (status <> 'CLOSED' OR closed_at IS NOT NULL)
);
CREATE UNIQUE INDEX uq_work_orders_number ON work_orders (number);
-- Une DI donne au plus un OT.
CREATE UNIQUE INDEX uq_work_orders_work_request ON work_orders (work_request_id) WHERE work_request_id IS NOT NULL AND deleted_at IS NULL;
CREATE INDEX ix_work_orders_equipment ON work_orders (equipment_id);
CREATE INDEX ix_work_orders_status ON work_orders (status) WHERE deleted_at IS NULL;
CREATE INDEX ix_work_orders_plan ON work_orders (preventive_plan_id);
CREATE INDEX ix_work_orders_planned_start ON work_orders (planned_start);

-- EF-13 : affectation à un ou plusieurs techniciens.
CREATE TABLE work_order_assignments (
    id             uuid PRIMARY KEY,
    work_order_id  uuid        NOT NULL REFERENCES work_orders (id),
    technician_id  uuid        NOT NULL REFERENCES users (id),
    lead           boolean     NOT NULL DEFAULT false,
    created_at     timestamptz NOT NULL DEFAULT now(),
    updated_at     timestamptz NOT NULL DEFAULT now(),
    version        bigint      NOT NULL DEFAULT 0,
    deleted_at     timestamptz
);
CREATE UNIQUE INDEX uq_work_order_assignments ON work_order_assignments (work_order_id, technician_id) WHERE deleted_at IS NULL;
CREATE INDEX ix_work_order_assignments_technician ON work_order_assignments (technician_id) WHERE deleted_at IS NULL;

-- EF-14 : historique des statuts (base de la résolution « transition la plus avancée gagne »).
CREATE TABLE work_order_status_history (
    id             uuid PRIMARY KEY,
    work_order_id  uuid        NOT NULL REFERENCES work_orders (id),
    from_status    varchar(15),
    to_status      varchar(15) NOT NULL,
    changed_by     uuid        NOT NULL REFERENCES users (id),
    changed_at     timestamptz NOT NULL,
    comment        text,
    created_at     timestamptz NOT NULL DEFAULT now(),
    updated_at     timestamptz NOT NULL DEFAULT now(),
    version        bigint      NOT NULL DEFAULT 0,
    deleted_at     timestamptz,
    CONSTRAINT ck_wo_history_to CHECK (to_status IN ('NEW', 'PLANNED', 'IN_PROGRESS', 'WAITING_PARTS', 'DONE', 'CLOSED', 'CANCELLED')),
    CONSTRAINT ck_wo_history_from CHECK (from_status IS NULL OR from_status IN ('NEW', 'PLANNED', 'IN_PROGRESS', 'WAITING_PARTS', 'DONE', 'CLOSED', 'CANCELLED'))
);
CREATE INDEX ix_wo_history_work_order ON work_order_status_history (work_order_id, changed_at);

-- EF-15/16 : temps passé par technicien (MTTR). finished_at NULL = chronomètre en cours.
CREATE TABLE work_order_labor (
    id             uuid PRIMARY KEY,
    work_order_id  uuid           NOT NULL REFERENCES work_orders (id),
    technician_id  uuid           NOT NULL REFERENCES users (id),
    started_at     timestamptz    NOT NULL,
    finished_at    timestamptz,
    hourly_rate    numeric(12, 2),
    notes          text,
    created_at     timestamptz    NOT NULL DEFAULT now(),
    updated_at     timestamptz    NOT NULL DEFAULT now(),
    version        bigint         NOT NULL DEFAULT 0,
    deleted_at     timestamptz,
    CONSTRAINT ck_work_order_labor_period CHECK (finished_at IS NULL OR finished_at > started_at),
    CONSTRAINT ck_work_order_labor_rate CHECK (hourly_rate IS NULL OR hourly_rate >= 0)
);
CREATE INDEX ix_work_order_labor_work_order ON work_order_labor (work_order_id);
CREATE INDEX ix_work_order_labor_technician ON work_order_labor (technician_id, started_at);

-- EF-23 : check-list de l'OT (copiée depuis plan_tasks à la génération).
CREATE TABLE work_order_tasks (
    id                    uuid PRIMARY KEY,
    work_order_id         uuid           NOT NULL REFERENCES work_orders (id),
    plan_task_id          uuid           REFERENCES plan_tasks (id),
    position              integer        NOT NULL,
    label                 varchar(300)   NOT NULL,
    requires_measurement  boolean        NOT NULL DEFAULT false,
    unit                  varchar(16),
    min_value             numeric(14, 3),
    max_value             numeric(14, 3),
    measured_value        numeric(14, 3),
    done                  boolean        NOT NULL DEFAULT false,
    done_by               uuid           REFERENCES users (id),
    done_at               timestamptz,
    created_at            timestamptz    NOT NULL DEFAULT now(),
    updated_at            timestamptz    NOT NULL DEFAULT now(),
    version               bigint         NOT NULL DEFAULT 0,
    deleted_at            timestamptz,
    CONSTRAINT ck_work_order_tasks_position CHECK (position >= 0),
    CONSTRAINT ck_work_order_tasks_bounds CHECK (min_value IS NULL OR max_value IS NULL OR min_value <= max_value)
);
CREATE INDEX ix_work_order_tasks_work_order ON work_order_tasks (work_order_id, position);

-- EF-33 : pièces réservées puis consommées sur l'OT.
CREATE TABLE work_order_parts (
    id                 uuid PRIMARY KEY,
    work_order_id      uuid           NOT NULL REFERENCES work_orders (id),
    part_id            uuid           NOT NULL REFERENCES parts (id),
    quantity_reserved  numeric(12, 3) NOT NULL DEFAULT 0,
    quantity_consumed  numeric(12, 3) NOT NULL DEFAULT 0,
    unit_cost          numeric(12, 2),
    created_at         timestamptz    NOT NULL DEFAULT now(),
    updated_at         timestamptz    NOT NULL DEFAULT now(),
    version            bigint         NOT NULL DEFAULT 0,
    deleted_at         timestamptz,
    CONSTRAINT ck_work_order_parts_quantities CHECK (quantity_reserved >= 0 AND quantity_consumed >= 0),
    CONSTRAINT ck_work_order_parts_cost CHECK (unit_cost IS NULL OR unit_cost >= 0)
);
CREATE INDEX ix_work_order_parts_work_order ON work_order_parts (work_order_id);
CREATE INDEX ix_work_order_parts_part ON work_order_parts (part_id);

-- Métadonnées des fichiers stockés dans MinIO.
CREATE TABLE attachments (
    id               uuid PRIMARY KEY,
    storage_key      varchar(500) NOT NULL,
    file_name        varchar(255) NOT NULL,
    content_type     varchar(100) NOT NULL,
    size_bytes       bigint       NOT NULL,
    checksum_sha256  varchar(64),
    kind             varchar(15)  NOT NULL,
    uploaded_by      uuid         REFERENCES users (id),
    work_request_id  uuid         REFERENCES work_requests (id),
    work_order_id    uuid         REFERENCES work_orders (id),
    created_at       timestamptz  NOT NULL DEFAULT now(),
    updated_at       timestamptz  NOT NULL DEFAULT now(),
    version          bigint       NOT NULL DEFAULT 0,
    deleted_at       timestamptz,
    CONSTRAINT ck_attachments_kind CHECK (kind IN ('PHOTO_BEFORE', 'PHOTO_AFTER', 'PHOTO', 'SIGNATURE', 'LOTO_PROOF', 'VIDEO', 'DOCUMENT')),
    CONSTRAINT ck_attachments_size CHECK (size_bytes >= 0)
);
CREATE UNIQUE INDEX uq_attachments_storage_key ON attachments (storage_key);
CREATE INDEX ix_attachments_work_request ON attachments (work_request_id) WHERE work_request_id IS NOT NULL;
CREATE INDEX ix_attachments_work_order ON attachments (work_order_id) WHERE work_order_id IS NOT NULL;

-- EF-03 : documents attachés à un équipement.
CREATE TABLE equipment_documents (
    id             uuid PRIMARY KEY,
    equipment_id   uuid         NOT NULL REFERENCES equipment (id),
    attachment_id  uuid         NOT NULL REFERENCES attachments (id),
    doc_type       varchar(10)  NOT NULL,
    title          varchar(200) NOT NULL,
    created_at     timestamptz  NOT NULL DEFAULT now(),
    updated_at     timestamptz  NOT NULL DEFAULT now(),
    version        bigint       NOT NULL DEFAULT 0,
    deleted_at     timestamptz,
    CONSTRAINT ck_equipment_documents_type CHECK (doc_type IN ('MANUAL', 'SCHEMATIC', 'PHOTO', 'SAFETY'))
);
CREATE INDEX ix_equipment_documents_equipment ON equipment_documents (equipment_id);
CREATE UNIQUE INDEX uq_equipment_documents_attachment ON equipment_documents (attachment_id) WHERE deleted_at IS NULL;
