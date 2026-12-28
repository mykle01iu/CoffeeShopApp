# VietQR / SePay bank transaction webhook

Final MySQL 8 migration, concurrency, prod-profile and compatibility review: [SEPAY_FINAL_REVIEW.md](SEPAY_FINAL_REVIEW.md).

Implementation uses the existing `orders.payment_method` and `orders.payment_status` strings;
there is no second Payment entity or payment status enum. A new receipt journal records each
SePay transaction, including unmatched transfers. This is the bank balance notification webhook,
not the SePay payment gateway IPN protocol.

## Client and Admin contract

- Existing checkout accepts `VIETQR`, or `Banking` (normalized to `VIETQR`). Backend pricing
  includes products, size, toppings, shipping and voucher; client amounts are never trusted.
- New VIETQR orders start `PENDING`. CASH/COD still start `UNPAID`.
- Each new banking order has `MM` + 30 random uppercase hexadecimal characters (120 random bits),
  a unique database constraint and a 15 minute deadline. Checkout idempotency reuses the same code/deadline.
- Banking requires a positive integer VND total. Zero or fractional totals return 400.
- `GET /api/orders/{id}/payment`: authenticated owner or ADMIN. Other users receive 404.
  Returns `orderId`, `paymentMethod`, `paymentStatus`, `orderStatus`, `amount`, `paymentCode`,
  `expiresAt`, `expired`, `payable`, `bankId`, `accountNumber`, `accountName`, `vietQrUrl`.
  `expiresAt` is Vietnam local time (UTC+07:00), consistent with stored order timestamps.
  Poll this endpoint; only backend `paymentStatus=PAID` confirms settlement.
- Existing Client/Admin order APIs read the same stored payment status. `PAID` never completes an order.
- Expiration is represented by `expired=true`, `payable=false` with payment status still PENDING.
  No automatic cancellation, voucher release or refund occurs at expiry. QR is withheld after expiry,
  cancellation or settlement. This preserves the existing order processing and voucher lifecycle.
- Existing manual confirmation remains available for historical UNPAID VIETQR and CASH/COD.
  New PENDING banking payments cannot be confirmed manually through that route.
- `GET /api/admin/payments/sepay/transactions?page=0&size=20`: ADMIN-only paginated receipt journal
  (`id`, `orderId`, `outcome`, `payload`, `receivedAt`); size capped at 100.
  Payload contains bank data and must remain restricted to authorized reconciliation staff.

## Webhook contract and validation

`POST /api/payments/webhook/sepay`, Content-Type `application/json`, maximum accepted body 16000 bytes.
No user JWT required; HMAC verification occurs before JSON processing.

Configure SePay **HMAC-SHA256** authentication, not API Key or gateway IPN:

- `X-SePay-Timestamp`: Unix seconds, accepted within +/-300 seconds.
- `X-SePay-Signature`: `sha256=` followed by the hexadecimal HMAC-SHA256 digest.
- Signed bytes: ASCII timestamp, `.`, then the exact original request body bytes.
- Secret comes from `SEPAY_WEBHOOK_SECRET`. Missing secret fails closed with 503.
- Invalid or stale authentication returns 401; invalid JSON/transaction ID returns 400.
- Response after successful database commit is HTTP 200 and `{"success":true}`.
  Valid unmatched transfers also receive 200 after journal persistence, preventing endless retries.
- Required ID is a positive integer. Provider retry/replay uses that same ID. Journal primary key
  prevents concurrent duplicate inserts across instances. A duplicate with the same raw payload is
  acknowledged; an ID reused with changed payload returns 409 for investigation.
- Receipt insertion and order settlement run in one database transaction. A pessimistic order lock
  serializes different transactions for one order and cancellation against settlement.
- Settlement requires MBBank, configured account, `transferType=in`, known code present as a complete
  token in `content`, positive whole VND amount exactly equal to saved total, PENDING VIETQR state,
  noncancelled order and receipt/transaction dates before expiry. Bank transaction time uses Vietnam time.
