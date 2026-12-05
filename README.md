# Merchant Platform MVP — Backend

Spring Boot 4.2.0 · Java 17+ · PostgreSQL (frozen schema `app`) · Maven

**Status: project setup and the complete authentication system (customers, merchant owners, staff) implemented.**
Customer–merchant association, families and wallets follow in later phases.

## Quick start on Windows (Java 17, local PostgreSQL, no Docker)

Run these from the project folder in PowerShell. If scripts are blocked, run once:
`Set-ExecutionPolicy -Scope CurrentUser RemoteSigned`.

```powershell
# 1. Build and run ALL tests (unit + integration). Creates/refreshes the database merchant_platform_test.
.\scripts\test.ps1 -PgPassword <your-postgres-password>

# 2. Start the application on http://localhost:8080 (prepares merchant_platform if needed)
.\scripts\run-local.ps1 -PgPassword <your-postgres-password> -SetupDatabase -AdminMobile 9000000001 -AdminPassword Admin12345

# 3. In a second PowerShell window: end-to-end check of customer, merchant and staff flows
.\scripts\smoke-test.ps1 -AdminMobile 9000000001 -AdminPassword Admin12345
```

- `test.ps1 -UnitOnly` runs only the unit tests (no database).
- Without `-PgPassword` the scripts use `PGPASSWORD` or ask for it once.
- `setup-database.ps1` never drops a database unless it ends in `_test` (or `-Force` is given), and never
  reloads an existing `app` schema.
- Manual testing: open `http://localhost:8080/swagger-ui.html`, call `/api/v1/auth/otp/request` (the OTP is in
  `devOtp`), register, copy `accessToken` into **Authorize**.
- Test reports: `target\surefire-reports` (unit) and `target\failsafe-reports` (integration).

## Prerequisites

| Tool | Version |
| --- | --- |
| JDK | 17 or newer |
| Maven | 3.9+ |
| PostgreSQL | 18 (the schema dump was taken from 18.7) |
| Docker | Not needed: integration tests can use your local PostgreSQL |

## Database setup

The schema is frozen. The application **never** creates or alters database objects:

- `spring.jpa.hibernate.ddl-auto=validate` — Hibernate only checks mappings.
- `spring.sql.init.mode=never` — no `schema.sql` / `data.sql` at startup.
- No Flyway or Liquibase.

1. Load the schema with `psql` (the dump contains psql-only `\restrict` lines):

   ```bash
   createdb merchant_platform
   psql -d merchant_platform -v ON_ERROR_STOP=1 -f merchant_platform_mvp_frozen_schema.sql
   ```

2. Load the reference data. INSERT-only and safe to re-run:

   ```bash
   psql -d merchant_platform -v ON_ERROR_STOP=1 -f database/seed/001_identity_roles_permissions.sql
   psql -d merchant_platform -v ON_ERROR_STOP=1 -f database/seed/002_merchant_categories.sql
   ```

   The application refuses to start if the roles are missing. Edit `002` to the categories you launch with.

3. Optional — first platform administrator: set `ADMIN_BOOTSTRAP_MOBILE` and `ADMIN_BOOTSTRAP_PASSWORD`
   for one start; the admin is created only if none exists. Remove the variables afterwards.

## Configuration (environment variables)

| Variable | Required | Default | Purpose |
| --- | --- | --- | --- |
| `DB_URL` | No | `jdbc:postgresql://localhost:5432/merchant_platform` | JDBC URL |
| `DB_USERNAME` | No | `postgres` | Database user |
| `DB_PASSWORD` | No | `1111` (local dev) | Database password |
| `DB_POOL_SIZE` | No | `10` | Hikari maximum pool size |
| `SERVER_PORT` | No | `8080` | HTTP port |
| `JWT_SECRET` | Prod: **yes** | dev key in yml | Base64, ≥ 32 bytes (`openssl rand -base64 48`) |
| `JWT_EXPIRATION` | No | `PT30M` | Access-token lifetime |
| `OTP_PEPPER` | Prod: **yes** | dev key in yml | Base64, ≥ 32 bytes; HMAC key for stored OTPs |
| `OTP_DELIVERY` | No | `DEV_RESPONSE` | `DEV_RESPONSE` returns OTPs in API responses — development only |
| `MERCHANT_AUTO_APPROVE` | No | `true` | `true`: new merchants are ACTIVE at once (wallet opened). `false`: PENDING until an admin approves |
| `OTP_FIXED_CODE` | No | `1234` | Development only: every OTP is this code (4-8 digits). Needs `DEV_RESPONSE`. Empty = random codes |
| `CORS_ALLOWED_ORIGINS` | No | empty | Comma-separated browser origins |
| `ADMIN_BOOTSTRAP_MOBILE` / `_PASSWORD` / `_NAME` | No | `9000000001` / `Admin12345` | First admin, created only if none exists |

