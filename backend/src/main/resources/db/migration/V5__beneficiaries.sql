-- V5__beneficiaries.sql
-- Beneficiaries linked to customer profiles and destination BankCore accounts.

CREATE TABLE IF NOT EXISTS beneficiaries (
    id                      BIGSERIAL    PRIMARY KEY,
    customer_id             BIGINT       NOT NULL REFERENCES customer_profiles (id) ON DELETE CASCADE,
    destination_account_id  BIGINT       NOT NULL REFERENCES accounts (id) ON DELETE RESTRICT,
    nickname                VARCHAR(80)  NOT NULL,
    status                  VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    created_at              TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_customer_destination UNIQUE (customer_id, destination_account_id)
);

CREATE INDEX IF NOT EXISTS idx_beneficiaries_customer_id ON beneficiaries (customer_id);
