# Mộc Miên Client/Admin handover

> Payment update: new VIETQR/Banking orders use PENDING and SePay automatic settlement. See [SePay API and configuration](SEPAY_PAYMENT_HANDOVER.md); it supersedes the older static/manual VietQR descriptions below. COD/CASH behavior is unchanged.

## Client

- Shipping update (2026-12-25): all new orders/reorders need `X-Confirmed-Shipping-Fee` and
  `X-Confirmed-Total-Amount`. Handle 409 `QUOTE_CHANGED` / `QUOTE_CONFIRMATION_REQUIRED` by displaying
  `quote` and asking the customer to confirm before retry. This needs Client integration before Backend rollout.
  See [full contract, test results and production read-only verification](SHIPPING_CONFIG_SYNC_HANDOVER.md).

- Keep existing login fields; login response retains `token`, `name`, `email`, `role` and adds `refreshToken`.
- Use `GET /api/home`, `GET /api/posts`, `/api/me/notifications`, and `/api/me/devices`.
- Static content uses `imageUrl` URL; do not send Base64 or Railway filesystem paths.
- Phase 8/9 SMS/Firebase limitations remain.
- Password-reset and email-change OTP API contracts are unchanged. OTP expiry and resend
  policy are backend-configured; see `BREVO_EMAIL_CONFIGURATION.md` and
  `MAILJET_EMAIL_CONFIGURATION.md` for Railway variables.
- Client/Admin must not configure or log Mailjet or Brevo credentials.

## Admin

- Existing `/api/admin/statistics` fields remain and new dashboard fields are appended.
- Report routes:
  - `GET /api/admin/statistics/revenue`
  - `/orders`, `/products`, `/customers`, `/membership`, `/vouchers`, `/tables`
- `POST /api/orders/{id}/payment/refund` confirms full manual refund: `{"reason":"...","refundReference":"...","idempotencyKey":"..."}`.
- App config: `GET /api/app-config`, `GET /api/admin/app-config`, `PUT /api/admin/app-config`.
- Shipping pricing uses `app_config` immediately after successful save; defaults 15000.00/99000.00,
  zero valid, negatives rejected. Preserve the full config in PUT. Existing order fees stay unchanged.
- Static pages: `GET /api/pages/{slug}`, `GET/POST/PUT /api/admin/pages`.
- Admin routes require ROLE_ADMIN.
