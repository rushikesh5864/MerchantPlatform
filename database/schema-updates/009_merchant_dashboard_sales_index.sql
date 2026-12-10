-- Speeds up dashboard date-range aggregation without indexing unrelated ledger entries.
CREATE INDEX IF NOT EXISTS idx_merchant_wallet_transactions_dashboard_sales
    ON app.merchant_wallet_transactions (merchant_wallet_id, created_at)
    INCLUDE (amount)
    WHERE reference_type = 'CUSTOMER_MERCHANT_TRANSFER'
      AND transaction_type = 'CREDIT'
      AND status = 'SUCCESS';
