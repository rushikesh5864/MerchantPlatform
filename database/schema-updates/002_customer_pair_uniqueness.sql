-- The create-if-absent wallet and association inserts require these pairwise unique indexes.
-- Abort with an actionable message rather than silently deleting existing pair records.
BEGIN;

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
          FROM app.customer_wallet_accounts
         GROUP BY customer_id, merchant_id
        HAVING count(*) > 1
    ) THEN
        RAISE EXCEPTION 'Duplicate customer_wallet_accounts pairs exist; resolve them before applying update 002';
    END IF;

    IF EXISTS (
        SELECT 1
          FROM app.customer_merchant_customers
         GROUP BY merchant_id, user_id
        HAVING count(*) > 1
    ) THEN
        RAISE EXCEPTION 'Duplicate customer_merchant_customers pairs exist; resolve them before applying update 002';
    END IF;
END
$$;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
          FROM pg_index i
         WHERE i.indrelid = 'app.customer_wallet_accounts'::regclass
           AND i.indisunique
           AND i.indisvalid
           AND i.indpred IS NULL
           AND i.indexprs IS NULL
           AND i.indnkeyatts = 2
           AND i.indkey::smallint[] = ARRAY[
                   (SELECT attnum FROM pg_attribute
                     WHERE attrelid = 'app.customer_wallet_accounts'::regclass AND attname = 'customer_id'),
                   (SELECT attnum FROM pg_attribute
                     WHERE attrelid = 'app.customer_wallet_accounts'::regclass AND attname = 'merchant_id')
               ]::smallint[]
    ) THEN
        CREATE UNIQUE INDEX uq_customer_wallet_accounts_customer_merchant
            ON app.customer_wallet_accounts (customer_id, merchant_id);
    END IF;

    IF NOT EXISTS (
        SELECT 1
          FROM pg_index i
         WHERE i.indrelid = 'app.customer_merchant_customers'::regclass
           AND i.indisunique
           AND i.indisvalid
           AND i.indpred IS NULL
           AND i.indexprs IS NULL
           AND i.indnkeyatts = 2
           AND i.indkey::smallint[] = ARRAY[
                   (SELECT attnum FROM pg_attribute
                     WHERE attrelid = 'app.customer_merchant_customers'::regclass AND attname = 'merchant_id'),
                   (SELECT attnum FROM pg_attribute
                     WHERE attrelid = 'app.customer_merchant_customers'::regclass AND attname = 'user_id')
               ]::smallint[]
    ) THEN
        CREATE UNIQUE INDEX uq_customer_merchant_customers_merchant_user
            ON app.customer_merchant_customers (merchant_id, user_id);
    END IF;
END
$$;

COMMIT;
