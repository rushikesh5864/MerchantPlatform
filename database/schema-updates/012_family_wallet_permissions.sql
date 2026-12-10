-- Store explicit, per-member grants for the family's existing owner wallet accounts.
BEGIN;

CREATE SEQUENCE IF NOT EXISTS app.customer_family_member_wallet_permissions_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

CREATE TABLE IF NOT EXISTS app.customer_family_member_wallet_permissions (
    id bigint NOT NULL DEFAULT nextval('app.customer_family_member_wallet_permissions_id_seq'::regclass),
    family_member_id bigint NOT NULL,
    wallet_account_id bigint NOT NULL,
    created_at timestamp with time zone NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT customer_family_member_wallet_permissions_pkey PRIMARY KEY (id),
    CONSTRAINT uq_family_member_wallet_permission UNIQUE (family_member_id, wallet_account_id),
    CONSTRAINT family_member_wallet_permissions_member_fkey
        FOREIGN KEY (family_member_id) REFERENCES app.customer_family_members(id) ON DELETE CASCADE,
    CONSTRAINT family_member_wallet_permissions_account_fkey
        FOREIGN KEY (wallet_account_id) REFERENCES app.customer_wallet_accounts(id) ON DELETE CASCADE
);

ALTER SEQUENCE app.customer_family_member_wallet_permissions_id_seq
    OWNED BY app.customer_family_member_wallet_permissions.id;

CREATE INDEX IF NOT EXISTS idx_family_member_wallet_permissions_member
    ON app.customer_family_member_wallet_permissions (family_member_id);

COMMIT;
