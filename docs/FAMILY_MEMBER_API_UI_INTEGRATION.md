# Family Member and Invitation API Integration

This is the consolidated UI reference for the owner-issued, customer-approved family membership workflow and the separate family wallet permission flow.

## Conventions and API IDs

- API IDs below are stable identifiers for UI tickets, API clients, and analytics. The backend does not currently define OpenAPI `operationId` values.
- Base path: `/api/v1`.
- Protected endpoints require `Authorization: Bearer <accessToken>`. Use the owner’s token for family management and the invited customer’s token to view or respond to their invitation.
- All responses use the standard envelope:

  ```json
  {
    "success": true,
    "message": "OK",
    "data": {},
    "timestamp": "2026-12-09T13:00:00Z"
  }
  ```

- `timestamp` and other timestamps are ISO-8601 UTC. Mobile numbers are normalized by the API (for example, `+919876543210`).
- Invitations are stored in the platform and expire after 30 days. Registered recipients see them in-app through FAM-04 without an SMS. Unregistered recipients receive an SMS with the configured customer login URL; after registration with the same mobile number, the pending invitation is associated with their account. Acceptance is always explicit.

## Flow A — Owner invites a customer

1. Optionally load the owner’s family using **FAM-01**.
2. Submit the customer’s mobile using **FAM-03**.
3. If already registered, the invitation is created without sending SMS. If unregistered, the invitation is created and an SMS is sent with the customer login/registration URL.
4. Show the returned invitation as `PENDING`; do not treat it as a family member yet. The owner can refresh **FAM-02** after the invitee accepts to load active members.
5. Do not send wallet access IDs with the invitation. Wallet permission is a separate owner action after acceptance (FAM-09, FAM-10, and FAM-11).

### FAM-01 — Get my family

`GET /api/v1/customers/families/me`

Authentication: family owner’s bearer token.

Success response (`data`):

```json
{
  "familyId": 501,
  "name": "Alex Smith's Family",
  "ownerUserId": 123,
  "status": "ACTIVE"
}
```

### FAM-02 — List my active family members

`GET /api/v1/customers/families/me/members`

Authentication: family owner’s bearer token. This endpoint lists active memberships only; it does not list pending invitations.

Success response (`data`):

```json
[
  {
    "familyMemberId": 710,
    "customerId": 456,
    "name": "Jordan Lee",
    "mobNo": "+919876543210",
    "relation": "Sibling",
    "email": "jordan@example.com",
    "invitationId": null,
    "status": "ACTIVE"
  }
]
```

### FAM-03 — Add member(s) to my family

`POST /api/v1/customers/families/me/members`

Authentication: family owner’s bearer token. Success status: `201 Created`.

Request body:

```json
{
  "members": [
    {
      "name": "Jordan Lee",
      "mobNo": "+919876543210",
      "relation": "Sibling",
      "email": "jordan@example.com",
      "gender": "Other"
    }
  ]
}
```

`members` must contain 1–50 entries. For each member, `name` (up to 150 characters), `mobNo`, and `relation` (up to 50 characters) are required. `email` and `gender` are optional. Do not send non-empty `walletAccountIds`; wallet grants are handled separately after acceptance.

The API creates an invitation, not a membership. If the number belongs to an active registered customer, the invite is bound to that account and no SMS is sent. If it is unregistered, the invitation is stored with no `invited_user_id` and an SMS is sent to that normalized number. The returned item has `status: "PENDING"`, an `invitationId`, and null `familyMemberId`/`customerId`. For example:

```json
{
  "success": true,
  "message": "Family members processed",
  "data": [
    {
      "familyMemberId": null,
      "customerId": null,
      "name": "Jordan Lee",
      "mobNo": "+919876543210",
      "relation": "Sibling",
      "email": "jordan@example.com",
      "invitationId": 9901,
      "status": "PENDING"
    }
  ],
  "timestamp": "2026-12-09T13:00:00Z"
}
```

