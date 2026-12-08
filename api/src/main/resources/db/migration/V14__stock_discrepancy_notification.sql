-- V14 : application mobile (phase 6, ADR 0014) — une sortie de pièce saisie hors ligne et refusée au retour
-- du réseau (409 INSUFFICIENT_STOCK) prévient les magasiniers d'un écart de stock à régulariser par inventaire.
ALTER TABLE notifications DROP CONSTRAINT ck_notifications_type;
ALTER TABLE notifications ADD CONSTRAINT ck_notifications_type CHECK (type IN (
    'WORK_REQUEST_CREATED', 'WORK_REQUEST_REJECTED', 'WORK_ORDER_ASSIGNED',
    'PREVENTIVE_WORK_ORDER_GENERATED', 'ALERT_RAISED',
    'STOCK_BELOW_MINIMUM', 'WORK_ORDER_RESERVATION_TRANSFERRED',
    'STOCK_DISCREPANCY'));
