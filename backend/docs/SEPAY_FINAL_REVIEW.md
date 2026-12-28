# Final review: VietQR / SePay (2026-12-28)

Scope: backend/vietqr-sepay-payment from 7c640c8. No commit, push, production access, deployment,
real transfer or modification to Client/Admin. Java 17.0.21.1, Maven 3.10.0, MySQL Community 8.0.46.

## Official bank webhook contract and evidence

| Contract | Implementation / test evidence |
| --- | --- |
| JSON HTTP POST, bank transaction payload | SePayWebhookController; SePayIntegrationTest fixtures use id, gateway, accountNumber, transactionDate, transferType, transferAmount, code, content. Optional fields are retained in raw receipt payload. |
| X-SePay-Signature: sha256=hex; X-SePay-Timestamp Unix seconds; HMAC(timestamp + '.' + raw bytes) | SePayWebhookVerifier; acceptsOriginalBytesAndRejectsTampering, rejectsStaleAndFutureSignedRequests, failsClosedForMissingSecretOrHeaders; forgedWebhookDoesNotCreateReceipt. |
| Timestamp +/-300 seconds | Verifier rejects signed timestamps outside the window. This is delivery-signing time, separate from bank transactionDate. |
| Positive transaction ID remains stable on retry/replay | Receipt primary key; validPaymentAndDuplicateKeepOrderPending, simultaneousDuplicateDeliveryCommitsOnce, wrongAccountDirectionAndContentAreRetainedAndChangedReplayRejected. |
| transactionDate in Vietnam local time; integer VND transferAmount; code may be null | Service parses strict local date; exact saved total; unknown code and invalid inputs remain journaled. IncorrectAmountsAndCodeAreRetained, expiredAndCancelledOrdersRequireReconciliation. |
| HTTP 200/201 with success=true within 30 seconds | Endpoint returns 200 only after transaction commit; every successful integration request asserts exact JSON body {"success":true}. Local runs are not a production SLA or load test. |
| Provider retries connection errors; non-2xx requires enabling automatic retry on server error | downstreamFailureRollsBackReceiptAndPaymentThenRetrySucceeds simulates failed delivery then retry. It does not test SePay's external scheduler. |

Primary sources, retrieved for this review:

- https://developer.sepay.vn/vi/sepay-webhooks/xac-thuc
- https://developer.sepay.vn/vi/sepay-webhooks/tich-hop-webhook
- https://developer.sepay.vn/vi/sepay-webhooks/xu-ly-loi
- https://developer.sepay.vn/vi/sepay-webhooks/cau-hinh-ma-thanh-toan

The retry page specifies 7 retries after the initial attempt, with waits 1,1,2,3,5,8,13 minutes
(33 minutes total). Enable **automatic retry when server returns an error** in SePay. The integration
page's success rule is stricter than merely 2xx: always use 200 + success=true, as implemented.
Authentication is specifically SePay bank webhook HMAC mode; API Key/OAuth and gateway IPN are not accepted.

## Isolated MySQL migration and startup

An independent mysqld instance was initialized under backend/target/sepay-mysql8-review, bound to
127.0.0.1:33079 with mysqlx disabled. Existing MySQL80 service and its databases were not touched.
This disposable instance uses an empty local test password and must never be reused as production config.

Database: sepay_review, utf8mb4_unicode_ci, default REPEATABLE READ. Bootstrap used Hibernate to create
a synthetic application schema, then removed only V16's journal/code/deadline in this isolated database.
The exact V16 SQL file was piped to this database. This checks V16 against a representative entity-derived
pre-V16 schema; it is not a migration rehearsal using a production backup or a replay of V1-V15.

Observed: 15 orders before and after migration; all 15 retained NULL code/deadline; journal uses InnoDB,
BIGINT primary key, FK to orders, and orders has unique uk_orders_payment_code. Production-profile startup
with Hibernate validate passed against this migrated MySQL schema. The separate opt-in
SePayMySqlReviewTest asserts MySQL 8.0, port/database, profile prod, validate, engine and unique index.

## Atomicity, authorization and COD

JDBC receipt insert and JPA order/receipt updates share the Spring JPA transaction and datasource.
MySQL rollback test deliberately causes a downstream loyalty failure: no receipt remains, payment
stays PENDING, and a subsequent retry succeeds. Receipt primary key arbitrates simultaneous duplicates;
the pessimistic order lock serializes distinct incoming transfers and existing cancellation/status paths.
Tests cover both duplicate deliveries and distinct transfer IDs against one order. Bean ledger retains
its existing per-order idempotency key; completed-order earning is tested against repeated transfers.

