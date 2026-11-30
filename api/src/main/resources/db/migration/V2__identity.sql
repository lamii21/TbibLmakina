-- V2 : organisation, sites, ateliers/lignes, utilisateurs, rôles, sessions.
-- Conventions (ADR 0002, 0003) : id uuid v7 fourni par l'application,
-- created_at / updated_at / version / deleted_at sur chaque entité.

CREATE TABLE organization (
    id          uuid PRIMARY KEY,
    name        varchar(200) NOT NULL,
    ice         varchar(15),
    currency    varchar(3)   NOT NULL DEFAULT 'MAD',
    timezone    varchar(64)  NOT NULL DEFAULT 'Africa/Casablanca',
    created_at  timestamptz  NOT NULL DEFAULT now(),
    updated_at  timestamptz  NOT NULL DEFAULT now(),
    version     bigint       NOT NULL DEFAULT 0,
    deleted_at  timestamptz
);
-- Une seule PME par installation.
CREATE UNIQUE INDEX uq_organization_single_row ON organization ((true)) WHERE deleted_at IS NULL;

CREATE TABLE sites (
    id          uuid PRIMARY KEY,
    code        varchar(32)  NOT NULL,
    name        varchar(150) NOT NULL,
    city        varchar(100),
    address     varchar(500),
    created_at  timestamptz  NOT NULL DEFAULT now(),
    updated_at  timestamptz  NOT NULL DEFAULT now(),
    version     bigint       NOT NULL DEFAULT 0,
    deleted_at  timestamptz
);
CREATE UNIQUE INDEX uq_sites_code ON sites (lower(code)) WHERE deleted_at IS NULL;

CREATE TABLE areas (
    id                         uuid PRIMARY KEY,
    site_id                    uuid         NOT NULL REFERENCES sites (id),
    parent_id                  uuid         REFERENCES areas (id),
    code                       varchar(32)  NOT NULL,
    name                       varchar(150) NOT NULL,
    type                       varchar(16)  NOT NULL,
    production_value_per_hour  numeric(12, 2),
    created_at                 timestamptz  NOT NULL DEFAULT now(),
    updated_at                 timestamptz  NOT NULL DEFAULT now(),
    version                    bigint       NOT NULL DEFAULT 0,
    deleted_at                 timestamptz,
    CONSTRAINT ck_areas_type CHECK (type IN ('WORKSHOP', 'LINE')),
    CONSTRAINT ck_areas_production_value CHECK (production_value_per_hour IS NULL OR production_value_per_hour >= 0),
    CONSTRAINT ck_areas_not_own_parent CHECK (parent_id IS NULL OR parent_id <> id)
);
CREATE UNIQUE INDEX uq_areas_site_code ON areas (site_id, lower(code)) WHERE deleted_at IS NULL;
CREATE INDEX ix_areas_site ON areas (site_id);
CREATE INDEX ix_areas_parent ON areas (parent_id);

CREATE TABLE roles (
    id          uuid PRIMARY KEY,
    code        varchar(32)  NOT NULL,
    label_fr    varchar(100) NOT NULL,
    label_ar    varchar(100) NOT NULL,
    created_at  timestamptz  NOT NULL DEFAULT now(),
    updated_at  timestamptz  NOT NULL DEFAULT now(),
    version     bigint       NOT NULL DEFAULT 0,
    deleted_at  timestamptz,
    CONSTRAINT ck_roles_code CHECK (code IN ('ADMIN', 'MAINTENANCE_MANAGER', 'TECHNICIAN', 'OPERATOR', 'STOREKEEPER', 'MANAGEMENT'))
);
CREATE UNIQUE INDEX uq_roles_code ON roles (code) WHERE deleted_at IS NULL;

