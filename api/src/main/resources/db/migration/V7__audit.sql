-- V7 : journal d'audit, en ajout seul (pas de champs communs, décision phase 1).
-- prev_hash / hash : réservés au chaînage infalsifiable EI-09 (Could).

CREATE TABLE audit_log (
    id           uuid PRIMARY KEY,
    entity_type  varchar(50)  NOT NULL,
    entity_id    uuid,
    action       varchar(20)  NOT NULL,
    actor_id     uuid         REFERENCES users (id),
    occurred_at  timestamptz  NOT NULL,
    changes      jsonb,
    ip_address   varchar(45),
    prev_hash    varchar(64),
    hash         varchar(64),
    CONSTRAINT ck_audit_log_action CHECK (action IN (
        'CREATE', 'UPDATE', 'DELETE', 'STATUS_CHANGE', 'LOGIN', 'LOGIN_FAILED', 'LOGOUT', 'SESSIONS_REVOKED'))
);
CREATE INDEX ix_audit_log_entity ON audit_log (entity_type, entity_id, occurred_at);
CREATE INDEX ix_audit_log_actor ON audit_log (actor_id, occurred_at);
CREATE INDEX ix_audit_log_time ON audit_log (occurred_at);

-- Immuabilité garantie par la base, pas seulement par l'application.
CREATE FUNCTION audit_log_immutable() RETURNS trigger
    LANGUAGE plpgsql AS
$$
BEGIN
    RAISE EXCEPTION 'audit_log is append-only (% refused)', TG_OP;
END;
$$;

CREATE TRIGGER trg_audit_log_immutable
    BEFORE UPDATE OR DELETE ON audit_log
    FOR EACH ROW EXECUTE FUNCTION audit_log_immutable();
