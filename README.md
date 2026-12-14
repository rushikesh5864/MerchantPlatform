
Implement merchant-wise customer wallet management in this repository. First inspect the project and its current database schema thoroughly; then explain your findings and implementation plan before making code changes. After that, implement and test the feature end to end.

## Required behavior

- A merchant can have many customers, and a customer can be associated with many merchants.
- Each merchant/customer pair can have only one relationship and exactly one customer wallet.
- A merchant may top up a customer who has not previously been associated with that merchant. The first top-up must create or reuse the relationship and create or reuse that pair’s wallet. Later top-ups must use the same wallet.
- A successful top-up **credits both** the customer wallet balance and the merchant wallet balance. **Do not debit the merchant.**
- Record a customer-side `CREDIT` transaction and a merchant-side `CREDIT` transaction for each top-up. Link the two records with the same transaction number or the repository’s established equivalent.
- Do not increment `merchant_wallets.total_sales` for a wallet top-up. It is not a sale.
- Apply the association, wallet creation/reuse, both balance updates, and both transaction records atomically. If any step fails, roll back all changes.
- Prevent duplicate relationships and wallets even when top-ups happen concurrently.

## Inspect before editing

1. Map the source packages, API conventions, authentication/authorization model, merchant/customer registration flows, wallet code, test setup, and relevant documentation.
2. Inspect the authoritative schema and relevant table definitions, keys, constraints, indexes, and transaction types. Check existing worktree changes and preserve them.
3. Confirm the current database model before relying on these facts:
    - `customers` is a profile associated with an identity user.
    - `customer_merchant_customers` represents merchant/customer relationships.
    - `customer_wallet_accounts` represents per-merchant customer wallets.
    - `customer_wallet_transactions` and `merchant_wallet_transactions` are the transaction ledgers.
    - `merchant_wallets` is the merchant wallet.
    - Existing pairwise unique constraints may already enforce one relationship and one customer wallet per pair.
    - `customer_merchant_customers.user_id` and `customer_wallet_accounts.customer_id` may refer to `identity_users.id`, not `customers.id`. Verify this and use the established IDs consistently; do not make an unnecessary key migration.
4. Explain the existing architecture, exact tables/relationships to reuse or change, proposed API actions, transaction sequence, schema changes, and tests. Do not create duplicate tables if existing ones meet the requirements.

## Database and implementation constraints

- Follow the project’s schema-management approach. If Hibernate is configured to validate only and the repository has no migration framework, do not introduce one. Locate the authoritative schema source and provide the necessary additive SQL/schema updates using existing project conventions. Update the integration-test schema as needed. Do not assume the test schema is the production schema.
- If merchant transaction history lacks before/after balance snapshots, add them and suitable non-negative constraints only if appropriate to the existing model, then update the mapping and schema consistently.
- Reuse the repository’s entities, repositories, transaction boundaries, exception types, response envelope, logging/audit conventions, and API documentation style.
- Require an active customer profile for the identity being topped up. Follow existing merchant authorization rules: verify the caller’s active membership and required role permission for the specified merchant, and require the merchant to be active.
- Reuse the existing merchant wallet lifecycle. Do not silently invent balances or create duplicate merchant wallets.
- Use database uniqueness as the final guard against duplicate pair creation. Handle concurrent first top-ups safely; do not convert an arbitrary database failure into a success response.
- Validate the amount as positive and within the existing database precision. Preserve currency and status rules.
- Follow existing transaction-type and payment-method conventions. Merchant and customer top-up records must both clearly represent credits.
- Keep the change focused. Preserve unrelated and pre-existing worktree edits; do not revert or overwrite them.

## Transaction flow to implement

Within one database transaction:

