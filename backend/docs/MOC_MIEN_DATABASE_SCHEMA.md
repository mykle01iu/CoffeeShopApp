# Má»™c MiÃªn database schema and migration

## Baseline and additions

Existing tables remain `users`, `products`, `categories`, `orders`, `order_details`, and `order_status_history`.

- V2 adds M/L/topping tables and product flags/options. Existing `available` is retained. It does not infer prices for existing products.
- V3 adds optional `birthday`, `gender`, `avatar_url`, a unique `member_code`, and the `addresses` table. Existing member codes are derived from existing user primary keys; existing profile/order data is retained.
- V3 stores a virtual generated `default_user_id` that is non-null only for a default address. Its unique key enforces at most one default address per user in MySQL. The virtual expression avoids the STORED generated-column foreign-key limitation reported on MySQL 8 test runs. The service also serializes writes by locking the owning user row.
- New tables use InnoDB and utf8mb4.

## Apply and rollback

1. Take and verify a MySQL backup: `mysqldump --single-transaction --routines --triggers <database> > backup.sql`.
2. Apply V2 through V7 in numeric order to a disposable MySQL database matching the target MySQL version.
3. Verify keys, generated-column behavior, foreign keys, Vietnamese text, order backfills, store/table CRUD, and QR constraints before any non-test rollout.
4. No migration has been applied to Railway or production by this work.

Rollback requires a new reviewed reverse migration after backup. V4/V5 rollback must preserve historical orders and should be performed only through a reviewed reverse migration. V3 rollback can remove profile data/member codes and addresses; V2 rollback can remove product labels/options and size/topping data. Do not drop data on production as a routine rollback. V6 rollback must preserve tier and bean transaction audit history; do not delete earned, adjusted, or reversal ledger rows as a routine rollback.

## Scope

No ingredient inventory is tracked. `available` remains the product on-sale/in-stock switch. V4 stores order option and topping snapshots.

## Phase 3 / V4 additions

V4 additively extends existing `orders` and `order_details` with order code, customer/fulfillment/payment/price/review/idempotency fields and item option snapshots. It creates `order_detail_toppings` to preserve topping names and prices. Existing rows receive deterministic `MM-LEGACY-{id}` codes, `subtotal=total_amount`, and `updated_at=created_at`; no old rows are deleted. V4 no longer adds or recalculates `order_details.line_total`: the database/test baseline must already provide that column. Run `precheck_order_checkout.sql`; if absent, stop and use a reviewed schema-specific pre-migration rather than overwriting existing amounts. V4 does not add foreign keys from historical address/store references because checkout stores address snapshots and stores are outside this phase.

Apply V2 through V7 to a disposable MySQL database matching the target version. Verify old-order backfills, table/store constraints, and snapshot CRUD before rollout. No migration has been applied to Railway or production.



## Phase 4 / V5 additions

V5 creates `stores` and `cafe_tables` with utf8mb4, unique store code, unique table number within a store, opaque unique QR payload, service status, indexes, and foreign keys. It adds nullable `store_name` and `table_id` to existing `orders`, plus store/table foreign keys. Existing order rows are not assigned stores or tables and their fulfillment is not inferred. Store/table deletion is protected in the API when order history references the row; deactivation uses `available=false`.

V5 has not been run against MySQL or Railway. Apply V2 through V7, in order, to a disposable MySQL instance matching the target and inspect constraints and order history before rollout. No seed store/table rows are included.



## Phase 5 / V6 loyalty additions

V6 creates `tiers`, `bean_transactions`, and `tier_history`; adds `tier`, `tier_since`, `bean_balance`, and `tier_qualifying_beans` to `users`; and widens `orders.beans_earned` to BIGINT. Existing users are assigned SEED with zero balances and `tier_since=users.created_at`. Existing orders do not receive bean awards.

