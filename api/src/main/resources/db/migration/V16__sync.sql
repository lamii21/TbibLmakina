-- V16 : synchronisation hors ligne robuste (phase 7, ADR 0015, ENF-02 à ENF-06, ENF-41).
--
-- 1. changed_at : heure de début de la transaction qui a écrit la ligne (now()), posée par trigger sur chaque
--    table lue par le mobile, y compris pour les écritures en SQL natif. Le flux GET /api/sync/changes lit
--    « changed_at >= curseur », le curseur étant le début de la plus ancienne transaction encore ouverte :
--    une transaction longue qui valide après une lecture n'est jamais manquée.
-- 2. sync_tombstones : trace d'une ligne retirée du périmètre d'un téléphone (affectation retirée, liaison
--    supprimée physiquement), purgée après 30 jours (au-delà, le curseur est refusé : 410).
-- 3. sync_conflicts : conflits non fusionnables (§7.1), tranchés par le responsable.
-- 4. work_order_status_history.work_order_version : version de l'OT sur laquelle la transition a été faite,
--    pour reconnaître un retour en arrière fait au bureau depuis la version de base du mobile.

CREATE FUNCTION sync_touch() RETURNS trigger AS $$
BEGIN
    NEW.changed_at := now();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DO $$
DECLARE
    t text;
BEGIN
    FOREACH t IN ARRAY ARRAY['work_orders', 'work_order_assignments', 'work_order_tasks', 'work_order_lockout_steps',
            'work_order_labor', 'work_order_parts', 'attachments', 'stock_movements', 'parts', 'equipment', 'meters',
            'failure_codes', 'equipment_documents', 'equipment_parts']
    LOOP
        EXECUTE format('ALTER TABLE %I ADD COLUMN changed_at timestamptz NOT NULL DEFAULT now()', t);
        EXECUTE format('CREATE INDEX ix_%s_changed_at ON %I (changed_at)', t, t);
        EXECUTE format('CREATE TRIGGER trg_%s_sync_touch BEFORE INSERT OR UPDATE ON %I '
                || 'FOR EACH ROW EXECUTE FUNCTION sync_touch()', t, t);
    END LOOP;
END;
$$;

CREATE TABLE sync_tombstones (
    id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    entity      varchar(40) NOT NULL,
    entity_id   uuid        NOT NULL,
    parent_id   uuid,
    user_id     uuid,
    changed_at  timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT ck_sync_tombstones_entity CHECK (entity IN ('WORK_ORDER_ASSIGNMENT', 'EQUIPMENT_PART'))
);
CREATE INDEX ix_sync_tombstones_changed_at ON sync_tombstones (changed_at);
CREATE INDEX ix_sync_tombstones_user ON sync_tombstones (user_id, changed_at) WHERE user_id IS NOT NULL;

-- Affectation retirée (suppression logique, ou physique par sécurité) : l'OT quitte le téléphone du technicien.
CREATE FUNCTION sync_tombstone_assignment() RETURNS trigger AS $$
BEGIN
    IF TG_OP = 'DELETE' THEN
        IF OLD.deleted_at IS NULL THEN
            INSERT INTO sync_tombstones (entity, entity_id, user_id)
            VALUES ('WORK_ORDER_ASSIGNMENT', OLD.work_order_id, OLD.technician_id);
        END IF;
        RETURN OLD;
    END IF;
    IF OLD.deleted_at IS NULL AND NEW.deleted_at IS NOT NULL THEN
        INSERT INTO sync_tombstones (entity, entity_id, user_id)
        VALUES ('WORK_ORDER_ASSIGNMENT', NEW.work_order_id, NEW.technician_id);
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_work_order_assignments_tombstone AFTER UPDATE OR DELETE ON work_order_assignments
    FOR EACH ROW EXECUTE FUNCTION sync_tombstone_assignment();

-- Pièce retirée des pièces compatibles d'un équipement (table de liaison sans deleted_at).
CREATE FUNCTION sync_tombstone_equipment_part() RETURNS trigger AS $$
BEGIN
    INSERT INTO sync_tombstones (entity, entity_id, parent_id) VALUES ('EQUIPMENT_PART', OLD.part_id, OLD.equipment_id);
    RETURN OLD;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_equipment_parts_tombstone AFTER DELETE ON equipment_parts
    FOR EACH ROW EXECUTE FUNCTION sync_tombstone_equipment_part();

CREATE TABLE sync_conflicts (
    id                  uuid PRIMARY KEY,
    work_order_id       uuid         NOT NULL REFERENCES work_orders (id),
    task_id             uuid         REFERENCES work_order_tasks (id),
    technician_id       uuid         NOT NULL REFERENCES users (id),
    operation_id        uuid,
    kind                varchar(20)  NOT NULL,
    field               varchar(40),
    base_value          text,
    mobile_value        text,
    server_value        text,
    payload             jsonb        NOT NULL DEFAULT '{}',
    status              varchar(10)  NOT NULL DEFAULT 'OPEN',
    resolution          varchar(12),
    resolved_by         uuid         REFERENCES users (id),
    resolved_at         timestamptz,
    resolution_comment  text,
    changed_at          timestamptz  NOT NULL DEFAULT now(),
    created_at          timestamptz  NOT NULL DEFAULT now(),
    updated_at          timestamptz  NOT NULL DEFAULT now(),
    version             bigint       NOT NULL DEFAULT 0,
    deleted_at          timestamptz,
    CONSTRAINT ck_sync_conflicts_kind CHECK (kind IN ('FIELD', 'LATE_UPDATE', 'STATUS_ROLLBACK', 'CANCELLED_WORK',
            'LATE_ADDITION')),
    CONSTRAINT ck_sync_conflicts_status CHECK (status IN ('OPEN', 'RESOLVED')),
    CONSTRAINT ck_sync_conflicts_resolution CHECK (resolution IS NULL OR resolution IN ('KEEP_SERVER', 'TAKE_MOBILE')),
    CONSTRAINT ck_sync_conflicts_resolved CHECK ((status = 'RESOLVED') = (resolved_at IS NOT NULL))
);
-- Un rejeu de la même opération ne crée pas un second conflit pour le même champ.
CREATE UNIQUE INDEX uq_sync_conflicts_operation ON sync_conflicts (operation_id, coalesce(field, ''))
    WHERE operation_id IS NOT NULL;
CREATE INDEX ix_sync_conflicts_work_order ON sync_conflicts (work_order_id);
CREATE INDEX ix_sync_conflicts_open ON sync_conflicts (status, created_at) WHERE status = 'OPEN';
CREATE INDEX ix_sync_conflicts_technician ON sync_conflicts (technician_id, changed_at);
CREATE TRIGGER trg_sync_conflicts_sync_touch BEFORE INSERT OR UPDATE ON sync_conflicts
    FOR EACH ROW EXECUTE FUNCTION sync_touch();

ALTER TABLE work_order_status_history ADD COLUMN work_order_version bigint;

ALTER TABLE notifications DROP CONSTRAINT ck_notifications_type;
ALTER TABLE notifications ADD CONSTRAINT ck_notifications_type CHECK (type IN (
    'WORK_REQUEST_CREATED', 'WORK_REQUEST_REJECTED', 'WORK_ORDER_ASSIGNED',
    'PREVENTIVE_WORK_ORDER_GENERATED', 'ALERT_RAISED',
    'STOCK_BELOW_MINIMUM', 'WORK_ORDER_RESERVATION_TRANSFERRED',
    'STOCK_DISCREPANCY', 'SYNC_CONFLICT'));