1. Validate merchant ID, caller permissions, merchant status, customer identity/profile/status, and positive top-up amount.
2. Find or create the merchant/customer relationship, with no duplicate pair.
3. Find or create the customer wallet for exactly `(merchant_id, customer_user_id)`, with no duplicate pair. A wallet for another merchant must not be reused.
4. Lock/update the relevant wallet rows as needed to avoid lost balance updates.
5. Increase the customer wallet balance by the top-up amount.
6. Increase `merchant_wallets.wallet_balance` by the same amount. Do not debit it and do not change `total_sales`.
7. Insert a customer `CREDIT` transaction and a merchant `CREDIT` transaction with the same transaction identifier, positive amount, actor, and before/after balances where supported.
8. Return the repository-standard response containing useful transaction and wallet details without exposing unrelated customers or merchants.

Add or update merchant customer-management actions consistent with existing route conventions. At minimum support topping up a customer by the appropriate customer identifier; add explicit association/list actions if the project’s API design calls for them. The first top-up must still create the association automatically.

## Customer wallet top-ups

An active merchant owner, manager, or cashier with the `WALLET_CREDIT` permission can credit a customer with:

```http
POST /api/v1/merchants/{merchantId}/customers/{customerUserId}/wallet/top-ups
Authorization: Bearer <access-token>
Content-Type: application/json
Idempotency-Key: 6d582a93-05a0-4abd-8056-cf37bcd2060e

{"amount": 25.00, "promotionalBonus": 5.00, "paymentMethod": "CASH"}
```

`Idempotency-Key` is required and must be a UUID. Reuse the same key when retrying the same request: the API replays the original response without crediting again. Reusing the key with a different merchant/customer or top-up amount, bonus, or payment method returns `409 Conflict`. `paymentMethod` accepts `CASH` or `UPI`; `amount` must be positive and `promotionalBonus` is optional, non-negative, and defaults to zero. Both amounts must fit `numeric(19,4)`. The first top-up creates the merchant/customer association and that pair’s wallet. Each top-up credits both wallet balances by `amount + promotionalBonus` and leaves merchant `total_sales` unchanged. The actual amount and any non-zero promotional bonus are recorded as separate customer and merchant ledger entries with transaction types `CUSTOMER_WALLET_TOP_UP` and `CUSTOMER_WALLET_PROMOTIONAL_BONUS`; each mirrored pair shares a transaction number, while the actual and bonus numbers differ. Top-up transaction numbers include the merchant ID, customer user ID, UTC timestamp, and a UUID uniqueness suffix. Bonus entries reference the actual transaction number. Both actual top-up and promotional bonus entries expire one calendar year after their respective creation timestamps. All entries retain their own `created_at` timestamp. The API response uses the standard `ApiResponse` envelope.

The application still validates rather than creates schema objects. Apply `database/schema-updates/001_customer_wallet_top_up.sql` through `015_customer_merchant_payment_staff_attribution.sql` once to an existing deployment before upgrading the application. Update `015` adds nullable staff attribution columns and foreign keys to both customer and merchant transaction ledgers; historical transactions remain unattributed. Update `002` adds unique pair indexes required for concurrent create-or-reuse operations; it stops if duplicate pairs already exist so they can be resolved explicitly. Update `003` restores the wallet ID sequence default and advances the sequence past existing IDs. Update `001` adds nullable merchant-ledger balance snapshots and non-negative checks while preserving existing ledger rows. Update `006` adds transaction reference and expiry columns and widens transaction type columns; existing rows remain with null references/expiry. Update `007` increases transaction number and reference column lengths to support timestamp/ID-based top-up numbers and their UUID uniqueness suffix. Update `008` adds merchant-ledger idempotency keys and a unique actor/key index. Update `009` adds a partial covering index for successful customer-to-merchant transfer sales used by dashboard aggregation. Update `010` adds static QR code path storage. Update `011` backfills families for existing customer profiles, enforces one family per owner, and ensures family owners have customer profiles; resolve duplicate or orphaned family owners before applying it. Update `012` stores explicit wallet-sharing grants per active family membership; existing members receive no wallet visibility until the owner grants access. Update `013` adds invitation relationship details and the legacy invitation-wallet-permissions table. Current invitation acceptance does not use or populate that legacy table: wallet permissions must be granted separately after acceptance, and the unused table is retained for compatibility with deployments that already applied update `013`. Update `014` enforces at most one pending invitation per family and registered user; resolve duplicate pending invitations before applying it. Family wallet visibility reads live merchant-specific balances from the owner's existing customer wallet accounts and does not create family wallet records. Owners can list shareable accounts with `GET /api/v1/customers/families/{customerFamilyId}/wallet-options`, read grants with `GET /api/v1/customers/families/{customerFamilyId}/members/{familyMemberId}/wallet-permissions`, and replace them with `PUT` to that permissions route using `{"walletAccountIds":[1,2]}`. Sending an empty array revokes all access. The checked-in `src/test/resources/db/merchant_platform_schema.sql` is separately updated for integration tests and is not the production schema.