CREATE TABLE users (
    id                     uuid PRIMARY KEY,
    email                  varchar(254) NOT NULL,
    password_hash          varchar(255) NOT NULL,
    first_name             varchar(100) NOT NULL,
    last_name              varchar(100) NOT NULL,
    phone                  varchar(30),
    preferred_language     varchar(2)   NOT NULL DEFAULT 'fr',
    site_id                uuid         REFERENCES sites (id),
    hourly_rate            numeric(12, 2),
    active                 boolean      NOT NULL DEFAULT true,
    failed_login_attempts  integer      NOT NULL DEFAULT 0,
    locked_until           timestamptz,
    last_login_at          timestamptz,
    created_at             timestamptz  NOT NULL DEFAULT now(),
    updated_at             timestamptz  NOT NULL DEFAULT now(),
    version                bigint       NOT NULL DEFAULT 0,
    deleted_at             timestamptz,
    CONSTRAINT ck_users_language CHECK (preferred_language IN ('fr', 'ar', 'en')),
    CONSTRAINT ck_users_hourly_rate CHECK (hourly_rate IS NULL OR hourly_rate >= 0),
    CONSTRAINT ck_users_failed_attempts CHECK (failed_login_attempts >= 0)
);
CREATE UNIQUE INDEX uq_users_email ON users (lower(email)) WHERE deleted_at IS NULL;
CREATE INDEX ix_users_site ON users (site_id);

-- Table de liaison : pas de champs communs (décision phase 1).
CREATE TABLE user_roles (
    user_id  uuid NOT NULL REFERENCES users (id),
    role_id  uuid NOT NULL REFERENCES roles (id),
    PRIMARY KEY (user_id, role_id)
);
CREATE INDEX ix_user_roles_role ON user_roles (role_id);

-- Refresh tokens : seul le hash SHA-256 est stocké. Rotation à chaque usage ;
-- la réutilisation d'un jeton déjà tourné révoque toute sa famille.
CREATE TABLE refresh_tokens (
    id              uuid PRIMARY KEY,
    user_id         uuid         NOT NULL REFERENCES users (id),
    token_hash      varchar(64)  NOT NULL,
    family_id       uuid         NOT NULL,
    client_type     varchar(10)  NOT NULL,
    expires_at      timestamptz  NOT NULL,
    revoked_at      timestamptz,
    revoked_reason  varchar(20),
    replaced_by_id  uuid         REFERENCES refresh_tokens (id),
    device_label    varchar(200),
    created_ip      varchar(45),
    created_at      timestamptz  NOT NULL DEFAULT now(),
    updated_at      timestamptz  NOT NULL DEFAULT now(),
    version         bigint       NOT NULL DEFAULT 0,
    deleted_at      timestamptz,
    CONSTRAINT ck_refresh_tokens_client CHECK (client_type IN ('WEB', 'MOBILE')),
    CONSTRAINT ck_refresh_tokens_reason CHECK (revoked_reason IS NULL OR revoked_reason IN ('ROTATED', 'LOGOUT', 'REUSE_DETECTED', 'ADMIN_REVOKED', 'USER_DISABLED'))
);
CREATE UNIQUE INDEX uq_refresh_tokens_hash ON refresh_tokens (token_hash);
CREATE INDEX ix_refresh_tokens_user ON refresh_tokens (user_id) WHERE revoked_at IS NULL;
CREATE INDEX ix_refresh_tokens_family ON refresh_tokens (family_id);

-- Données de référence : les 6 rôles (présents dans tous les environnements).
INSERT INTO roles (id, code, label_fr, label_ar) VALUES
    ('01936a00-0000-7000-8000-000000000001', 'ADMIN',               'Administrateur',          'مسؤول النظام'),
    ('01936a00-0000-7000-8000-000000000002', 'MAINTENANCE_MANAGER', 'Responsable maintenance', 'مسؤول الصيانة'),
    ('01936a00-0000-7000-8000-000000000003', 'TECHNICIAN',          'Technicien',              'تقني'),
    ('01936a00-0000-7000-8000-000000000004', 'OPERATOR',            'Opérateur de production', 'عامل الإنتاج'),
    ('01936a00-0000-7000-8000-000000000005', 'STOREKEEPER',         'Magasinier',              'أمين المخزن'),
    ('01936a00-0000-7000-8000-000000000006', 'MANAGEMENT',          'Direction',               'الإدارة');
