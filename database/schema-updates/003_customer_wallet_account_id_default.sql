-- Restore the customer-wallet ID default expected by the application's create-if-absent insert.
BEGIN;

ALTER TABLE app.customer_wallet_accounts
    ALTER COLUMN id SET DEFAULT nextval('app.wallet_merchant_accounts_id_seq'::regclass);

SELECT setval(
    'app.wallet_merchant_accounts_id_seq'::regclass,
    greatest(
        coalesce((SELECT max(id) FROM app.customer_wallet_accounts), 0),
        (SELECT last_value FROM app.wallet_merchant_accounts_id_seq)
    ),
    true
);

COMMIT;
