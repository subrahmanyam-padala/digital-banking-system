-- V8__transfer_history_indexes.sql
-- Composite index on destination_account_id + created_at for incoming transfer queries.

CREATE INDEX IF NOT EXISTS idx_transfers_dest_created ON transfers (destination_account_id, created_at);
CREATE INDEX IF NOT EXISTS idx_transfers_status ON transfers (status);
