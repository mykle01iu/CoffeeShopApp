# Moc Mien backend test report

## Verification

- `mvn clean verify` passed: 98 tests, 0 failures, 0 errors, 0 skipped.
- Spring integration tests use isolated H2 databases; no production datasource is used.
- Stage 4 coverage exercises all fulfillment-specific state routes, invalid transitions, ADMIN-only status updates, USER history ownership, mandatory Admin cancellation reason, store/table CRUD, unique per-store table numbers, QR resolve and invalid/inactive QR, wrong-store rejection, multiple active orders on one table, table state restoration, and concurrent order/table writes.
- Earlier phase coverage remains in place for product customization, profile/member codes, address CRUD/ownership/default concurrency, and Stage 3 checkout snapshots/idempotency.
- MySQL migration execution was not run because MySQL tools/server and Docker/Podman are unavailable.
- MySQL 8 local Workbench validation reported V2-V14 successfully run on an empty test database after manual V3/V4 fixes: V3 `default_user_id` was changed from STORED to VIRTUAL and V4 stopped adding/updating existing `order_details.line_total`. SHOW TABLES returned 31 tables. The test database had no business data; legacy-order/address backfill with real records was not validated.

## Operational boundary

V2 through V7 have not been applied to Railway or production. Validate V2 through V7 against disposable MySQL before deployment.


## Phase 5 coverage and outcome

Stage 5 adds integration coverage for membership/profile tier fields, unique member codes, QR generation and Admin resolution, member search, public/admin tier APIs, paid-completed earning and rounding, promotion, idempotency, redemption ledger behavior, Admin adjustment and authorization, non-negative balances, refund reversal, transaction rollback on ledger failure, and concurrent completion. Payment setup in these tests changes the persisted order status directly because no payment integration endpoint exists in this phase.

Full `mvn clean verify` passed: 84 tests, 0 failures, 0 errors. MySQL migration execution is unavailable in this environment because MySQL tools/server and Docker/Podman are unavailable. V2 through V8 remain unvalidated against a live disposable MySQL instance.

## Phase 6 coverage and outcome

Stage 6 integration tests cover Admin campaign CRUD and authorization, code normalization, claim ownership and duplicate prevention, expired/not-started windows, tier/minimum/first-order checks, PERCENT caps, FIXED, FREESHIP, FREE_ITEM base-price-only behavior, preview non-consumption, order snapshots, duplicate use rejection, bean redemption/idempotency and unchanged qualifying beans, insufficient balance, cancellation restoration/history, expiry visibility, failed checkout rollback, global usage caps, concurrent claims, concurrent competing checkouts, and loyalty earning with a free-shipping discount.

The test fixture marks persisted test orders PAID directly only to exercise existing loyalty qualification; no payment workflow or VietQR integration was added. Final full-suite result is recorded after `mvn clean verify`. V7 has not been run against MySQL because MySQL tools/server and Docker/Podman are unavailable.


## Phase 7 coverage and outcome

Phase 7 unit coverage verifies static VietQR image URL generation/configuration and manual Admin COD confirmation, including completed-order loyalty invocation and already-paid idempotency. No external gateway callback or live bank/VietQR account was contacted.

## Phase 8 coverage and outcome

Current full Maven result: 88 tests, 0 failures/errors/skipped. Existing login, role and Stage 1-7 regression coverage passed.

Stage8SecurityIntegrationTest adds 4 tests covering email/phone login compatibility, mock-sender password reset, refresh rotation/replay family revocation, and response/log secrecy. Profile unit tests cover blocking unverified profile phone changes.

The suite additionally verifies existing JWT/ADMIN behavior, but does not comprehensively automate every requested concurrency/expired-OTP/rate-limit/account-disable scenario. Replay family revocation has a REQUIRES_NEW committed revocation service. Mock sender is test-only/explicit; no real mail was sent. Real SMTP and SMS credentials/providers remain external.

## Phase 9 coverage and outcome

Stage9ContentNotificationIntegrationTest has 4 passing tests for unpublished post visibility, home response structure, USER denial to Admin content and Admin banner creation.

Stage10 adds app-config secret exposure and statistics authorization coverage, plus payment refund unit coverage. Full E2E and MySQL migration validation remain pending.

Added 3 unit tests: notification dedup (2) and active banner/popup window/priority (1). Notification trigger matrix and cross-user read APIs remain only partially covered.

Full phase 9 requested matrix (top-selling/refunds, notification triggers/read ownership/system-wide reads, device account-switching and push-no-credentials) is not fully automated yet. Firebase/FCM push is REST-only/disabled in this scope; no push success is simulated and no Firebase credentials are stored.