The request must not include a non-empty `walletAccountIds`; wallet grants are possible only after acceptance. A duplicate pending invitation for the same family and mobile is rejected. In mock mode, the invite is created and SMS delivery is recorded as simulated in the server log without sending a message. In MSG91 mode, provider/configuration errors return `503 Service Unavailable` and roll back the invitation write.

## Flow B — Unregistered invitee registers and responds

1. The owner creates the invitation using **FAM-03**. In mock mode delivery is simulated; in MSG91 mode, the platform sends the login URL in an SMS only when the number is unregistered.
2. The invitee opens the link and registers using **AUTH-01** and the same mobile number. Registration associates all unexpired pending invitations for that normalized number with the new identity. It does not create membership or accept invitations.
3. The invitee logs in using **AUTH-02** if they are not already authenticated after registration.
4. Call **FAM-04** using the invitee’s token and show the family name, owner details, and relation.
5. The invitee chooses Accept or Reject. Call exactly one of **FAM-05** or **FAM-06** using that invitation’s `invitationId`.
6. After acceptance, the invitee can load joined family details using **FAM-08**. The owner can refresh **FAM-02** to see the active member and then separately configure wallet access with **FAM-09**, **FAM-10**, and **FAM-11**.

### SMS gateway configuration

The backend defaults to `SMS_PROVIDER=MOCK`, which logs that delivery was simulated and does not send an SMS or require provider credentials. For live delivery, set `SMS_PROVIDER=MSG91` and configure `MSG91_AUTH_KEY`, `MSG91_FAMILY_INVITATION_TEMPLATE_ID`, `APPLICATION_NAME`, and `CUSTOMER_LOGIN_URL` in the deployment environment. The configured MSG91 template must contain three approved DLT placeholders corresponding to `VAR1` (inviter name), `VAR2` (application name), and `VAR3` (customer login/registration URL). `MSG91_FLOW_API_URL` defaults to MSG91's Flow endpoint and should normally remain unchanged. Never put the auth key in source control or client/UI configuration.

The template's rendered SMS should communicate that the inviter invited the recipient to join their family and direct them to register or log in using the same mobile number to respond to the invitation. For example: “Rushi has invited you to join their family on Merchant Platform. Register or log in using your mobile number to view and respond to the invitation. Register/Login: https://customer.example.com/login”.

### AUTH-01 — Register customer

`POST /api/v1/auth/register/customer`

Authentication: none. Success status: `201 Created`.

Request body:

```json
{
  "mobileNumber": "+919876543210",
  "firstName": "Jordan",
  "lastName": "Lee",
  "email": "jordan@example.com",
  "password": "1234",
  "area": "Central",
  "pincode": "400001",
  "gender": "Other",
  "dob": "1998-06-15"
}
```

Use the same mobile number that received the invitation. Registration associates matching pending invitations but does not activate membership. `password` is currently validated as exactly four digits. The current registration request/handler does not require an OTP field.

Success response (`data`, abbreviated):

```json
{
  "accessToken": "<JWT>",
  "tokenType": "Bearer",
  "expiresAt": "2027-01-08T13:00:00Z",
  "user": {
    "id": 456,
    "mobileNumber": "+919876543210",
    "firstName": "Jordan",
    "lastName": "Lee",
    "type": "CUSTOMER",
    "status": "ACTIVE",
    "roles": ["CUSTOMER"]
  }
}
```

Use `data.accessToken` as the bearer token for FAM-04–FAM-08. Registration associates the invitation but does not accept it.

### AUTH-02 — Customer login

`POST /api/v1/auth/login/customer`

Authentication: none.

Request body:

```json
{
  "mobileNumber": "+919876543210",
  "password": "1234"
}
```

Success response (`data`) has the same `accessToken`, `tokenType`, `expiresAt`, and `user` structure as AUTH-01. Use `data.accessToken` for the protected invitation APIs.

### FAM-04 — List my pending family invitations

`GET /api/v1/customers/families/me/invitations`

Authentication: invited customer’s bearer token. Returns only pending invitations addressed to the authenticated user that have not expired.

Success response (`data`):

