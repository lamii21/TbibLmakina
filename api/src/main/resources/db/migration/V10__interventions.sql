-- V10 : module Interventions (phase 3) — consignation LOTO (EI-07), notifications internes,
-- index du planning. Les tables DI / OT existent depuis V5.

-- EI-07 : check-list de consignation paramétrable par l'administrateur.
-- equipment_family NULL = étape applicable à toutes les familles.
CREATE TABLE lockout_checklist_items (
    id                uuid PRIMARY KEY,
    position          integer      NOT NULL,
    label_fr          varchar(300) NOT NULL,
    label_ar          varchar(300),
    equipment_family  varchar(32),
    active            boolean      NOT NULL DEFAULT true,
    created_at        timestamptz  NOT NULL DEFAULT now(),
    updated_at        timestamptz  NOT NULL DEFAULT now(),
    version           bigint       NOT NULL DEFAULT 0,
    deleted_at        timestamptz,
    CONSTRAINT ck_lockout_items_position CHECK (position >= 0)
);
CREATE INDEX ix_lockout_items_position ON lockout_checklist_items (position) WHERE deleted_at IS NULL;

-- Copie de la check-list sur l'OT au moment où la consignation devient obligatoire
-- (libellés figés : une modification ultérieure du modèle ne change pas un OT existant).
CREATE TABLE work_order_lockout_steps (
    id             uuid PRIMARY KEY,
    work_order_id  uuid         NOT NULL REFERENCES work_orders (id),
    item_id        uuid         REFERENCES lockout_checklist_items (id),
    position       integer      NOT NULL,
    label_fr       varchar(300) NOT NULL,
    label_ar       varchar(300),
    checked_by     uuid         REFERENCES users (id),
    checked_at     timestamptz,
    created_at     timestamptz  NOT NULL DEFAULT now(),
    updated_at     timestamptz  NOT NULL DEFAULT now(),
    version        bigint       NOT NULL DEFAULT 0,
    deleted_at     timestamptz,
    CONSTRAINT ck_wo_lockout_steps_checked CHECK ((checked_at IS NULL) = (checked_by IS NULL))
);
CREATE INDEX ix_wo_lockout_steps_work_order ON work_order_lockout_steps (work_order_id, position);

ALTER TABLE work_orders
    ADD COLUMN loto_completed_by uuid REFERENCES users (id),
    ADD CONSTRAINT ck_work_orders_loto_completed CHECK ((loto_completed_at IS NULL) = (loto_completed_by IS NULL));

-- Check-list standard (données de référence, modifiable par l'administrateur).
INSERT INTO lockout_checklist_items (id, position, label_fr, label_ar) VALUES
    ('01936a00-0000-7000-8000-000000000101', 0, 'Arrêter la machine et prévenir l''opérateur',
     'إيقاف الآلة وإخبار العامل'),
    ('01936a00-0000-7000-8000-000000000102', 1, 'Séparer toutes les sources d''énergie (électrique, pneumatique, hydraulique)',
     'فصل جميع مصادر الطاقة (الكهربائية، الهوائية، الهيدروليكية)'),
    ('01936a00-0000-7000-8000-000000000103', 2, 'Condamner les sectionneurs par cadenas personnel',
     'قفل القواطع بالقفل الشخصي'),
    ('01936a00-0000-7000-8000-000000000104', 3, 'Vérifier l''absence d''énergie (VAT, purge des circuits)',
     'التحقق من انعدام الطاقة (فحص الجهد، تفريغ الدوائر)'),
    ('01936a00-0000-7000-8000-000000000105', 4, 'Poser la signalisation « Consignation en cours – ne pas manœuvrer »',
     'وضع لافتة «عزل جارٍ – ممنوع التشغيل»');

-- EF-11, EF-13 : notifications internes (cloche de l'interface).
CREATE TABLE notifications (
    id            uuid PRIMARY KEY,
    recipient_id  uuid         NOT NULL REFERENCES users (id),
    type          varchar(30)  NOT NULL,
    entity_type   varchar(30)  NOT NULL,
    entity_id     uuid         NOT NULL,
    payload       jsonb,
    read_at       timestamptz,
    created_at    timestamptz  NOT NULL DEFAULT now(),
    updated_at    timestamptz  NOT NULL DEFAULT now(),
    version       bigint       NOT NULL DEFAULT 0,
    deleted_at    timestamptz,
    CONSTRAINT ck_notifications_type CHECK (type IN ('WORK_REQUEST_CREATED', 'WORK_REQUEST_REJECTED', 'WORK_ORDER_ASSIGNED'))
);
CREATE INDEX ix_notifications_recipient ON notifications (recipient_id, created_at DESC) WHERE deleted_at IS NULL;
CREATE INDEX ix_notifications_unread ON notifications (recipient_id) WHERE read_at IS NULL AND deleted_at IS NULL;

-- Charge par technicien et planning (EF-13, EF-17).
CREATE INDEX ix_work_order_assignments_technician_wo ON work_order_assignments (technician_id, work_order_id)
    WHERE deleted_at IS NULL;
CREATE INDEX ix_work_order_assignments_work_order ON work_order_assignments (work_order_id) WHERE deleted_at IS NULL;
-- Arrêts en cours d'un équipement (retour à l'état « en marche »).
CREATE INDEX ix_work_orders_open_downtime ON work_orders (equipment_id)
    WHERE downtime_start IS NOT NULL AND downtime_end IS NULL AND deleted_at IS NULL;
CREATE INDEX ix_work_requests_requested_by_created ON work_requests (requested_by, created_at DESC) WHERE deleted_at IS NULL;
