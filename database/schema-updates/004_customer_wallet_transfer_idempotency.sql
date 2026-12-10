-- Persist customer-scoped idempotency keys on customer-side ledger entries.
-- Existing transactions remain valid with a NULL key.
ALTER TABLE app.customer_wallet_transactions
    ADD COLUMN IF NOT EXISTS idempotency_key uuid;

CREATE UNIQUE INDEX IF NOT EXISTS uq_customer_wallet_transactions_actor_idempotency
    ON app.customer_wallet_transactions (performed_by_user_id, idempotency_key)
    WHERE idempotency_key IS NOT NULL;