The initial available tiers are SEED (0), SPROUT (30), GREEN_LEAF (200), and FLOWER (600 qualifying beans). Seeded multipliers are 1.0 and discounts/free shipping are zero until policy configuration. Bean ledger idempotency is unique per user and key. User-row locks serialize awards and adjustments. Tier history records automatic promotions. Refund reversals preserve original ledger rows and prevent a negative spendable balance.

`LOYALTY_SPEND_PER_BEAN` defaults to `10000.00`; `LOYALTY_BEAN_VOUCHER_VALUE_VND` defaults to `1000.00` for later voucher work. No production database was used. V6 has not been run on MySQL here; validate V2 through V7 in order on disposable MySQL before rollout.

## Phase 6 / V7 voucher additions

V7 creates `vouchers`, `user_vouchers`, `voucher_usages`, and `voucher_audit_logs`. It adds nullable voucher wallet and display snapshots to `orders`. Existing orders, member balances, and bean transactions remain untouched; V7 seeds no vouchers and issues nothing to historical accounts.

Voucher codes have a unique normalized uppercase value. Campaign date windows, enabled state, tier requirements, first-order rules, free product references, global/per-member usage limits, bean cost, and image URL are stored. A unique `(user_id,voucher_id)` wallet key prevents duplicate claims/gifts. Voucher and wallet row locks serialize claims, redemption, and checkout use; only one voucher can apply per order. Usage rows remain after cancellation and change to `RESTORED`, so the historical discount is retained while the active usage count is returned. Admin changes and wallet events are written to audit history.

`FREE_ITEM` requires an available product. Checkout only waives one unit's base price; selected size additions and toppings remain payable. `FREESHIP` only applies to a DELIVERY order that has an actual shipping fee. Bean redemption updates `bean_balance`, the REDEEM ledger, and wallet ownership in one transaction, without changing `tier_qualifying_beans`.

Rollback must use a reviewed reverse migration and preserve voucher audit/usage history and order snapshots. Do not drop history tables as routine rollback. V7 was not run against MySQL here; validate V2 through V7 in numeric order on a disposable MySQL instance before rollout.


## Phase 7 / V8 manual payment confirmation

V8 adds nullable `payment_confirmed_at`, `payment_confirmed_by`, `payment_reference`, and `payment_note` columns to `orders`. Existing payment and order rows remain unchanged. Confirmation is an additive audit record for manual COD/CASH/VietQR confirmation; it does not infer or backfill payment settlement.

Apply V2 through V8 in numeric order to a disposable MySQL instance matching the target version. No payment gateway callback or settlement table is included in this phase.

## Phase 8 / V9 account security additions

V9 adds `users.enabled`, `users.security_version`, `users.password_changed_at`, `refresh_tokens`, and `otp_codes`. Existing accounts receive enabled=true and security_version=0. Refresh token database values are SHA-256 hashes; OTP values are HMAC hashes. V9 is additive and must not be applied to production from this environment.

V10 adds `security_audit_logs`. It is an additive follow-up migration and must not be inserted into or modify V9 after V9 has been applied. Audit records intentionally exclude passwords, OTPs and tokens.

V11 adds banners, popups, posts, notifications, notification_reads and user_devices. It is additive and must be reviewed against MySQL before use. No seed campaign/banner/post or production notification is included.

V12 adds notification `event_key` (unique) and `audience_tier` to notifications. It is additive and must not modify V11 after application.

V13 adds refund audit fields and unique refund idempotency key to `orders`. V14 adds `app_config` and `pages` (when not already present). Both require disposable MySQL 8 validation; V1-V14 are not production-applied by this work.

## Local MySQL 8 migration validation notes

- V3's `default_user_id` generated column is `VIRTUAL`, not `STORED`, for MySQL 8 foreign-key compatibility.
- V4 does not add or update `order_details.line_total`. Legacy schemas lacking this column require an explicitly reviewed pre-migration; do not infer or overwrite historical amounts in V4.
- Workbench Safe Update can block keyed updates. Prefer primary-key/key predicates. If temporarily disabling Safe Update, use a disposable database and re-enable it immediately; never do this against active production or `coffee_shop`.
