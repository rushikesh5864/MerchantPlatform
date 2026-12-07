-- Store the transaction kind, paired transaction number, and promotional expiry
-- independently from the credit/debit ledger direction.
ALTER TABLE app.customer_wallet_transactions
    ALTER COLUMN transaction_type TYPE character varying(50),
    ADD COLUMN IF NOT EXISTS transaction_reference_number character varying(50),
    ADD COLUMN IF NOT EXISTS expires_at timestamp with time zone;

ALTER TABLE app.merchant_wallet_transactions
    ALTER COLUMN transaction_type TYPE character varying(50),
    ADD COLUMN IF NOT EXISTS transaction_reference_number character varying(50),
    ADD COLUMN IF NOT EXISTS expires_at timestamp with time zone;
