# Moc Mien Backend Upgrade Progress

## Checklist

| Phase | Status | Summary |
|---|---|---|
| 1. Products | Complete | M/L, product/topping APIs, category-independent option flags, Admin-managed labels, and existing availability switch. |
| 2. Profile and addresses | Complete | Extended profile, unique member code, owner-scoped CRUD, and single-default concurrency protection. |
| 3. Orders | Complete | Server-priced checkout, snapshots, idempotency, preview, cancel, reorder, review, and Admin detail. |
| 4. Order state, stores and tables | Complete | Fulfillment-specific state machine/history, store/table CRUD, QR resolve and table-aware checkout. |
| 5. Loyalty | Complete | Tier/member fields, bean ledger, idempotent earn/adjust/reversal, Admin APIs and member QR lookup. |
| 6. Vouchers | Complete | Campaign CRUD, member wallet, bean redemption, checkout discounts, use limits, cancellation restore and audit history. |
| 7. Payment integration | Complete (manual/static VietQR) | COD/CASH/VIETQR lifecycle, static VietQR image URL, Admin payment confirmation and completed-paid bean earning. External gateway callback is outside this stage. |
| 8. Account security | Complete within Backend scope | Password/OTP/reset, refresh rotation/replay family revoke, change-password, email-change OTP, account disable, audit table/service, bounded in-memory rate limiting implemented; SMS provider and real SMTP credentials remain external dependencies. Direct profile phone changes are blocked pending verified-SMS flow. |
| 9. Home and notifications | Near complete | Banner/popup/post/Admin CRUD, public home/posts, notification REST/device/device API, disabled push provider, and notification triggers/dedup integrated; remaining end-to-end trigger matrix and refund/statistics limits. |
| 10. Admin and statistics | Partial/Backend core | Dashboard backward-compatible and report endpoints added; manual refund/app-config/static pages/migration V13-V14 implemented. End-to-end/local MySQL/OpenAPI/hand-over remain. |

## Work completed

- V2 adds M/L and topping configuration, product labels and per-product customization flags. Existing `available` remains the on-sale/in-stock switch. No ingredient inventory was added. Options are independent of category code.
- V3 adds profile fields, unique member code and addresses. Existing data is retained; ownership comes from JWT and one-default writes are serialized.
- V3/V4 MySQL 8 source migrations align with local Workbench fixes: `default_user_id` is VIRTUAL and V4 preserves existing `order_details.line_total` without add/update.
- V4 adds server-priced checkout snapshots and idempotency; legacy rows are retained and backfilled.
- V5 creates stores/tables and QR payloads without guessing store, table or fulfillment for historical orders.
- V6 adds configurable loyalty tiers, bean ledger and tier history. Existing members start at SEED with zero balances; historical orders earn no beans. Award requires PAID + COMPLETED. Current checkout has no payment confirmation endpoint.
- V7 adds voucher campaigns, owned wallet entries, usage and audit history. Admin can manage/gift campaigns; users claim codes or redeem beans. Preview is read-only; checkout recalculates and locks the selected voucher. One voucher applies per order. Cancellation returns an unexpired voucher to AVAILABLE and retains a RESTORED usage row. Tier discounts and automatic birthday/tier gifts remain inactive.
- Voucher pricing shares the existing order quote: PERCENT (capped), FIXED, delivery-only FREESHIP, and FREE_ITEM (one base product price; size/toppings stay payable). Bean redemption does not change qualifying beans. Expiry is checked at use and by a nightly job.
- API, schema, test and deployment documentation cover Phases 1 through 6. No Client/Admin files were edited.

## Verification and limits

- Targeted Stage 6 integration tests: 13 tests, 0 failures, 0 errors.
- Final `mvn clean verify` result is recorded after the full suite run.
- MySQL migration execution is unavailable because MySQL tools/server and Docker/Podman are unavailable. Validate V2 through V7 against disposable MySQL before deployment.
- No production database was contacted. No Railway deployment or Git commit/push was performed.

## Next work

Phase 10 Backend core is implemented. Validate V1-V14 and E2E flows against disposable MySQL; production is not connected. Phase 8/9 remaining checklists remain in scope for final project verification.
