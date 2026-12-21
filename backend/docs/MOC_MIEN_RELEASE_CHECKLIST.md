# Mộc Miên backend release checklist

- Confirm branch and base commit; do not deploy or push from this workspace.
- Apply V1-V14 only to an isolated disposable MySQL 8 database matching target settings; never `coffee_shop` production.
- Verify V1 is not re-run blindly; production V1 must be confirmed before later migrations.
- Review V11-V14 against target MySQL, foreign keys, utf8mb4, defaults, nullable columns and indexes.
- Configure `JWT_SECRET`, `OTP_HMAC_KEY`, database variables and optional SMTP; never commit secrets.
- Confirm SMS/Firebase providers remain disabled when credentials are unavailable.
- Run `mvn clean verify`.
- Verify real SMTP/SMS/Firebase and payment-bank settlement are outside this Backend scope.
- Verify static pages were reviewed and `review_confirmed=true` only after approval.
- Confirm refund is a manual Admin acknowledgement, not an automatic bank transfer.
