-- V12 : télémétrie MQTT et alertes de seuil (EI-15, ADR 0011 et 0012).

-- Lien mesure MQTT ↔ compteur, seuils d'alerte (jauges uniquement).
ALTER TABLE meters
    ADD COLUMN telemetry_key  varchar(32),
    ADD COLUMN alert_low      numeric(14, 3),
    ADD COLUMN alert_high     numeric(14, 3),
    ADD CONSTRAINT ck_meters_alert_gauge CHECK (kind = 'GAUGE' OR (alert_low IS NULL AND alert_high IS NULL)),
    ADD CONSTRAINT ck_meters_alert_bounds CHECK (alert_low IS NULL OR alert_high IS NULL OR alert_low < alert_high),
    ADD CONSTRAINT ck_meters_telemetry_key CHECK (telemetry_key IS NULL OR telemetry_key ~ '^[a-zA-Z][a-zA-Z0-9_]{0,31}$');
CREATE UNIQUE INDEX uq_meters_telemetry_key ON meters (equipment_id, telemetry_key)
    WHERE telemetry_key IS NOT NULL AND deleted_at IS NULL;

-- Relevé agrégé à la minute : moyenne dans value, maximum ici (température).
ALTER TABLE meter_readings ADD COLUMN max_value numeric(14, 3);
-- Purge des relevés IoT de plus de 90 jours.
CREATE INDEX ix_meter_readings_iot_age ON meter_readings (read_at) WHERE source = 'IOT';

-- Idempotence des messages MQTT (redélivrance QoS 1) ; table technique purgée après 1 h.
CREATE TABLE telemetry_inbox (
    message_id   uuid PRIMARY KEY,
    received_at  timestamptz NOT NULL
);
CREATE INDEX ix_telemetry_inbox_received ON telemetry_inbox (received_at);

-- Alertes de seuil.
CREATE TABLE alerts (
    id                   uuid PRIMARY KEY,
    equipment_id         uuid           NOT NULL REFERENCES equipment (id),
    meter_id             uuid           NOT NULL REFERENCES meters (id),
    type                 varchar(15)    NOT NULL,
    status               varchar(15)    NOT NULL DEFAULT 'NEW',
    threshold            numeric(14, 3) NOT NULL,
    trigger_value        numeric(14, 3) NOT NULL,
    peak_value           numeric(14, 3) NOT NULL,
    last_value           numeric(14, 3) NOT NULL,
    raised_at            timestamptz    NOT NULL,
    last_value_at        timestamptz    NOT NULL,
    acknowledged_by      uuid           REFERENCES users (id),
    acknowledged_at      timestamptz,
    resolved_at          timestamptz,
    work_request_id      uuid           REFERENCES work_requests (id),
    raised_reading_id    uuid           REFERENCES meter_readings (id),
    resolved_reading_id  uuid           REFERENCES meter_readings (id),
    created_at           timestamptz    NOT NULL DEFAULT now(),
    updated_at           timestamptz    NOT NULL DEFAULT now(),
    version              bigint         NOT NULL DEFAULT 0,
    deleted_at           timestamptz,
    CONSTRAINT ck_alerts_type CHECK (type IN ('THRESHOLD_HIGH', 'THRESHOLD_LOW')),
    CONSTRAINT ck_alerts_status CHECK (status IN ('NEW', 'ACKNOWLEDGED', 'RESOLVED')),
    CONSTRAINT ck_alerts_acknowledged CHECK ((acknowledged_at IS NULL) = (acknowledged_by IS NULL)),
    CONSTRAINT ck_alerts_resolved CHECK ((status = 'RESOLVED') = (resolved_at IS NOT NULL))
);
-- Au plus une alerte ouverte par compteur et par sens (ADR 0011).
CREATE UNIQUE INDEX uq_alerts_open ON alerts (meter_id, type)
    WHERE status IN ('NEW', 'ACKNOWLEDGED') AND deleted_at IS NULL;
CREATE INDEX ix_alerts_status ON alerts (status, raised_at DESC) WHERE deleted_at IS NULL;
CREATE INDEX ix_alerts_equipment ON alerts (equipment_id, raised_at DESC);
CREATE INDEX ix_alerts_raised_reading ON alerts (raised_reading_id) WHERE raised_reading_id IS NOT NULL;
CREATE INDEX ix_alerts_resolved_reading ON alerts (resolved_reading_id) WHERE resolved_reading_id IS NOT NULL;

ALTER TABLE notifications DROP CONSTRAINT ck_notifications_type;
-- PREVENTIVE_WORK_ORDER_GENERATED dépasse 30 caractères.
ALTER TABLE notifications ALTER COLUMN type TYPE varchar(40);
ALTER TABLE notifications ADD CONSTRAINT ck_notifications_type CHECK (type IN (
    'WORK_REQUEST_CREATED', 'WORK_REQUEST_REJECTED', 'WORK_ORDER_ASSIGNED',
    'PREVENTIVE_WORK_ORDER_GENERATED', 'ALERT_RAISED'));
