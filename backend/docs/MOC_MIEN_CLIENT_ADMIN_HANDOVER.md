# Mộc Miên Client/Admin handover

## Client

- Keep existing login fields; login response retains `token`, `name`, `email`, `role` and adds `refreshToken`.
- Use `GET /api/home`, `GET /api/posts`, `/api/me/notifications`, and `/api/me/devices`.
- Static content uses `imageUrl` URL; do not send Base64 or Railway filesystem paths.
- Phase 8/9 SMS/Firebase limitations remain.

## Admin

- Existing `/api/admin/statistics` fields remain and new dashboard fields are appended.
- Report routes:
  - `GET /api/admin/statistics/revenue`
  - `/orders`, `/products`, `/customers`, `/membership`, `/vouchers`, `/tables`
- `POST /api/orders/{id}/payment/refund` confirms full manual refund: `{"reason":"...","refundReference":"...","idempotencyKey":"..."}`.
- App config: `GET /api/app-config`, `GET /api/admin/app-config`, `PUT /api/admin/app-config`.
- Static pages: `GET /api/pages/{slug}`, `GET/POST/PUT /api/admin/pages`.
- Admin routes require ROLE_ADMIN.
