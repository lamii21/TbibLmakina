-- V3 : référentiel technique — fournisseurs, équipements, compteurs, pièces.

CREATE TABLE suppliers (
    id              uuid PRIMARY KEY,
    name            varchar(200) NOT NULL,
    ice             varchar(15),
    contact_name    varchar(150),
    phone           varchar(30),
    email           varchar(254),
    address         varchar(500),
    lead_time_days  integer,
    created_at      timestamptz  NOT NULL DEFAULT now(),
    updated_at      timestamptz  NOT NULL DEFAULT now(),
    version         bigint       NOT NULL DEFAULT 0,
    deleted_at      timestamptz,
    CONSTRAINT ck_suppliers_lead_time CHECK (lead_time_days IS NULL OR lead_time_days >= 0)
);
CREATE UNIQUE INDEX uq_suppliers_name ON suppliers (lower(name)) WHERE deleted_at IS NULL;

-- Arborescence EF-01 : site > atelier/ligne (areas) > machine > sous-ensemble (parent_id).
CREATE TABLE equipment (
    id                         uuid PRIMARY KEY,
    area_id                    uuid         NOT NULL REFERENCES areas (id),
    parent_id                  uuid         REFERENCES equipment (id),
    code                       varchar(32)  NOT NULL,
    name                       varchar(200) NOT NULL,
    family                     varchar(32)  NOT NULL,
    brand                      varchar(100),
    model                      varchar(100),
    serial_number              varchar(100),
    commissioning_date         date,
    criticality                varchar(1)   NOT NULL DEFAULT 'B',
    status                     varchar(20)  NOT NULL DEFAULT 'RUNNING',
    production_value_per_hour  numeric(12, 2),
    supplier_id                uuid         REFERENCES suppliers (id),
    warranty_end_date          date,
    qr_token                   varchar(64)  NOT NULL,
    created_at                 timestamptz  NOT NULL DEFAULT now(),
    updated_at                 timestamptz  NOT NULL DEFAULT now(),
    version                    bigint       NOT NULL DEFAULT 0,
    deleted_at                 timestamptz,
    CONSTRAINT ck_equipment_family CHECK (family IN (
        'PRESS', 'COMPRESSOR', 'CONVEYOR', 'CNC_LATHE', 'CNC_MILL', 'OVEN', 'PUMP', 'ROBOT',
        'INJECTION_MOLDING', 'PACKAGING', 'GENERATOR', 'CHILLER', 'WELDING', 'BOILER', 'OTHER')),
    CONSTRAINT ck_equipment_criticality CHECK (criticality IN ('A', 'B', 'C')),
    CONSTRAINT ck_equipment_status CHECK (status IN ('RUNNING', 'DOWN', 'UNDER_MAINTENANCE', 'OUT_OF_SERVICE')),
    CONSTRAINT ck_equipment_production_value CHECK (production_value_per_hour IS NULL OR production_value_per_hour >= 0),
    CONSTRAINT ck_equipment_not_own_parent CHECK (parent_id IS NULL OR parent_id <> id)
);
CREATE UNIQUE INDEX uq_equipment_code ON equipment (lower(code)) WHERE deleted_at IS NULL;
CREATE UNIQUE INDEX uq_equipment_qr_token ON equipment (qr_token);
CREATE INDEX ix_equipment_area ON equipment (area_id);
CREATE INDEX ix_equipment_parent ON equipment (parent_id);
CREATE INDEX ix_equipment_status ON equipment (status) WHERE deleted_at IS NULL;

CREATE TABLE meters (
    id               uuid PRIMARY KEY,
    equipment_id     uuid         NOT NULL REFERENCES equipment (id),
    name             varchar(100) NOT NULL,
    kind             varchar(10)  NOT NULL,
    unit             varchar(16)  NOT NULL,
    current_value    numeric(14, 3),
    last_reading_at  timestamptz,
    created_at       timestamptz  NOT NULL DEFAULT now(),
    updated_at       timestamptz  NOT NULL DEFAULT now(),
    version          bigint       NOT NULL DEFAULT 0,
    deleted_at       timestamptz,
    CONSTRAINT ck_meters_kind CHECK (kind IN ('COUNTER', 'GAUGE'))
);
CREATE INDEX ix_meters_equipment ON meters (equipment_id);

CREATE TABLE meter_readings (
    id           uuid PRIMARY KEY,
    meter_id     uuid           NOT NULL REFERENCES meters (id),
    value        numeric(14, 3) NOT NULL,
    read_at      timestamptz    NOT NULL,
    source       varchar(10)    NOT NULL,
    recorded_by  uuid           REFERENCES users (id),
    created_at   timestamptz    NOT NULL DEFAULT now(),
    updated_at   timestamptz    NOT NULL DEFAULT now(),
    version      bigint         NOT NULL DEFAULT 0,
    deleted_at   timestamptz,
    CONSTRAINT ck_meter_readings_source CHECK (source IN ('MANUAL', 'CSV', 'IOT'))
);
CREATE INDEX ix_meter_readings_meter_time ON meter_readings (meter_id, read_at DESC);

CREATE TABLE parts (
    id                     uuid PRIMARY KEY,
    reference              varchar(64)    NOT NULL,
    name                   varchar(200)   NOT NULL,
    description            text,
    location               varchar(64),
    unit                   varchar(16)    NOT NULL DEFAULT 'u',
    unit_price             numeric(12, 2) NOT NULL DEFAULT 0,
    min_stock              numeric(12, 3) NOT NULL DEFAULT 0,
    reorder_quantity       numeric(12, 3),
    -- Valeur dérivée : recalculée côté serveur à partir de stock_movements (§7.1).
    quantity_on_hand       numeric(12, 3) NOT NULL DEFAULT 0,
    abc_class              varchar(1),
    critical               boolean        NOT NULL DEFAULT false,
    preferred_supplier_id  uuid           REFERENCES suppliers (id),
    created_at             timestamptz    NOT NULL DEFAULT now(),
    updated_at             timestamptz    NOT NULL DEFAULT now(),
    version                bigint         NOT NULL DEFAULT 0,
    deleted_at             timestamptz,
    CONSTRAINT ck_parts_abc CHECK (abc_class IS NULL OR abc_class IN ('A', 'B', 'C')),
    CONSTRAINT ck_parts_prices CHECK (unit_price >= 0 AND min_stock >= 0),
    CONSTRAINT ck_parts_reorder CHECK (reorder_quantity IS NULL OR reorder_quantity > 0)
);
CREATE UNIQUE INDEX uq_parts_reference ON parts (lower(reference)) WHERE deleted_at IS NULL;

-- Tables de liaison : pas de champs communs.
CREATE TABLE part_suppliers (
    part_id             uuid NOT NULL REFERENCES parts (id),
    supplier_id         uuid NOT NULL REFERENCES suppliers (id),
    supplier_reference  varchar(64),
    unit_price          numeric(12, 2),
    lead_time_days      integer,
    PRIMARY KEY (part_id, supplier_id),
    CONSTRAINT ck_part_suppliers_values CHECK ((unit_price IS NULL OR unit_price >= 0) AND (lead_time_days IS NULL OR lead_time_days >= 0))
);
CREATE INDEX ix_part_suppliers_supplier ON part_suppliers (supplier_id);

CREATE TABLE equipment_parts (
    equipment_id  uuid NOT NULL REFERENCES equipment (id),
    part_id       uuid NOT NULL REFERENCES parts (id),
    PRIMARY KEY (equipment_id, part_id)
);
CREATE INDEX ix_equipment_parts_part ON equipment_parts (part_id);
