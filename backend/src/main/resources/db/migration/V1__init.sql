-- V1__init.sql
-- Initial baseline migration for BankCore.
-- Domain tables (users, accounts, transactions) will be added in subsequent milestones.

CREATE TABLE IF NOT EXISTS system_metadata (
    id          BIGSERIAL PRIMARY KEY,
    key_name    VARCHAR(100) NOT NULL UNIQUE,
    key_value   VARCHAR(255) NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

INSERT INTO system_metadata (key_name, key_value)
VALUES ('schema_version', '1.0.0')
ON CONFLICT (key_name) DO NOTHING;
