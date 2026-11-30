-- V4 : plans préventifs (EF-20 à EF-24) et gammes opératoires.

CREATE TABLE preventive_plans (
    id                    uuid PRIMARY KEY,
    equipment_id          uuid           NOT NULL REFERENCES equipment (id),
    name                  varchar(200)   NOT NULL,
    trigger_type          varchar(10)    NOT NULL,
    interval_value        integer,
    interval_unit         varchar(5),
    meter_id              uuid           REFERENCES meters (id),
    meter_interval        numeric(14, 3),
    lead_time_days        integer        NOT NULL DEFAULT 0,
    default_priority      varchar(10)    NOT NULL DEFAULT 'MEDIUM',
    estimated_minutes     integer,
    next_due_date         date,
    next_due_meter_value  numeric(14, 3),
    last_generated_at     timestamptz,
    active                boolean        NOT NULL DEFAULT true,
    created_at            timestamptz    NOT NULL DEFAULT now(),
    updated_at            timestamptz    NOT NULL DEFAULT now(),
    version               bigint         NOT NULL DEFAULT 0,
    deleted_at            timestamptz,
    CONSTRAINT ck_preventive_trigger CHECK (trigger_type IN ('CALENDAR', 'METER', 'MIXED')),
    CONSTRAINT ck_preventive_interval_unit CHECK (interval_unit IS NULL OR interval_unit IN ('DAY', 'WEEK', 'MONTH')),
    CONSTRAINT ck_preventive_priority CHECK (default_priority IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    CONSTRAINT ck_preventive_lead_time CHECK (lead_time_days >= 0),
    CONSTRAINT ck_preventive_estimated CHECK (estimated_minutes IS NULL OR estimated_minutes > 0),
    -- Calendrier : intervalle obligatoire. Compteur : compteur + pas obligatoires. Mixte : les deux.
    CONSTRAINT ck_preventive_calendar_fields CHECK (
        trigger_type = 'METER' OR (interval_value IS NOT NULL AND interval_value > 0 AND interval_unit IS NOT NULL)),
    CONSTRAINT ck_preventive_meter_fields CHECK (
        trigger_type = 'CALENDAR' OR (meter_id IS NOT NULL AND meter_interval IS NOT NULL AND meter_interval > 0))
);
CREATE INDEX ix_preventive_plans_equipment ON preventive_plans (equipment_id);
CREATE INDEX ix_preventive_plans_due ON preventive_plans (next_due_date) WHERE active AND deleted_at IS NULL;

CREATE TABLE plan_tasks (
    id                    uuid PRIMARY KEY,
    plan_id               uuid           NOT NULL REFERENCES preventive_plans (id),
    position              integer        NOT NULL,
    label                 varchar(300)   NOT NULL,
    requires_measurement  boolean        NOT NULL DEFAULT false,
    unit                  varchar(16),
    min_value             numeric(14, 3),
    max_value             numeric(14, 3),
    created_at            timestamptz    NOT NULL DEFAULT now(),
    updated_at            timestamptz    NOT NULL DEFAULT now(),
    version               bigint         NOT NULL DEFAULT 0,
    deleted_at            timestamptz,
    CONSTRAINT ck_plan_tasks_position CHECK (position >= 0),
    CONSTRAINT ck_plan_tasks_bounds CHECK (min_value IS NULL OR max_value IS NULL OR min_value <= max_value)
);
CREATE UNIQUE INDEX uq_plan_tasks_position ON plan_tasks (plan_id, position) WHERE deleted_at IS NULL;
