-- Keep a family from issuing multiple simultaneous invitations to the same registered customer.
BEGIN;

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
          FROM app.customer_family_invitations
         WHERE status = 'PENDING'
           AND invited_user_id IS NOT NULL
         GROUP BY customer_family_id, invited_user_id
        HAVING count(*) > 1
    ) THEN
        RAISE EXCEPTION
            'Duplicate pending family invitations exist; resolve them before applying update 014';
    END IF;
END
$$;

CREATE UNIQUE INDEX IF NOT EXISTS uq_family_invitations_pending_user
    ON app.customer_family_invitations (customer_family_id, invited_user_id)
    WHERE status = 'PENDING' AND invited_user_id IS NOT NULL;

COMMIT;
