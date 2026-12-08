-- Existing ledger entries are completed operations; mark them successful while allowing
-- all newly persisted customer-wallet and merchant-wallet transactions to record that state.
ALTER TABLE app.customer_wallet_transactions
    ADD COLUMN IF NOT EXISTS status character varying(30) NOT NULL DEFAULT 'SUCCESS';

ALTER TABLE app.merchant_wallet_transactions
    ADD COLUMN IF NOT EXISTS status character varying(30) NOT NULL DEFAULT 'SUCCESS';
