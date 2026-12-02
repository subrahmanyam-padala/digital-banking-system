-- V9__risk_and_notifications.sql
-- Demo risk flags for admin review and in-app customer notifications.

CREATE TABLE IF NOT EXISTS risk_flags (
    id                  BIGSERIAL    PRIMARY KEY,
    transfer_reference  VARCHAR(40)  NOT NULL,
    customer_id         BIGINT       NOT NULL REFERENCES customer_profiles (id) ON DELETE CASCADE,
    rule_name           VARCHAR(80)  NOT NULL,
    reason              VARCHAR(255) NOT NULL,
    status              VARCHAR(20)  NOT NULL DEFAULT 'OPEN',
    reviewed_by         VARCHAR(180),
    reviewed_at         TIMESTAMPTZ,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_risk_flags_status ON risk_flags (status);

CREATE TABLE IF NOT EXISTS notifications (
    id          BIGSERIAL    PRIMARY KEY,
    user_id     BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    title       VARCHAR(120) NOT NULL,
    message     VARCHAR(255) NOT NULL,
    read        BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_notifications_user_created ON notifications (user_id, created_at DESC);
