-- V7__ledger_and_audit.sql
-- Append-only double-entry ledger and security/business audit log.

CREATE TABLE IF NOT EXISTS ledger_entries (
    id                  BIGSERIAL      PRIMARY KEY,
    account_id          BIGINT         NOT NULL REFERENCES accounts (id) ON DELETE RESTRICT,
    transfer_reference  VARCHAR(40)    NOT NULL,
    entry_type          VARCHAR(10)    NOT NULL CHECK (entry_type IN ('DEBIT', 'CREDIT')),
    amount              NUMERIC(19, 4) NOT NULL CHECK (amount > 0),
    currency            VARCHAR(3)     NOT NULL,
    description         VARCHAR(255),
    created_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_ledger_entries_account_id ON ledger_entries (account_id);
CREATE INDEX IF NOT EXISTS idx_ledger_entries_transfer_ref ON ledger_entries (transfer_reference);

CREATE TABLE IF NOT EXISTS audit_logs (
    id              BIGSERIAL    PRIMARY KEY,
    actor           VARCHAR(180) NOT NULL,
    action          VARCHAR(80)  NOT NULL,
    entity_type     VARCHAR(60)  NOT NULL,
    entity_id       VARCHAR(60),
    outcome         VARCHAR(20)  NOT NULL,
    correlation_id  VARCHAR(64)  NOT NULL,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_audit_logs_actor ON audit_logs (actor);
CREATE INDEX IF NOT EXISTS idx_audit_logs_created_at ON audit_logs (created_at);
