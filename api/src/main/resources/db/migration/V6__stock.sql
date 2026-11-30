-- V6 : demandes d'achat et mouvements de stock (EF-31, EF-32).

CREATE TABLE purchase_requests (
    id              uuid PRIMARY KEY,
    number          varchar(20)    NOT NULL,
    part_id         uuid           NOT NULL REFERENCES parts (id),
    supplier_id     uuid           REFERENCES suppliers (id),
    quantity        numeric(12, 3) NOT NULL,
    status          varchar(10)    NOT NULL DEFAULT 'DRAFT',
    auto_generated  boolean        NOT NULL DEFAULT false,
    requested_by    uuid           REFERENCES users (id),
    approved_by     uuid           REFERENCES users (id),
    approved_at     timestamptz,
    notes           text,
    created_at      timestamptz    NOT NULL DEFAULT now(),
    updated_at      timestamptz    NOT NULL DEFAULT now(),
    version         bigint         NOT NULL DEFAULT 0,
    deleted_at      timestamptz,
    CONSTRAINT ck_purchase_requests_quantity CHECK (quantity > 0),
    CONSTRAINT ck_purchase_requests_status CHECK (status IN ('DRAFT', 'SUBMITTED', 'APPROVED', 'ORDERED', 'RECEIVED', 'CANCELLED')),
    -- Une demande manuelle a un demandeur ; une demande automatique (seuil franchi) n'en a pas.
    CONSTRAINT ck_purchase_requests_requester CHECK (auto_generated OR requested_by IS NOT NULL)
);
CREATE UNIQUE INDEX uq_purchase_requests_number ON purchase_requests (number);
CREATE INDEX ix_purchase_requests_part ON purchase_requests (part_id);
CREATE INDEX ix_purchase_requests_status ON purchase_requests (status) WHERE deleted_at IS NULL;

-- Le mobile n'envoie jamais une quantité en stock, seulement des mouvements (§7.1).
-- quantity est positive ; le sens vient du type. Seul ADJUSTMENT est signé (écart d'inventaire).
CREATE TABLE stock_movements (
    id                   uuid PRIMARY KEY,
    part_id              uuid           NOT NULL REFERENCES parts (id),
    type                 varchar(10)    NOT NULL,
    quantity             numeric(12, 3) NOT NULL,
    unit_cost            numeric(12, 2),
    work_order_id        uuid           REFERENCES work_orders (id),
    purchase_request_id  uuid           REFERENCES purchase_requests (id),
    performed_by         uuid           NOT NULL REFERENCES users (id),
    occurred_at          timestamptz    NOT NULL,
    reason               text,
    created_at           timestamptz    NOT NULL DEFAULT now(),
    updated_at           timestamptz    NOT NULL DEFAULT now(),
    version              bigint         NOT NULL DEFAULT 0,
    deleted_at           timestamptz,
    CONSTRAINT ck_stock_movements_type CHECK (type IN ('IN', 'OUT', 'RETURN', 'ADJUSTMENT')),
    CONSTRAINT ck_stock_movements_quantity CHECK (
        (type = 'ADJUSTMENT' AND quantity <> 0) OR (type <> 'ADJUSTMENT' AND quantity > 0)),
    CONSTRAINT ck_stock_movements_cost CHECK (unit_cost IS NULL OR unit_cost >= 0),
    -- Une sortie est toujours liée à un OT (EF-31).
    CONSTRAINT ck_stock_movements_out_work_order CHECK (type <> 'OUT' OR work_order_id IS NOT NULL)
);
CREATE INDEX ix_stock_movements_part_time ON stock_movements (part_id, occurred_at);
CREATE INDEX ix_stock_movements_work_order ON stock_movements (work_order_id) WHERE work_order_id IS NOT NULL;