Update `015_customer_merchant_payment_staff_attribution.sql` adds nullable staff attribution columns and foreign keys to both customer and merchant transaction ledgers; historical transactions remain unattributed.

## Customer wallet transfers

An authenticated customer with the `WALLET_PAY` permission can pay an active merchant from their own active merchant-specific wallet. A family member can also select an owner's wallet only when the owner has explicitly shared that exact wallet with the member. `GET /api/v1/customers/me/wallets` returns the caller's active individual wallets and explicitly shared family wallets grouped as `individualWallets` (`OWN`) and `familyWallets` (`FAMILY`), including live balances and wallet owner names. The UI should select a wallet for the merchant being paid and send its `walletAccountId`. The existing flat `GET /api/v1/customers/wallet-visibility` endpoint remains available for compatibility:

`GET /api/v1/customers/me/wallets/merchants/{merchantId}` returns only the authenticated customer's active individual wallet and any explicitly shared, active family wallets for that merchant. Each wallet identifies its type, account, owner, merchant, and—when it is a family wallet—family ID and name. Balances are read from the existing owner wallet accounts; this endpoint does not create wallet accounts or modify balances. An unknown merchant returns `404`.

Merchants can also use the existing `POST /api/v1/merchants/{merchantId}/wallet/guest-checkouts` endpoint for a registered customer by including `customerMobileNumber` in the request. The number is normalized and must match an active customer; an unknown or inactive customer returns `404`. The endpoint creates the merchant/customer relationship and wallet if needed, records a customer-wallet credit followed by an equal debit (the customer's ending balance is unchanged), credits the merchant wallet, and stores matching customer and merchant transaction history. Omit `customerMobileNumber` to retain the original guest checkout behavior. The request remains idempotent; use the same `Idempotency-Key` for retries.

```http
POST /api/v1/me/wallet/merchants/{merchantId}/transfers
Authorization: Bearer <customer-access-token>
Idempotency-Key: 6d62a9a9-230c-4c59-8d75-e92c42d52afb
Content-Type: application/json

{"amount": 25.00, "currency": "INR", "walletAccountId": 801, "staffId": 42}
```

`walletAccountId` is optional and defaults to the caller's wallet for that merchant, preserving existing clients. `staffId` is optional; when supplied, it must identify an active manager or cashier membership at the requested merchant. It records service attribution only: the customer wallet is still debited and the merchant wallet is still credited. The staff ID is stored on both existing ledger rows, included in transfer and history responses, and can be used to group merchant payments by staff and transaction date. When `walletAccountId` is provided, it must belong to the requested merchant and either be owned by the caller or be an active family owner's wallet with an explicit active membership grant for that exact wallet. A grant for one merchant wallet does not authorize another wallet, even in the same family. The authenticated customer remains the transaction actor; the selected wallet owner's balance is debited. The transfer response includes `customerWalletId`, `walletOwnerUserId`, `performedByUserId`, and `staffId`. `Idempotency-Key` must be a UUID and is unique per initiating customer; retries with the same key and request replay the original response. Reusing the key for a different merchant, wallet, amount, currency, or staff member returns a conflict. Transfers require an active customer/profile, merchant, relationship, selected wallet, and merchant wallet, with matching currency and sufficient balances. The existing paired customer `DEBIT` and merchant `CREDIT` entries remain unchanged, and merchant `total_sales` is incremented. `GET /api/v1/me/wallet/transfers/{transactionNumber}` returns details only to the customer who initiated the transfer. Customer transaction history includes transactions in caller-owned wallets and family-wallet transactions initiated by the caller; rows expose wallet owner, actor, and staff attribution so the UI can distinguish them.

## Wallet transaction history

Authenticated customers with `WALLET_VIEW_OWN` can retrieve their history from `GET /api/v1/me/wallet/transactions`. It includes entries in the caller's own wallets and family-wallet transactions initiated by the caller, but not other family members' use of a shared wallet. Rows include `customerWalletId`, `walletOwnerUserId`, `performedByUserId`, `staffId`, and `staffName` so the wallet owner, initiating customer, and service staff are clear. Active merchant members with `CUSTOMER_VIEW` can retrieve that merchant's ledger from `GET /api/v1/merchants/{merchantId}/wallet/transactions`; merchant rows include staff attribution for staff-wise reporting. Both endpoints read their respective wallet transaction tables and paginate in the database, ordered newest first (transaction timestamp, then ledger ID). Optional query parameters are `page` (zero-based, default `0`), `size` (default `20`, maximum `100`), `transactionType`, `status`, `fromDate`, and `toDate`. Dates use ISO-8601 timestamps; the range endpoints are inclusive. `transactionType` matches either the ledger direction (for example `CREDIT`/`DEBIT`) or the transaction reference type (for example `CUSTOMER_WALLET_TOP_UP`). Responses use the standard `ApiResponse` envelope and `PageResponse` pagination metadata; merchant rows include customer name, identity ID, and mobile number when the ledger can be linked to a customer wallet.

## Merchant customer list

Active merchant members with `CUSTOMER_VIEW` can list customers associated with a merchant using `GET /api/v1/merchants/{merchantId}/customers`. Results include customer profile ID and identity user ID, name, mobile number, wallet balance for that merchant, and association registration date. Pagination is zero-based (`page`, default `0`; `size`, default `20`, maximum `100`). Sort with `sortBy=name|mobileNumber|walletBalance|registrationDate` and `sortDirection=ASC|DESC`; defaults are registration date descending. Empty results return an empty page with normal pagination metadata. Database-level pagination is used.

## Merchant dashboard

Active merchant members with `CUSTOMER_VIEW` can read `GET /api/v1/merchants/{merchantId}/dashboard/summary` for the associated-customer count, current merchant wallet balance, cumulative `total_sales`, and currency. `GET /api/v1/merchants/{merchantId}/dashboard/sales` returns only aggregated date-wise totals and transaction counts, with no transaction details. With no date parameters it reports today in the merchant business timezone (currently Asia/Kolkata); use `date=YYYY-MM-DD` for one date or `fromDate=YYYY-MM-DD&toDate=YYYY-MM-DD` for an inclusive date range. If only one range endpoint is given, that date is used for both ends. Sales are successful `CUSTOMER_MERCHANT_TRANSFER` credits in the merchant wallet ledger; customer wallet top-ups and promotional credits are not sales. PostgreSQL performs the date grouping and amount aggregation using the dashboard sales index.

Apply `database/schema-updates/004_customer_wallet_transfer_idempotency.sql` and `database/schema-updates/005_wallet_transaction_status.sql` to an existing deployment before upgrading for this feature. Update `004` adds a nullable UUID idempotency key and a partial unique index on customer/key. Update `005` adds a successful status to both existing ledgers and backfills existing completed entries as `SUCCESS`. The test schema is maintained separately and does not represent the production schema.
