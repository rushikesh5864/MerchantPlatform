-- =====================================================================================
-- Merchant Platform MVP — reference data: roles and permissions.
--
-- INSERT-only and idempotent: safe to run more than once. Creates, alters or drops no
-- database object. Run once per database, before starting the application:
--
--   psql -d merchant_platform -v ON_ERROR_STOP=1 -f database/seed/001_identity_roles_permissions.sql
--
-- Global roles (granted through identity_user_roles): PLATFORM_ADMIN, CUSTOMER, MERCHANT_STAFF.
-- Merchant roles (recorded per merchant in merchant_staff.role from Phase 3):
--   MERCHANT_OWNER, MERCHANT_MANAGER, MERCHANT_CASHIER.
-- =====================================================================================

BEGIN;

INSERT INTO app.identity_roles (code, name, description, status) VALUES
    ('PLATFORM_ADMIN',   'Platform administrator', 'Approves merchants and manages platform reference data', 'ACTIVE'),
    ('CUSTOMER',         'Customer',               'Registered customer',                                     'ACTIVE'),
    ('MERCHANT_STAFF',   'Merchant user',          'Marker role for merchant owners and staff',               'ACTIVE'),
    ('MERCHANT_OWNER',   'Merchant owner',         'Full control of one merchant (per merchant)',             'ACTIVE'),
    ('MERCHANT_MANAGER', 'Merchant manager',       'Manages customers, credits and reports (per merchant)',   'ACTIVE'),
    ('MERCHANT_CASHIER', 'Merchant cashier',       'Credits wallets and sees own collections (per merchant)', 'ACTIVE')
ON CONFLICT (code) DO NOTHING;

INSERT INTO app.identity_permissions (code, name, description, module, status) VALUES
    ('MERCHANT_APPROVE',        'Approve merchants',          'Approve or suspend merchant accounts',       'MERCHANT', 'ACTIVE'),
    ('CATEGORY_MANAGE',         'Manage categories',          'Create and update merchant categories',      'MERCHANT', 'ACTIVE'),
    ('FAMILY_MANAGE',           'Manage own families',        'Create families and manage invitations',     'FAMILY',   'ACTIVE'),
    ('WALLET_VIEW_OWN',         'View own wallets',           'View own wallet balances and history',       'WALLET',   'ACTIVE'),
    ('WALLET_PAY',              'Pay from own wallet',        'Pay a merchant from an own wallet',          'WALLET',   'ACTIVE'),
    ('MERCHANT_PROFILE_MANAGE', 'Manage merchant profile',    'Profile, addresses and business hours',      'MERCHANT', 'ACTIVE'),
    ('STAFF_MANAGE',            'Manage staff',               'Add staff and change their role or status',  'MERCHANT', 'ACTIVE'),
    ('CUSTOMER_VIEW',           'View customers',             'List and search the merchant''s customers',  'CUSTOMER', 'ACTIVE'),
    ('CUSTOMER_MANAGE',         'Manage customers',           'Associate customers and change their status','CUSTOMER', 'ACTIVE'),
    ('WALLET_CREDIT',           'Credit customer wallets',    'Record CASH/UPI collections as credits',     'WALLET',   'ACTIVE'),
    ('TXN_VIEW_ALL',            'View all transactions',      'All wallet transactions of the merchant',    'WALLET',   'ACTIVE'),
    ('COLLECTION_VIEW_OWN',     'View own collections',       'Payments received by the staff member',      'PAYMENT',  'ACTIVE'),
    ('COLLECTION_VIEW_ALL',     'View all collections',       'Collections of every staff member',          'PAYMENT',  'ACTIVE'),
    ('QR_MANAGE',               'Manage QR codes',            'Create, activate and deactivate QR codes',   'QR',       'ACTIVE')
ON CONFLICT (code) DO NOTHING;

INSERT INTO app.identity_role_permissions (role_id, permission_id)
SELECT r.id, p.id
  FROM (VALUES
        ('PLATFORM_ADMIN',   'MERCHANT_APPROVE'),
        ('PLATFORM_ADMIN',   'CATEGORY_MANAGE'),
        ('CUSTOMER',         'FAMILY_MANAGE'),
        ('CUSTOMER',         'WALLET_VIEW_OWN'),
        ('CUSTOMER',         'WALLET_PAY'),
        ('MERCHANT_OWNER',   'MERCHANT_PROFILE_MANAGE'),
        ('MERCHANT_OWNER',   'STAFF_MANAGE'),
        ('MERCHANT_OWNER',   'CUSTOMER_VIEW'),
        ('MERCHANT_OWNER',   'CUSTOMER_MANAGE'),
        ('MERCHANT_OWNER',   'WALLET_CREDIT'),
        ('MERCHANT_OWNER',   'TXN_VIEW_ALL'),
        ('MERCHANT_OWNER',   'COLLECTION_VIEW_OWN'),
        ('MERCHANT_OWNER',   'COLLECTION_VIEW_ALL'),
        ('MERCHANT_OWNER',   'QR_MANAGE'),
        ('MERCHANT_MANAGER', 'CUSTOMER_VIEW'),
        ('MERCHANT_MANAGER', 'CUSTOMER_MANAGE'),
        ('MERCHANT_MANAGER', 'WALLET_CREDIT'),
        ('MERCHANT_MANAGER', 'TXN_VIEW_ALL'),
        ('MERCHANT_MANAGER', 'COLLECTION_VIEW_OWN'),
        ('MERCHANT_MANAGER', 'COLLECTION_VIEW_ALL'),
        ('MERCHANT_CASHIER', 'CUSTOMER_VIEW'),
        ('MERCHANT_CASHIER', 'WALLET_CREDIT'),
        ('MERCHANT_CASHIER', 'COLLECTION_VIEW_OWN')
       ) AS m(role_code, permission_code)
  JOIN app.identity_roles r ON r.code = m.role_code
  JOIN app.identity_permissions p ON p.code = m.permission_code
ON CONFLICT (role_id, permission_id) DO NOTHING;

COMMIT;
