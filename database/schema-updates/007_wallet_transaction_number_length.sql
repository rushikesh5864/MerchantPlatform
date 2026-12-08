-- Timestamp and wallet owner IDs are part of top-up transaction numbers; keep
-- room for those values and a UUID uniqueness suffix.
ALTER TABLE app.customer_wallet_transactions
    ALTER COLUMN transaction_number TYPE character varying(100),
    ALTER COLUMN transaction_reference_number TYPE character varying(100);

ALTER TABLE app.merchant_wallet_transactions
    ALTER COLUMN transaction_number TYPE character varying(100),
    ALTER COLUMN transaction_reference_number TYPE character varying(100);
