-- V6__transfers.sql
-- Internal fund transfers with idempotency key and unique transfer reference.

CREATE TABLE IF NOT EXISTS transfers (
    id                      BIGSERIAL      PRIMARY KEY,
    transfer_reference      VARCHAR(40)    NOT NULL UNIQUE,
    customer_id             BIGINT         NOT NULL REFERENCES customer_profiles (id) ON DELETE RESTRICT,
    source_account_id       BIGINT         NOT NULL REFERENCES accounts (id) ON DELETE RESTRICT,
    destination_account_id  BIGINT         NOT NULL REFERENCES accounts (id) ON DELETE RESTRICT,
    beneficiary_id          BIGINT         NOT NULL REFERENCES beneficiaries (id) ON DELETE RESTRICT,
    amount                  NUMERIC(19, 4) NOT NULL CHECK (amount > 0),
    currency                VARCHAR(3)     NOT NULL,
    description             VARCHAR(255),
    status                  VARCHAR(20)    NOT NULL,
    idempotency_key         VARCHAR(100)   NOT NULL,
    request_hash            VARCHAR(64)    NOT NULL,
    created_at              TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_transfer_customer_idempotency UNIQUE (customer_id, idempotency_key)
);

CREATE INDEX IF NOT EXISTS idx_transfers_customer_created ON transfers (customer_id, created_at);
CREATE INDEX IF NOT EXISTS idx_transfers_source_created ON transfers (source_account_id, created_at);
