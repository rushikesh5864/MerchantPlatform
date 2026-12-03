-- =====================================================================================
-- Merchant Platform MVP — reference data: merchant categories.
--
-- INSERT-only and idempotent: safe to run more than once. Creates, alters or drops no object.
-- Edit the list to match the categories you launch with; codes are what clients send.
--
--   psql -d merchant_platform -v ON_ERROR_STOP=1 -f database/seed/002_merchant_categories.sql
-- =====================================================================================

BEGIN;

INSERT INTO app.merchant_categories (code, name, description, status) VALUES
    ('SALON',      'Salon and beauty',   'Hair, beauty and grooming services',  'ACTIVE'),
    ('SPA',        'Spa and wellness',   'Spa, massage and wellness services',  'ACTIVE'),
    ('CAR_WASH',   'Car wash',           'Vehicle washing and detailing',       'ACTIVE'),
    ('LAUNDRY',    'Laundry',            'Laundry and dry cleaning',            'ACTIVE'),
    ('FITNESS',    'Fitness',            'Gyms, studios and trainers',          'ACTIVE'),
    ('RESTAURANT', 'Restaurant and cafe','Restaurants, cafes and food outlets', 'ACTIVE'),
    ('GROCERY',    'Grocery',            'Grocery and daily needs stores',      'ACTIVE'),
    ('CLINIC',     'Clinic',             'Clinics and healthcare services',     'ACTIVE'),
    ('OTHER',      'Other',              'Any other business',                  'ACTIVE')
ON CONFLICT (code) DO NOTHING;

COMMIT;
