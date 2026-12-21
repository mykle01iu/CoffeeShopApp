# Moc Mien Railway deployment notes

Stages 1 through 5 have not been deployed and no Railway database was accessed. Before rollout, back up MySQL, apply V2 through V7 in order to a disposable environment matching Railway's MySQL version, inspect backfills/foreign keys/unique constraints, and run the full Maven verification suite. V5 has no demo seeds and does not assign historical orders to a store or table.

Migration execution and production deployment are outside this change. Use the repository's existing Railway release procedure and environment variables; never put credentials in this document or source control. Rollback guidance is in `MOC_MIEN_DATABASE_SCHEMA.md`.

## Phase 5 deployment notes

V6 is the next migration after V5. Before deployment, apply V2 through V7 in order to a disposable MySQL database matching the target version, check utf8mb4 tier names, existing-user backfill, unique ledger keys, and all foreign keys, then run `mvn clean verify`. Existing orders remain without bean awards. Current checkout orders are UNPAID; no live earning is expected until a future payment integration marks an order PAID and invokes loyalty processing. Configure `LOYALTY_SPEND_PER_BEAN` if the default VND 10,000 spend unit should change. V6 was not executed against MySQL or Railway by this work.

## Phase 6 deployment notes

V7 is the next migration after V6. Before any rollout, apply V2 through V7 in order to disposable MySQL matching the target version. Verify campaign code normalization, UTF-8 text, wallet uniqueness, order snapshots, both directions of nullable order/wallet references, usage restoration, and indexes. V7 contains no voucher campaign seeds. No production database was contacted; no migration/deployment was performed. Do not enable campaigns until Admin configures them.

## Phase 8 deployment notes (partial)

V9/V10 are not to be applied to production from this environment. Required environment variables include `JWT_SECRET`, `JWT_EXPIRATION`, `OTP_HMAC_KEY`, `REFRESH_TOKEN_EXPIRATION_DAYS`, `EMAIL_SENDER` and optional SMTP variables `SMTP_ENABLED`, `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD`, `SMTP_AUTH`, `SMTP_STARTTLS`. Secret values must be stored in Railway variables, never in source/docs.

Do not set `EMAIL_SENDER=mock` in production. Missing SMTP production configuration should disable/fail email delivery rather than report a successful send. SMS provider credentials and a verified-phone flow are not included. The in-memory limiter is suitable for a single instance; running multiple instances requires a shared limiter and proxy/IP trust policy review.

## Stage 10 deployment limits

V13-V14 and V1-V12 require isolated MySQL 8 validation. V1 must not be rerun blindly. Refund is manual Admin confirmation, not a bank transfer. No production datasource/Railway environment was accessed.

For local Workbench execution, disable Safe Update temporarily only if a migration contains reviewed keyed `UPDATE`s and cannot execute under Safe Update; preferably add primary-key predicates and run in a disposable test database. Never disable Safe Update casually against production or active `coffee_shop`. V3 `default_user_id` is VIRTUAL on MySQL 8. V4 assumes `order_details.line_total` already exists and never overwrites it.
