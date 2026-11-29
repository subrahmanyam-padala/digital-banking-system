-- V4__bank_accounts.sql
-- Simulated bank accounts and opening-balance audit log.

CREATE TABLE IF NOT EXISTS accounts (
    id              BIGSERIAL      PRIMARY KEY,
    account_number  VARCHAR(20)    NOT NULL UNIQUE,
    customer_id     BIGINT         NOT NULL REFERENCES customer_profiles (id) ON DELETE RESTRICT,
    account_type    VARCHAR(20)    NOT NULL,
    currency        VARCHAR(3)     NOT NULL DEFAULT 'USD',
    balance         NUMERIC(19, 4) NOT NULL DEFAULT 0.0000 CHECK (balance >= 0),
    status          VARCHAR(20)    NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_accounts_customer_id ON accounts (customer_id);
CREATE INDEX IF NOT EXISTS idx_accounts_account_number ON accounts (account_number);

CREATE TABLE IF NOT EXISTS account_audit_logs (
    id              BIGSERIAL      PRIMARY KEY,
    account_id      BIGINT         NOT NULL REFERENCES accounts (id) ON DELETE CASCADE,
    event_type      VARCHAR(50)    NOT NULL,
    amount          NUMERIC(19, 4) NOT NULL,
    currency        VARCHAR(3)     NOT NULL,
    performed_by    VARCHAR(180)   NOT NULL,
    details         VARCHAR(255),
    created_at      TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_account_audit_logs_account_id ON account_audit_logs (account_id);
