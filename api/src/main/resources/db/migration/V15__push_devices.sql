-- V15 : notifications push de l'application mobile (phase 6, EF-45, ADR 0014).
-- Un appareil = un jeton FCM rattaché à l'utilisateur connecté sur le téléphone. Le jeton passe à un autre
-- utilisateur si celui-ci se connecte sur le même téléphone ; retiré à la déconnexion, à la déconnexion à
-- distance (revoke-sessions) ou quand FCM le déclare invalide.
CREATE TABLE push_devices (
    id            uuid PRIMARY KEY,
    user_id       uuid          NOT NULL REFERENCES users (id),
    token         varchar(512)  NOT NULL,
    platform      varchar(10)   NOT NULL,
    last_seen_at  timestamptz   NOT NULL,
    created_at    timestamptz   NOT NULL DEFAULT now(),
    updated_at    timestamptz   NOT NULL DEFAULT now(),
    version       bigint        NOT NULL DEFAULT 0,
    deleted_at    timestamptz,
    CONSTRAINT ck_push_devices_platform CHECK (platform IN ('ANDROID', 'IOS'))
);
CREATE UNIQUE INDEX uq_push_devices_token ON push_devices (token) WHERE deleted_at IS NULL;
CREATE INDEX ix_push_devices_user ON push_devices (user_id) WHERE deleted_at IS NULL;
