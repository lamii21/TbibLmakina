-- V13 : module Stock (EF-30 à EF-34, EI-14, ADR 0013).
-- Les tables existent depuis V3/V5/V6 sans aucun code qui les alimente : on aligne ici leur
-- vocabulaire sur le module (types de mouvement, statuts de demande d'achat, colonnes de la pièce).

-- ---- Catalogue (EF-30) ----
ALTER TABLE parts DROP CONSTRAINT ck_parts_prices;
-- Le prix de la pièce est le prix moyen pondéré (PMP), recalculé à chaque entrée : 4 décimales
-- pour que les arrondis ne s'accumulent pas d'une entrée à l'autre (affichage à 2 décimales).
ALTER TABLE parts RENAME COLUMN unit_price TO average_unit_cost;
ALTER TABLE parts ALTER COLUMN average_unit_cost TYPE numeric(14, 4);
-- Emplacement structuré (magasin / allée / casier) et criticité A/B/C, comme pour les équipements.
ALTER TABLE parts DROP COLUMN location;
ALTER TABLE parts DROP COLUMN critical;
ALTER TABLE parts
    ADD COLUMN category             varchar(20)    NOT NULL DEFAULT 'OTHER',
    ADD COLUMN warehouse            varchar(64),
    ADD COLUMN aisle                varchar(16),
    ADD COLUMN bin                  varchar(16),
    ADD COLUMN safety_stock         numeric(12, 3) NOT NULL DEFAULT 0,
    ADD COLUMN criticality          varchar(1)     NOT NULL DEFAULT 'C',
    ADD COLUMN photo_attachment_id  uuid           REFERENCES attachments (id),
    -- Valeur dérivée, comme quantity_on_hand : somme des réservations des OT ouverts.
    ADD COLUMN quantity_reserved    numeric(12, 3) NOT NULL DEFAULT 0;
ALTER TABLE parts ADD CONSTRAINT ck_parts_values CHECK (
    average_unit_cost >= 0 AND min_stock >= 0 AND safety_stock >= 0
    AND quantity_on_hand >= 0 AND quantity_reserved >= 0);
ALTER TABLE parts ADD CONSTRAINT ck_parts_criticality CHECK (criticality IN ('A', 'B', 'C'));
ALTER TABLE parts ADD CONSTRAINT ck_parts_category CHECK (category IN (
    'BEARING', 'BELT', 'FILTER', 'LUBRICANT', 'SEAL', 'ELECTRICAL', 'HYDRAULIC', 'PNEUMATIC',
    'SENSOR', 'FASTENER', 'CONSUMABLE', 'OTHER'));
CREATE INDEX ix_parts_category ON parts (category) WHERE deleted_at IS NULL;

-- ---- Mouvements (EF-31) ----
ALTER TABLE stock_movements DROP CONSTRAINT ck_stock_movements_type;
ALTER TABLE stock_movements DROP CONSTRAINT ck_stock_movements_quantity;
ALTER TABLE stock_movements DROP CONSTRAINT ck_stock_movements_cost;
ALTER TABLE stock_movements DROP CONSTRAINT ck_stock_movements_out_work_order;
UPDATE stock_movements SET type = 'RECEIPT' WHERE type = 'IN';
UPDATE stock_movements SET type = 'ISSUE' WHERE type = 'OUT';
ALTER TABLE stock_movements ALTER COLUMN unit_cost TYPE numeric(14, 4);
-- Chaque mouvement est valorisé : prix d'achat (entrée), PMP du moment (sortie, ajustement),
-- coût des sorties de l'OT (retour).
UPDATE stock_movements sm SET unit_cost = p.average_unit_cost FROM parts p
WHERE p.id = sm.part_id AND sm.unit_cost IS NULL;
ALTER TABLE stock_movements ALTER COLUMN unit_cost SET NOT NULL;
ALTER TABLE stock_movements
    ADD CONSTRAINT ck_stock_movements_type CHECK (type IN ('RECEIPT', 'ISSUE', 'RETURN', 'ADJUSTMENT')),
    -- quantity est positive, le sens vient du type ; seul ADJUSTMENT est signé (écart d'inventaire).
    ADD CONSTRAINT ck_stock_movements_quantity CHECK (
        (type = 'ADJUSTMENT' AND quantity <> 0) OR (type <> 'ADJUSTMENT' AND quantity > 0)),
    ADD CONSTRAINT ck_stock_movements_cost CHECK (unit_cost >= 0),
    -- Une sortie et un retour sont toujours liés à un OT (EF-31, ADR 0004).
    ADD CONSTRAINT ck_stock_movements_work_order CHECK (type NOT IN ('ISSUE', 'RETURN') OR work_order_id IS NOT NULL),
    -- Un ajustement d'inventaire porte toujours son motif.
    ADD CONSTRAINT ck_stock_movements_reason CHECK (type <> 'ADJUSTMENT' OR length(trim(reason)) > 0);
DROP INDEX ix_stock_movements_work_order;
CREATE INDEX ix_stock_movements_work_order ON stock_movements (work_order_id, part_id) WHERE work_order_id IS NOT NULL;
CREATE INDEX ix_stock_movements_type_time ON stock_movements (type, occurred_at);

-- ---- Réservations (EF-33) ----
-- Une ligne par pièce et par OT ; quantity_consumed est un cache des sorties nettes de l'OT.
ALTER TABLE work_order_parts DROP CONSTRAINT ck_work_order_parts_cost;
ALTER TABLE work_order_parts DROP COLUMN unit_cost;
CREATE UNIQUE INDEX uq_work_order_parts ON work_order_parts (work_order_id, part_id) WHERE deleted_at IS NULL;

-- ---- Demandes d'achat (EF-32) ----
ALTER TABLE purchase_requests DROP CONSTRAINT ck_purchase_requests_status;
UPDATE purchase_requests SET status = 'SENT' WHERE status IN ('SUBMITTED', 'APPROVED', 'ORDERED');
ALTER TABLE purchase_requests ADD CONSTRAINT ck_purchase_requests_status
    CHECK (status IN ('DRAFT', 'SENT', 'RECEIVED', 'CANCELLED'));
ALTER TABLE purchase_requests RENAME COLUMN approved_by TO sent_by;
ALTER TABLE purchase_requests RENAME COLUMN approved_at TO sent_at;
ALTER TABLE purchase_requests
    ADD COLUMN unit_price         numeric(14, 4),
    ADD COLUMN received_by        uuid           REFERENCES users (id),
    ADD COLUMN received_at        timestamptz,
    ADD COLUMN received_quantity  numeric(12, 3),
    ADD COLUMN cancelled_at       timestamptz,
    ADD CONSTRAINT ck_purchase_requests_unit_price CHECK (unit_price IS NULL OR unit_price >= 0),
    ADD CONSTRAINT ck_purchase_requests_received CHECK (
        status <> 'RECEIVED' OR (received_at IS NOT NULL AND received_quantity > 0));
-- Une seule demande ouverte (brouillon ou envoyée) par pièce : l'alerte de seuil n'en crée pas une
-- seconde, même si deux sorties concurrentes franchissent le seuil.
CREATE UNIQUE INDEX uq_purchase_requests_open_part ON purchase_requests (part_id)
    WHERE status IN ('DRAFT', 'SENT') AND deleted_at IS NULL;

-- ---- Notifications ----
ALTER TABLE notifications DROP CONSTRAINT ck_notifications_type;
ALTER TABLE notifications ADD CONSTRAINT ck_notifications_type CHECK (type IN (
    'WORK_REQUEST_CREATED', 'WORK_REQUEST_REJECTED', 'WORK_ORDER_ASSIGNED',
    'PREVENTIVE_WORK_ORDER_GENERATED', 'ALERT_RAISED',
    'STOCK_BELOW_MINIMUM', 'WORK_ORDER_RESERVATION_TRANSFERRED'));