- Late receipt is reconciled even if bank transaction time was earlier. No partial payment aggregation.
- Outcomes include PAID, UNDERPAID, OVERPAID, UNKNOWN_CODE, WRONG_CONTENT, WRONG_ACCOUNT,
  NOT_INCOMING, CANCELLED_ORDER, ALREADY_PAID, INVALID_STATE, INVALID_DATE, INVALID_AMOUNT, EXPIRED_ORDER.
- Existing loyalty earning runs only for COMPLETED+PAID, using the existing unique order earning key.
  No stock decrement exists in current checkout/status services; webhook adds no inventory operation.
  No automatic refund or external transfer is implemented.

## Railway / SePay setup (instructions only, not applied)

Set Railway environment variables:

```dotenv
VIETQR_BANK_ID=MB
VIETQR_ACCOUNT_NO=69999888888866
VIETQR_ACCOUNT_NAME=HOANG DINH KHAI
VIETQR_TEMPLATE=compact2
SEPAY_WEBHOOK_SECRET=<generate and store privately; same value in SePay>
```

Use HTTPS and synchronized server time. Do not enable request-body/header logging for the webhook.
In SePay bank webhooks choose the receiving MBBank account, JSON delivery, the endpoint above and
HMAC-SHA256 authentication. Enable payment-code recognition: prefix MM, minimum and maximum suffix
length **30**, alphanumeric. Disable “only send when code exists” filtering so incorrect content is
also delivered for reconciliation. Select incoming transfers. Do not change receiving account while
pending orders remain; receiving-account details currently come from environment configuration.

Migration `backend/database/V16__sepay_payment_receipts.sql` is REVIEW ONLY. It adds nullable code/deadline
columns plus a unique code index and one transaction journal table. Existing payment states are unchanged.
Production uses Hibernate `validate`; approve/apply the migration separately before any deployment.
The development default is Hibernate `update`; do not start that profile against an existing database
before migration review. Automated tests use isolated H2 create-drop only.

## Sources checked

- https://developer.sepay.vn/vi/sepay-webhooks/xac-thuc
- https://developer.sepay.vn/vi/sepay-webhooks/tich-hop-webhook
- https://developer.sepay.vn/vi/sepay-webhooks/cau-hinh-ma-thanh-toan

No real bank request, SePay account modification, Railway change or production SQL execution was performed.
V16 was subsequently executed only on an isolated local MySQL 8 review database; see the final review
for migration provenance, MySQL concurrency evidence and production schema limitations.

## Reproducing the local Java 17 run

The sandbox permits reading the original Maven cache but denies its lock-file writes. A copy was made
under `backend/target/sepay-maven-repository`, excluding `.locks`; original caches were not modified.
Only the copied `_remote.repositories` metadata was normalized from hashed Central repository IDs to
`central`, so Maven can recognize the already-cached artifacts offline. No artifact binaries were changed.

From `backend`, PowerShell:

```powershell
$env:JAVA_HOME='C:\Users\admin\JDK17\jdk-17.0.21.1+2'
$env:PATH="$env:JAVA_HOME\bin;$env:PATH"
.\mvnw.cmd -o '-Dmaven.repo.local=C:\Users\admin\CoffeeShopApp\backend\target\sepay-maven-repository' test
```

Maven 3.10.0 reports Eclipse Adoptium Java 17.0.21.1. This changes only the process environment.
Surefire XML/text results are in `backend/target/surefire-reports`; captured output is in
`backend/target/sepay-test-run.log`. Those generated artifacts are ignored by Git.

Initial implementation full-suite run, 2026-12-28, Java 17: Maven exit 0; 154 tests, 0 failures, 0 errors,
14 skipped (existing Stage8 MySQL-only OTP/concurrency tests). All 9 SePay integration tests and
3 HMAC verifier tests passed. Counts include only reports written by this run, excluding a stale
ShippingConfigIntegrationTest report from another branch. No SePay test was skipped.