```json
[
  {
    "invitationId": 9901,
    "customerFamilyId": 501,
    "familyName": "Alex Smith's Family",
    "ownerUserId": 123,
    "ownerName": "Alex Smith",
    "ownerMobileNumber": "+919000000001",
    "relation": "Sibling",
    "status": "PENDING",
    "expiresAt": "2027-01-08T13:00:00Z"
  }
]
```

An empty `data: []` means there are no currently pending invitations. Render `familyName`, `ownerName`, `ownerMobileNumber`, and `relation` in the invitation card, with Accept and Reject actions.

### FAM-05 — Accept invitation

`POST /api/v1/customers/families/me/invitations/{invitationId}/accept`

Authentication: invited customer’s bearer token. No request body.

Success response (`data`): the invitation object shown for FAM-04, with `status: "ACCEPTED"`. Acceptance creates or reactivates one active membership. It does not grant wallet access.

Example:

```json
{
  "success": true,
  "message": "Family invitation accepted",
  "data": {
    "invitationId": 9901,
    "customerFamilyId": 501,
    "familyName": "Alex Smith's Family",
    "ownerUserId": 123,
    "ownerName": "Alex Smith",
    "ownerMobileNumber": "+919000000001",
    "relation": "Sibling",
    "status": "ACCEPTED",
    "expiresAt": "2027-01-08T13:00:00Z"
  },
  "timestamp": "2026-12-09T13:00:00Z"
}
```

### FAM-06 — Reject invitation

`POST /api/v1/customers/families/me/invitations/{invitationId}/reject`

Authentication: invited customer’s bearer token. No request body.

Success response (`data`): the invitation object shown for FAM-04, with `status: "REJECTED"`. Rejection does not create a family membership.

Example:

```json
{
  "success": true,
  "message": "Family invitation rejected",
  "data": {
    "invitationId": 9901,
    "customerFamilyId": 501,
    "familyName": "Alex Smith's Family",
    "ownerUserId": 123,
    "ownerName": "Alex Smith",
    "ownerMobileNumber": "+919000000001",
    "relation": "Sibling",
    "status": "REJECTED",
    "expiresAt": "2027-01-08T13:00:00Z"
  },
  "timestamp": "2026-12-09T13:00:00Z"
}
```

### FAM-08 — List families I have actively joined

`GET /api/v1/customers/families/me/memberships`

Authentication: customer’s bearer token. This endpoint lets the accepted invitee view family details. It returns active family memberships only.

Example `data` (merchant names include only active wallets explicitly shared with this member):

```json
{
  "families": [
    {
      "familyId": 501,
      "familyName": "Alex Smith's Family",
      "ownerUserId": 123,
      "ownerName": "Alex Smith",
      "status": "ACTIVE",
      "merchantNames": ["Royal Salon", "Car Wash"]
    }
  ]
}
```

### FAM-09 — List owner's shareable wallets

`GET /api/v1/customers/families/{customerFamilyId}/wallet-options`

Authentication: family owner’s bearer token. Use this after acceptance to display the owner’s active wallets. Wallets remain private until separately granted.

### FAM-10 — Read wallet access

`GET /api/v1/customers/families/{customerFamilyId}/members/{familyMemberId}/wallet-permissions`

Authentication: family owner’s bearer token. Returns the shared wallet account IDs in `data`, for example `[801]`.

### FAM-11 — Grant/revoke wallet access

`PUT /api/v1/customers/families/{customerFamilyId}/members/{familyMemberId}/wallet-permissions`

Authentication: family owner’s bearer token. Request body:

```json
{
  "walletAccountIds": [801]
}
```

The listed IDs must be active wallets owned by the family owner. This replaces the existing grants; an empty array revokes all access. Call only after FAM-05 succeeds and FAM-02 returns the active member ID. A successful response returns the applied wallet ID array.

## UI integration mapping