`application.yml` holds a local-development default for every value, so the app runs as-is (also straight from
IntelliJ). **For any shared or production deployment override `DB_PASSWORD`, `JWT_SECRET`, `OTP_PEPPER`,
`OTP_DELIVERY=DISABLED`, `OTP_FIXED_CODE=` (empty) and the admin bootstrap values.** See `.env.example`.

> **OTP delivery:** no SMS provider has been chosen yet. The development default `DEV_RESPONSE` with
> `OTP_FIXED_CODE=1234` makes every OTP `1234`. With `OTP_DELIVERY=DISABLED` registration and password reset
> cannot be completed until an SMS channel is added.

## Build, test and run

```bash
mvn clean verify          # compile, unit tests (*Test), PostgreSQL integration tests (*IT)
mvn spring-boot:run
```

Windows PowerShell:

```powershell
$env:DB_USERNAME="postgres"; $env:DB_PASSWORD="<password>"
$env:JWT_SECRET="<base64>"; $env:OTP_PEPPER="<base64>"; $env:OTP_DELIVERY="DEV_RESPONSE"
mvn spring-boot:run
```

- Health: `GET http://localhost:8080/actuator/health`
- Swagger UI: `http://localhost:8080/swagger-ui.html` (use **Authorize** with the access token)
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`

## Authentication API

One login account per mobile number. The same person can be a customer, a merchant owner and staff at
other merchants; the login response lists their roles and merchant memberships so the client opens the
right app. Portal-specific logins refuse accounts without that access (403).

### Part 1 — Customers

| Method | Path | Auth | Purpose |
| --- | --- | --- | --- |
| POST | `/api/v1/auth/otp/request` | Public | OTP: `REGISTER`, `RESET_PASSWORD` (5/hour/number) |
| POST | `/api/v1/auth/register/customer` | Public | Register with mobile + OTP + password → token (201) |
| POST | `/api/v1/auth/login/customer` | Public | Customer app login (needs CUSTOMER role) |
| POST | `/api/v1/auth/login` | Public | Generic login (any active account) |
| POST | `/api/v1/auth/password/reset` | Public | Reset password with OTP |
| POST | `/api/v1/auth/logout` | Bearer | Audited; client discards the token |
| GET / PATCH | `/api/v1/me` | Bearer | Own profile, roles, customer code, merchant memberships |
| PUT | `/api/v1/me/password` | Bearer | Change password |

### Part 2 — Merchant owners

| Method | Path | Auth | Purpose |
| --- | --- | --- | --- |
| GET | `/api/v1/merchant-categories` | Public | Category codes for registration |
| POST | `/api/v1/auth/register/merchant` | Public | New owner (OTP `REGISTER`) + business (+ optional address) → token; creates wallet and merchant QR code; merchant `PENDING` |
| POST | `/api/v1/me/merchants` | Bearer | Existing user (e.g. a customer) registers a business; `PENDING` |
| POST | `/api/v1/auth/login/merchant` | Public | Owner portal login (works while `PENDING`, to see status) |
| GET | `/api/v1/merchants/{merchantId}` | Bearer, member | Merchant details; non-members get 404 |
| GET | `/api/v1/admin/merchants?status=PENDING` | `MERCHANT_APPROVE` | Review queue |
| PATCH | `/api/v1/admin/merchants/{merchantId}/status` | `MERCHANT_APPROVE` | `ACTIVE` (approve/reactivate), `REJECTED`, `SUSPENDED`; activation ensures `merchant_wallets` exists |

Both registration routes create an active INR wallet and a merchant QR-code record in the same transaction. The QR
record stores the merchant code as its scannable payload; the schema stores this as text, not a rendered image.

Lifecycle: `PENDING → ACTIVE | REJECTED`, `ACTIVE ⇄ SUSPENDED`. `REJECTED` is final.

### Part 3 — Staff

| Method | Path | Auth | Purpose |
| --- | --- | --- | --- |
| POST | `/api/v1/merchants/{merchantId}/staff` | Owner (`STAFF_MANAGE`), merchant `ACTIVE` | Create active staff login with mobile + four-digit PIN; role defaults to `MERCHANT_CASHIER` |
| GET | `/api/v1/merchants/{merchantId}/staff[?status=]` | Owner | Paged staff list with membership and account status |
| GET / PATCH | `/api/v1/merchants/{merchantId}/staff/{staffId}` | Owner | Change role or remove access (`INACTIVE`) |
| GET | `/api/v1/me/staff-memberships` | Bearer | My memberships and pending invitations |
| POST | `/api/v1/me/staff-memberships/{id}/accept` · `/decline` | Bearer | Existing account accepts/declines an invitation |
| POST | `/api/v1/auth/login/staff` | Public | Staff app login with `mobileNumber` + `pin` (also accepts `password` for existing accounts) |

Staff onboarding:

- **New number:** the owner supplies staff details and a four-digit PIN. The API creates an `ACTIVE`
  `identity_users` account and `merchant_staff` membership in one transaction. The PIN is BCrypt-hashed in
  `identity_users.password_hash` and is never returned; staff can log in immediately.
- **Existing account** (e.g. a customer): the API does not replace that account's credentials. The membership
  stays `PENDING` until the account owner accepts the invitation; their existing password remains unchanged.
- Example request (role is optional and defaults to `MERCHANT_CASHIER`):

  ```json
  {
    "firstName": "Rahul",
    "lastName": "Patil",
    "mobileNumber": "9876543210",
    "email": "rahul@example.com",
    "pin": "1234"
  }
  ```
- **Removal:** `PATCH … {"status":"INACTIVE"}` takes effect on the next request, even with a valid token.
  Rows are kept (never deleted) so collections stay attributable. To restore access, add the person again.
- Roles: owner = all merchant permissions; manager = customers, credits, all transactions/collections;
  cashier = view customers, credit wallets, own collections. Only the owner manages staff.

## Security design

- **Passwords:** BCrypt (cost 12); 8–64 characters with a letter and a digit. Never logged or returned.
- **OTP:** 6 digits, valid 5 minutes, 5 attempts, stored as HMAC-SHA256 bound to purpose and mobile number.
- **Mobile numbers:** normalised to E.164; 10-digit numbers get `+91` (`app.phone.default-country-code`).
- **JWT:** HS256, 30-minute lifetime, claims are ids only (`sub`, `user_type`, `iss`, `iat`, `exp`, `jti`).
  Status, roles and permissions are re-read from the database on every request, so deactivating a user
  blocks their existing tokens immediately. Server-side revocation of an individual token is not possible
  (no token table in the frozen schema).
- **Login protection:** 5 failures in 15 minutes per number → 429 (in memory, per instance). Wrong password
  and unknown number return the same 401.
- **Errors:** 401 / 403 / 429 and all others use the standard `ApiResponse` envelope.
- **Audit (`audit_logs`):** registration, login success/failure/inactive, logout, profile change (field names
  only), password change and reset, admin bootstrap — with IP and user agent, never secrets.

## Tests

| Test | Checks |
| --- | --- |
| `GlobalExceptionHandlerTest` | Every error maps to the envelope with the right status; nothing internal leaks |
| `JwtTokenServiceTest` | Claims contain ids only; expired, tampered and foreign-issuer tokens are rejected; weak secrets fail fast |
| `LoginAttemptLimiterTest`, `MobileNumberNormalizerTest`, `OtpHasherTest`, `CustomerCodeGeneratorTest`, `RequestMetadataTest`, `RequestLoggingFilterTest`, `LogMaskingTest` | Building blocks |
| `ApplicationStartupIT` | Starts against PostgreSQL 18 (dump + seed), health/docs public, everything else 401, schema fingerprint unchanged |
| `MerchantAuthIT` | Owner registration (new and existing user), PENDING state, owner membership, address, portal rules, unknown category, member-only details, admin approval lifecycle and single ledger creation, admin-only access |
| `StaffAuthIT` | Create active staff with PIN, staff-portal-only login, cashier/manager cannot manage staff, cross-merchant isolation, immediate loss of access, existing-account invitation accept/decline, no accepting others' invitations, duplicates, owner row protected, re-invite |
| `AuthFlowIT` | Registration, duplicate mobile, OTP lockout and rate limit, OTP stored hashed, login formats, same 401 for wrong password/unknown number, 429 after failures, inactive user (login 403, token 401), invalid token, profile update + audit, password change/reset, schema unchanged |

Integration tests use the database in `TEST_DB_URL` (+ `TEST_DB_USERNAME`, `TEST_DB_PASSWORD`) when set —
`scripts/test.ps1` sets these — otherwise a Docker PostgreSQL 18 container; with neither they are skipped.

When the final schema file is supplied, replace `src/test/resources/db/merchant_platform_schema.sql` with it.

## Package layout

```
com.merchantplatform
├─ MerchantPlatformApplication
├─ config        ApplicationConfig (UTC Clock), OpenApiConfig, SecurityConfig
├─ security      JWT service, authenticated user, entry point / access-denied JSON, login limiter
├─ identity      users, roles, permissions, OTP — entities, repositories, services, controllers
├─ customer      customer profile entity + service (management APIs in a later phase)
├─ merchant      merchants, categories, addresses, staff — registration, access checks, admin review
├─ wallet        merchant ledger header (opened on approval)
├─ audit         audit log entity + service
└─ common        responses, exceptions, enums, logging, utilities
database/seed    INSERT-only reference data, run by operators (also loaded by the integration tests)
```