Payment read requires owner or ADMIN; journal is protected by /api/admin/**. Nonowner reads return 404.
New banking orders cannot use manual confirmation. COD/CASH and historical UNPAID VIETQR can still be
confirmed manually, including idempotent repeat confirmation. Processing order state remains unchanged.
No inventory decrement or real refund is introduced.

Reconciliation preserves the authenticated raw payload and outcome. Under/overpayments are not summed
or auto-refunded. Cancelled/expired/unknown-code/incorrect-content/wrong-account/outgoing transactions
are retained without PAID. Duplicate IDs with different raw JSON return 409; even formatting changes
currently count as different payload, so operator investigation may be needed for reserialized replays.

## Client/Admin compatibility and API

Existing JSON OrderResponse fields remain unchanged. VIETQR paymentStatus changes from UNPAID to PENDING
for new orders; CASH/COD remain UNPAID. This is a behavioral change requiring frontend integration.
Read-only source review (no frontend edits):

- Client OrderResponseDto declares paymentStatus and vietQrUrl, but OrderMapper/OrderDetailActivity do
  not implement the new payment polling/deadline flow. Existing checkout maps noncash options to VIETQR.
  Therefore successful DTO parsing does not establish a complete automatic-banking user experience.
- Admin OrderDetailScreen displays unknown payment statuses literally; PENDING has no manual confirm
  button (which is correct), but its styling only recognizes UNPAID/REFUNDED and needs UI review.
  No Android runtime/UI test was performed. Do not claim full old-client feature compatibility.

Exact new endpoints:

| Method/path | Contract |
| --- | --- |
| POST /api/payments/webhook/sepay | application/json + HMAC headers above; <=16000 body bytes accepted; 200 {"success":true} after commit; 400 malformed JSON/ID, 401 invalid authentication, 409 changed duplicate, 413 oversized body, 503 unconfigured/retryable persistence error. Other unexpected failures may return 500. |
| GET /api/orders/{id}/payment | JWT owner or ADMIN; 401 unauthenticated, 404 absent/nonowner. Fields: orderId (integer), paymentMethod, paymentStatus, orderStatus (strings), amount (JSON number VND), paymentCode (nullable string), expiresAt (nullable ISO local date-time, UTC+07 semantics), expired/payable (booleans), bankId/accountNumber/accountName (strings), vietQrUrl (nullable string). |
| GET /api/admin/payments/sepay/transactions?page=0&size=20 | ADMIN only; 401/403 otherwise. Spring Page JSON with content entries id, orderId (nullable), outcome, payload (JSON encoded as string), receivedAt (local date-time). Page clamped >=0, size 1..100, descending receivedAt/id. |

Existing order/confirm/refund paths remain. Banking alias normalizes to VIETQR. Banking total must be
positive integer VND. After expiry, paymentStatus remains PENDING, expired=true/payable=false, no QR.
Config/account details are not snapshotted: avoid account changes while payments remain pending.

## Findings and remaining limits

- Fixed during review: strict QR integer conversion could throw on historical fractional VIETQR orders,
  breaking order reads. VietQrService now returns null for nonpositive/fractional totals; regression test
  legacyFractionalTotalsDoNotBreakOrderReadsOrProduceRoundedQr covers this. New checkout still rejects them.
- MySQL and prod validate are locally verified, but production schema drift, migration lock duration,
  gateway delivery latency/load and actual SePay account settings are not verified.
- Transactions are processed synchronously; a long database lock wait may exceed SePay's 30s timeout.
  Retry/unique-key handling protects settlement; operational latency monitoring remains necessary.
- No provider sandbox/live call was made. Frontend banking UX and Admin PENDING styling need separate work.
- Secret scan of changed/new Backend files found only explicit test fixture secrets; production secret
  remains SEPAY_WEBHOOK_SECRET substitution. Account information in handover is user-provided configuration.
  Git diff --check passed; no Client/Admin diff. Original untracked files/caches were preserved.

## Final execution results

Full Backend suite with opt-in MySQL review enabled: **169 tests, 0 failures, 0 errors, 14 skipped**;
Maven exit 0, Java 17.0.21.1. 155 tests passed. The 14 skips belong to existing Stage8 OTP tests whose
own context still uses H2 and requires MySQL for those scenarios. No SePay test was skipped or blocked.

- SePayMySqlReviewTest: 12 passed (11 inherited payment scenarios plus prod/schema validation).
- SePayIntegrationTest on H2: 11 passed.
- SePayWebhookVerifierTest: 3 passed.
- VietQrServiceTest: 3 passed, including historical fractional-total regression.
- Remaining Backend tests ran in their existing isolated contexts; no production datasource was used.

Command from backend, with the documented Java 17 process environment:

```powershell
.\mvnw.cmd -o '-Dmaven.repo.local=C:\Users\admin\CoffeeShopApp\backend\target\sepay-maven-repository' '-Dsepay.mysql.review=true' test
```

Evidence: target/sepay-final-suite.log and fresh target/surefire-reports/TEST-*.xml.
target/sepay-final-suite-start.txt records the run start; totals exclude older stale reports.
Targeted MySQL confirmation also passed in target/sepay-mysql-review-final.log.
The temporary MySQL instance was shut down after verification; existing MySQL80 service remains running.
