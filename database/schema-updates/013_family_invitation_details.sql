-- Preserve the invited relationship and requested wallet access until the recipient accepts.
BEGIN;

ALTER TABLE app.customer_family_invitations
    ADD COLUMN IF NOT EXISTS relationship character varying(50) NOT NULL DEFAULT 'family';

CREATE TABLE IF NOT EXISTS app.customer_family_invitation_wallet_permissions (
    invitation_id bigint NOT NULL,
    wallet_account_id bigint NOT NULL,
    CONSTRAINT customer_family_invitation_wallet_permissions_pkey
        PRIMARY KEY (invitation_id, wallet_account_id),
    CONSTRAINT family_invitation_wallet_permissions_invitation_fkey
        FOREIGN KEY (invitation_id)
        REFERENCES app.customer_family_invitations(id) ON DELETE CASCADE,
    CONSTRAINT family_invitation_wallet_permissions_account_fkey
        FOREIGN KEY (wallet_account_id)
        REFERENCES app.customer_wallet_accounts(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_family_invitation_wallet_permissions_invitation
    ON app.customer_family_invitation_wallet_permissions (invitation_id);

COMMIT;
