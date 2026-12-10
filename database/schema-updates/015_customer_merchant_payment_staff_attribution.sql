-- Store the selected active merchant staff membership on both sides of customer-to-merchant transfers.
BEGIN;

ALTER TABLE app.customer_wallet_transactions
    ADD COLUMN IF NOT EXISTS staff_id bigint
        REFERENCES app.merchant_staff(id);

ALTER TABLE app.merchant_wallet_transactions
    ADD COLUMN IF NOT EXISTS staff_id bigint
        REFERENCES app.merchant_staff(id);

COMMIT;
