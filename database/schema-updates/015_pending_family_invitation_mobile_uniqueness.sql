-- Prevent duplicate pending invitations for a phone number, including before registration.
BEGIN;

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
          FROM app.customer_family_invitations
         WHERE status = 'PENDING'
         GROUP BY customer_family_id, mobile_number
        HAVING count(*) > 1
    ) THEN
        RAISE EXCEPTION
            'Duplicate pending family invitations exist; resolve them before applying update 015';
    END IF;
END
$$;

CREATE UNIQUE INDEX IF NOT EXISTS uq_family_invitations_pending_mobile
    ON app.customer_family_invitations (customer_family_id, mobile_number)
    WHERE status = 'PENDING';

COMMIT;
