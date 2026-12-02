-- V9 : connexion des opérateurs au portail par matricule + PIN (phase 3, EF-10, ADR 0008).

-- Matricule : facultatif, unique parmi les comptes actifs. PIN : 4 chiffres hachés en Argon2id,
-- jamais lisibles. Le verrouillage du PIN est distinct de celui du mot de passe : un compte
-- multi-rôles verrouillé côté PIN garde sa connexion par e-mail.
ALTER TABLE users
    ADD COLUMN employee_number      varchar(32),
    ADD COLUMN pin_hash             varchar(255),
    ADD COLUMN pin_updated_at       timestamptz,
    ADD COLUMN pin_failed_attempts  integer NOT NULL DEFAULT 0,
    ADD COLUMN pin_locked_until     timestamptz,
    ADD CONSTRAINT ck_users_pin_failed_attempts CHECK (pin_failed_attempts >= 0),
    ADD CONSTRAINT ck_users_pin_requires_employee_number CHECK (pin_hash IS NULL OR employee_number IS NOT NULL);

CREATE UNIQUE INDEX uq_users_employee_number ON users (lower(employee_number))
    WHERE employee_number IS NOT NULL AND deleted_at IS NULL;

-- Méthode d'authentification d'origine d'une famille de refresh tokens : un refresh issu
-- d'une connexion par PIN ne produit que des access tokens limités au rôle OPERATOR.
ALTER TABLE refresh_tokens
    ADD COLUMN auth_method varchar(10) NOT NULL DEFAULT 'PASSWORD',
    ADD CONSTRAINT ck_refresh_tokens_auth_method CHECK (auth_method IN ('PASSWORD', 'PIN'));
