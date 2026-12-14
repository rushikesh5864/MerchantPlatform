-- Table: app.merchant_business_hours

-- DROP TABLE IF EXISTS app.merchant_business_hours;

CREATE TABLE IF NOT EXISTS app.merchant_business_hours
(
    id bigserial NOT NULL,
    merchant_id bigint NOT NULL,
    day_of_week smallint NOT NULL,
    open_time time without time zone,
    close_time time without time zone,
    is_closed boolean NOT NULL DEFAULT false,
    created_by text COLLATE pg_catalog."default",
    updated_by text COLLATE pg_catalog."default",
    created_at timestamp with time zone,
    updated_at timestamp with time zone,
    CONSTRAINT merchant_business_hours_pkey PRIMARY KEY (id),
    CONSTRAINT merchant_business_hours_merchant_id_fkey FOREIGN KEY (merchant_id)
        REFERENCES app.merchants (id) MATCH SIMPLE
        ON UPDATE NO ACTION
        ON DELETE NO ACTION,
    CONSTRAINT merchant_business_hours_day_of_week_check CHECK (day_of_week >= 0 AND day_of_week <= 6)
)

TABLESPACE pg_default;

ALTER TABLE IF EXISTS app.merchant_business_hours
    OWNER to postgres;

ALTER TABLE IF EXISTS app.merchant_business_hours
    ALTER COLUMN id
    SET (pg_attver=45966944);

ALTER TABLE IF EXISTS app.merchant_business_hours
    ALTER COLUMN merchant_id
    SET (pg_attver=45966944);

ALTER TABLE IF EXISTS app.merchant_business_hours
    ALTER COLUMN day_of_week
    SET (pg_attver=45966944);

ALTER TABLE IF EXISTS app.merchant_business_hours
    ALTER COLUMN open_time
    SET (pg_attver=45966944);

ALTER TABLE IF EXISTS app.merchant_business_hours
    ALTER COLUMN close_time
    SET (pg_attver=45966944);

ALTER TABLE IF EXISTS app.merchant_business_hours
    ALTER COLUMN is_closed
    SET (pg_attver=45966944);

ALTER TABLE IF EXISTS app.merchant_business_hours
    ALTER COLUMN created_by
    SET (pg_attver=66444552);

ALTER TABLE IF EXISTS app.merchant_business_hours
    ALTER COLUMN updated_by
    SET (pg_attver=66526568);

ALTER TABLE IF EXISTS app.merchant_business_hours
    ALTER COLUMN created_at
    SET (pg_attver=66571712);

ALTER TABLE IF EXISTS app.merchant_business_hours
    ALTER COLUMN updated_at
    SET (pg_attver=66580432);
-- Index: idx_business_hours_merchant

-- DROP INDEX IF EXISTS app.idx_business_hours_merchant;

CREATE INDEX IF NOT EXISTS idx_business_hours_merchant
    ON app.merchant_business_hours USING btree
    (merchant_id ASC NULLS LAST)
;
-- Index: idx_merchant_business_hours_merchant

-- DROP INDEX IF EXISTS app.idx_merchant_business_hours_merchant;

CREATE INDEX IF NOT EXISTS idx_merchant_business_hours_merchant
    ON app.merchant_business_hours USING btree
    (merchant_id ASC NULLS LAST)
;