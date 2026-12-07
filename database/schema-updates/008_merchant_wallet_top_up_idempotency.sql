-- Store the same idempotency key on both actual top-up ledger entries.
ALTER TABLE app.merchant_wallet_transactions
    ADD COLUMN IF NOT EXISTS idempotency_key uuid;

CREATE UNIQUE INDEX IF NOT EXISTS uq_merchant_wallet_transactions_actor_idempotency
    ON app.merchant_wallet_transactions (performed_by_user_id, idempotency_key)
    WHERE idempotency_key IS NOT NULL;