| API ID | UI screen/action | Token owner | UI usage |
|---|---|---|---|
| FAM-01 | Owner family screen | Family owner | Load/display the owner’s family and retain `familyId` if needed. |
| FAM-02 | Owner members list | Family owner | Render active memberships only; refresh after acceptance. |
| FAM-03 | Add member form | Family owner | Submit customer mobile. Show `PENDING` invitation using `invitationId`; never show as active until accepted. Backend sends SMS only for unregistered numbers. |
| AUTH-01 | Customer registration from SMS link | Invitee (no token) | Register with the same mobile number that received the SMS; registration associates pending invites but does not accept them. |
| AUTH-02 | Invitee login | Invitee (no token) | Authenticate to retrieve the bearer token used by invitation endpoints. |
| FAM-04 | Invitee pending invitations | Invitee | Fetch on successful registration/login and when opening/refreshing the invitations screen. Render owner/family details and action buttons. |
| FAM-05 | Accept button | Invitee | Submit the selected invitation ID once; update local invitation state to accepted/remove it from pending. |
| FAM-06 | Reject button | Invitee | Submit the selected invitation ID once; update local invitation state to rejected/remove it from pending. |
| FAM-08 | Joined family details | Invitee | After FAM-05, render the family/owner details from the active memberships response. |
| FAM-09 | Owner wallet picker | Family owner | Load only after acceptance; show eligible active owner wallets. |
| FAM-10 | Existing wallet access | Family owner | Preselect currently shared wallet IDs when editing a member's access. |
| FAM-11 | Save wallet access | Family owner | Grant selected wallet IDs separately after acceptance, or send an empty array to revoke. |

### State and error handling

- FAM-03 returns pending invitations only. `familyMemberId` and `customerId` are null until acceptance; `invitationId` identifies the pending invitation. SMS delivery is attempted only for numbers with no registered identity.
- FAM-04 only returns pending invitations. Do not expect accepted/rejected invitations to remain in that list.
- FAM-01 and FAM-02 are scoped to the authenticated owner’s own family. Accepted invitees should use FAM-08 to view joined-family details.
- Family membership does not grant wallet access. FAM-05 must not be interpreted as permission to use any owner wallet; the owner must separately use FAM-11.
- A response with `success: false` uses the common error envelope (`success`, `message`, `data`, `timestamp`). Display a suitable error and preserve the current screen state; for example, an expired or already-answered invitation must not be shown as successfully accepted.
- A `404` on accept/reject can mean the invitation is not addressed to the authenticated customer or does not exist. A `400` can mean it is no longer pending or has expired, or the owner included wallet grants with the invitation. A `503` from FAM-03 in MSG91 mode means delivery failed; the invitation transaction was rolled back and the owner may retry once gateway configuration/delivery is restored. On invitation response errors, refresh FAM-04 before presenting the final state.

## Family wallet payment access

Membership does not grant wallet access by itself. After membership acceptance, the owner selects specific active wallets through FAM-11. On the payment screen, only offer the caller's own wallet and family wallets returned by **PAY-01** for the selected merchant.

### PAY-01 — List caller-visible wallets

`GET /api/v1/customers/me/wallets` returns both groups in one response. `data.individualWallets` contains the caller's own active wallets (`walletType: "OWN"`); `data.familyWallets` contains only active wallets explicitly granted to the caller (`walletType: "FAMILY"`). Each entry includes the owner ID/name, merchant name, current balance, and currency. Family entries also include `familyName`. The response excludes owner-family duplicates, inactive memberships, and ungranted/revoked wallets.

The existing flat endpoint remains available for compatibility:

`GET /api/v1/customers/wallet-visibility`

Authentication: paying customer’s bearer token.

Filter the returned `data` by the selected `merchantId`. The caller may use their own `INDIVIDUAL` wallet and any `MEMBER_FAMILY` wallet in the result. A family wallet is available only if the owner granted that exact wallet account. `walletOwnerUserId` identifies whose balance will be used; `familyName` and `familyOwnerUserId` can be used to label shared options.

Example `data`:

```json
[
  {
    "walletView": "INDIVIDUAL",
    "customerFamilyId": null,
    "familyName": null,
    "familyOwnerUserId": null,
    "familyRole": null,
    "walletAccountId": 901,
    "walletOwnerUserId": 456,
    "merchantId": 33,
    "merchantCode": "MER-0033",
    "businessName": "Car Wash",
    "accountType": "CUSTOMER",
    "balance": 12.0000,
    "currency": "INR"
  },
  {
    "walletView": "MEMBER_FAMILY",
    "customerFamilyId": 501,
    "familyName": "Alex Smith's Family",
    "familyOwnerUserId": 123,
    "familyRole": "MEMBER",
    "walletAccountId": 801,
    "walletOwnerUserId": 123,
    "merchantId": 33,
    "merchantCode": "MER-0033",
    "businessName": "Car Wash",
    "accountType": "CUSTOMER",
    "balance": 80.0000,
    "currency": "INR"
  }
]
```

The list already excludes inactive accounts, unshared family wallets, and shared wallets for other family members. The API still verifies permissions at payment time; never use client-side visibility as the only authorization check.

### PAY-02 — Pay merchant using selected wallet

`POST /api/v1/me/wallet/merchants/{merchantId}/transfers`

Authentication: paying customer's bearer token with `WALLET_PAY` permission. Send a unique UUID in the `Idempotency-Key` header for each payment; reuse the same key only when retrying the same request.

For a selected family wallet, send its `walletAccountId` from PAY-01:

```json
{
  "amount": 7.00,
  "currency": "INR",
  "walletAccountId": 801
}
```

For the caller's own wallet, the existing request remains supported; omit `walletAccountId` or explicitly send the caller's own account ID:

```json
{
  "amount": 7.00,
  "currency": "INR"
}
```

The selected wallet must match the path's merchant. A family member's payment debits the wallet owner's account, while the authenticated member is stored as the transaction actor.

Success response (`data`):

```json
{
  "transactionNumber": "WLT-33-123-20261209130000000",
  "merchantId": 33,
  "customerWalletId": 801,
  "walletOwnerUserId": 123,
  "performedByUserId": 456,
  "amount": 7.0000,
  "currency": "INR",
  "customerTransactionType": "DEBIT",
  "merchantTransactionType": "CREDIT",
  "status": "SUCCESS",
  "customerBalanceBefore": 80.0000,
  "customerBalanceAfter": 73.0000,
  "merchantBalanceBefore": 100.0000,
  "merchantBalanceAfter": 93.0000,
  "paymentMethod": "WALLET",
  "createdAt": "2026-12-09T13:00:00Z"
}
```

The server validates the family membership and exact wallet grant again when processing the payment. Selecting a wallet for another merchant or a family wallet that is not explicitly shared is rejected with a not-found response. For example, a Car Wash grant does not authorize the same owner's Salon wallet.

### PAY-03 — Get payment details

`GET /api/v1/me/wallet/transfers/{transactionNumber}`

Authentication: the customer who initiated the payment. This includes payments initiated using a family wallet. The response has the PAY-02 shape, including `walletOwnerUserId` and `performedByUserId`.

### PAY-04 — List transaction history

`GET /api/v1/me/wallet/transactions`

Authentication: caller with `WALLET_VIEW_OWN` permission. The paginated `data.content` includes transactions from the caller's own wallets and family-wallet transactions initiated by the caller. It does not expose other family members' use of the owner's wallets to this caller. Each row includes `customerWalletId`, `walletOwnerUserId`, and `performedByUserId`; use these fields to identify the debited account and payment initiator. The owner’s history continues to show activity on the owner's wallet, including the member actor ID for family payments.

### Payment UI sequence and API mapping

1. When the customer selects a merchant, call PAY-01 and filter options by `merchantId`.
2. Show the caller's individual wallet and any matching family wallet options. Label a family option with its family/owner and balance. If the member has no shared wallet for this merchant, do not show the owner's wallets as payment options.
3. Submit the selected account's `walletAccountId` with PAY-02 and a new UUID idempotency key. For existing own-wallet clients, omitting the ID preserves the previous behavior.
4. Display the returned transaction as paid from `customerWalletId`/`walletOwnerUserId`, initiated by `performedByUserId`. Use PAY-03 for a later receipt/detail view; PAY-04 may be used for the payment history screen.
