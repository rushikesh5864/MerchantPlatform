-- Add merchant wallet snapshots for new customer-wallet top-up credits.
-- Existing ledger rows remain valid with NULL snapshots; new application writes include both values.
BEGIN;

ALTER TABLE app.merchant_wallet_transactions
    ADD COLUMN balance_before numeric(19,4),
    ADD COLUMN balance_after numeric(19,4),
    ADD CONSTRAINT merchant_wallet_transactions_balance_before_check
        CHECK (balance_before IS NULL OR balance_before >= 0),
    ADD CONSTRAINT merchant_wallet_transactions_balance_after_check
        CHECK (balance_after IS NULL OR balance_after >= 0);

COMMIT;
