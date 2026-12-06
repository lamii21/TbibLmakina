-- V11 : module préventif (EF-20 à EF-24, ADR 0010).

-- Plans : description, compétences, technicien par défaut et référence de départ de l'échéance.
ALTER TABLE preventive_plans
    ADD COLUMN description            text,
    ADD COLUMN required_skills        text[]  NOT NULL DEFAULT '{}',
    ADD COLUMN default_technician_id  uuid    REFERENCES users (id),
    ADD COLUMN start_date             date,
    ADD COLUMN meter_start_value      numeric(14, 3);
UPDATE preventive_plans SET start_date = created_at::date WHERE start_date IS NULL;
ALTER TABLE preventive_plans ALTER COLUMN start_date SET NOT NULL;
CREATE INDEX ix_preventive_plans_meter ON preventive_plans (meter_id) WHERE meter_id IS NOT NULL;

-- Gammes : type d'étape (case à cocher, valeur mesurée, photo obligatoire) à la place du booléen.
ALTER TABLE plan_tasks ADD COLUMN task_type varchar(10) NOT NULL DEFAULT 'CHECK';
UPDATE plan_tasks SET task_type = 'MEASURE' WHERE requires_measurement;
ALTER TABLE plan_tasks
    DROP COLUMN requires_measurement,
    ADD CONSTRAINT ck_plan_tasks_type CHECK (task_type IN ('CHECK', 'MEASURE', 'PHOTO')),
    ADD CONSTRAINT ck_plan_tasks_measure_fields CHECK (
        task_type = 'MEASURE' OR (unit IS NULL AND min_value IS NULL AND max_value IS NULL));

ALTER TABLE work_order_tasks ADD COLUMN task_type varchar(10) NOT NULL DEFAULT 'CHECK';
UPDATE work_order_tasks SET task_type = 'MEASURE' WHERE requires_measurement;
ALTER TABLE work_order_tasks
    DROP COLUMN requires_measurement,
    ADD COLUMN out_of_range         boolean NOT NULL DEFAULT false,
    ADD COLUMN comment              text,
    ADD COLUMN photo_attachment_id  uuid REFERENCES attachments (id),
    ADD COLUMN work_request_id      uuid REFERENCES work_requests (id),
    ADD CONSTRAINT ck_work_order_tasks_type CHECK (task_type IN ('CHECK', 'MEASURE', 'PHOTO')),
    ADD CONSTRAINT ck_work_order_tasks_measure_fields CHECK (
        task_type = 'MEASURE' OR (unit IS NULL AND min_value IS NULL AND max_value IS NULL AND measured_value IS NULL)),
    ADD CONSTRAINT ck_work_order_tasks_done CHECK ((done_at IS NULL) = (NOT done));

ALTER TABLE attachments DROP CONSTRAINT ck_attachments_kind;
ALTER TABLE attachments ADD CONSTRAINT ck_attachments_kind CHECK (kind IN (
    'PHOTO_BEFORE', 'PHOTO_AFTER', 'PHOTO', 'SIGNATURE', 'LOTO_PROOF', 'VIDEO', 'DOCUMENT', 'TASK_PHOTO'));

-- Acteur « système » (ADR 0010) : NULL = généré automatiquement, réservé aux OT préventifs.
ALTER TABLE work_orders ALTER COLUMN created_by DROP NOT NULL;
ALTER TABLE work_orders ADD CONSTRAINT ck_work_orders_system_creator CHECK (created_by IS NOT NULL OR type = 'PREVENTIVE');
ALTER TABLE work_order_status_history ALTER COLUMN changed_by DROP NOT NULL;

-- Valeur du compteur au passage DONE (référence de l'échéance compteur) et relevé correspondant,
-- protégé de la purge des relevés IoT (ADR 0012).
ALTER TABLE work_orders
    ADD COLUMN meter_value_at_completion  numeric(14, 3),
    ADD COLUMN completion_reading_id      uuid REFERENCES meter_readings (id);
CREATE INDEX ix_work_orders_completion_reading ON work_orders (completion_reading_id)
    WHERE completion_reading_id IS NOT NULL;

-- Jamais deux OT préventifs ouverts pour le même plan (ADR 0010).
CREATE UNIQUE INDEX uq_work_orders_open_preventive ON work_orders (preventive_plan_id)
    WHERE type = 'PREVENTIVE' AND status IN ('NEW', 'PLANNED', 'IN_PROGRESS', 'WAITING_PARTS') AND deleted_at IS NULL;
-- Dernière réalisation d'un plan.
CREATE INDEX ix_work_orders_plan_done ON work_orders (preventive_plan_id, actual_end DESC)
    WHERE preventive_plan_id IS NOT NULL AND status IN ('DONE', 'CLOSED') AND deleted_at IS NULL;

-- DI créée depuis une alerte de seuil (ADR 0011).
ALTER TABLE work_requests DROP CONSTRAINT ck_work_requests_source;
ALTER TABLE work_requests ADD CONSTRAINT ck_work_requests_source CHECK (
    source IN ('QR', 'WEB', 'MOBILE', 'VOICE', 'WHATSAPP', 'IOT'));
