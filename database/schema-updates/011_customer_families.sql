-- Ensure every customer owns exactly one family while preserving existing family relationships.
BEGIN;

DO $$
BEGIN
    IF EXISTS (
        SELECT owner_user_id
          FROM app.customer_families
         GROUP BY owner_user_id
        HAVING count(*) > 1
    ) THEN
        RAISE EXCEPTION 'Duplicate customer family owners exist; resolve them before applying update 011';
    END IF;

    IF EXISTS (
        SELECT 1
          FROM app.customer_families family
          LEFT JOIN app.customers customer ON customer.user_id = family.owner_user_id
         WHERE customer.user_id IS NULL
    ) THEN
        RAISE EXCEPTION 'Customer family owners without customer profiles exist; resolve them before applying update 011';
    END IF;
END
$$;

INSERT INTO app.customer_families (name, owner_user_id, status)
SELECT left(COALESCE(NULLIF(btrim(customer.name), ''), 'Customer'), 135) || '''s Family',
       customer.user_id,
       'ACTIVE'
  FROM app.customers customer
 WHERE NOT EXISTS (
       SELECT 1
         FROM app.customer_families family
        WHERE family.owner_user_id = customer.user_id
 );

CREATE UNIQUE INDEX IF NOT EXISTS uq_customer_families_owner_user
    ON app.customer_families (owner_user_id);

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
          FROM pg_constraint
         WHERE conrelid = 'app.customer_families'::regclass
           AND conname = 'customer_families_owner_customer_fkey'
    ) THEN
        ALTER TABLE app.customer_families
            ADD CONSTRAINT customer_families_owner_customer_fkey
            FOREIGN KEY (owner_user_id) REFERENCES app.customers (user_id);
    END IF;
END
$$;

COMMIT;
