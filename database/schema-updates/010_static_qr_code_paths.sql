ALTER TABLE app.customers
    ADD COLUMN IF NOT EXISTS qr_code_path character varying(500);

ALTER TABLE app.merchants
    ADD COLUMN IF NOT EXISTS qr_code_path character varying(500);
