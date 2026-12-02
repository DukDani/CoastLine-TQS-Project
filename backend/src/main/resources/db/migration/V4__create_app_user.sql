-- US1.1 (CL-39): platform accounts. "user" is reserved in PostgreSQL, hence app_user.
-- V3 is used by the hub table (CL-49).
-- Emails are stored trimmed and in lower case, so uniqueness ignores case.
-- Only a BCrypt hash of the password is stored, never the password itself.
CREATE TABLE app_user (
    id            BIGSERIAL PRIMARY KEY,
    email         VARCHAR(254)             NOT NULL UNIQUE CHECK (email = lower(email)),
    password_hash VARCHAR(100)             NOT NULL,
    birth_date    DATE                     NOT NULL,
    role          VARCHAR(32)              NOT NULL,
    created_at    TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);
