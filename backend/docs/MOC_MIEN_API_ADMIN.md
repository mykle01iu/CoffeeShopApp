# Má»™c MiÃªn Admin API

> Payment update: new VIETQR/Banking orders use PENDING and SePay automatic settlement. See [SePay API and configuration](SEPAY_PAYMENT_HANDOVER.md); it supersedes the older static/manual VietQR descriptions below. COD/CASH behavior is unchanged.

All routes below require an ADMIN bearer JWT. Amounts are decimal VND values.

## Shipping configuration (2026-12-25)

`GET/PUT /api/admin/app-config` and OrderService now share `app_config` (`id=1`).
`shippingFee` and `freeShippingThreshold` default to 15000.00/99000.00 when absent/null;
zero is valid, negative or out-of-range values return 400. Save the full config returned by GET
with edited fields (PUT is replacement, not PATCH). Successful writes apply immediately to new
quotes/orders without restart; existing order snapshots stay unchanged. Old shipping environment
overrides no longer apply. Anonymous requests return 401 and non-admin requests return 403.
The public `GET /api/app-config` uses the same effective values.

New orders/reorders require client price confirmation and can return 409 with a refreshed quote.
See [Shipping config and quote confirmation handover](SHIPPING_CONFIG_SYNC_HANDOVER.md).

## Toppings

- `GET /api/admin/toppings`
- `GET /api/admin/toppings/{id}`
- `POST /api/admin/toppings`
- `PUT /api/admin/toppings/{id}`
- `DELETE /api/admin/toppings/{id}` (only when no product uses it)

Create JSON: `{ "name": "TrÃ¢n chÃ¢u", "description": "Topping", "price": 5000.00, "available": true }`.
Price must be 0 through 99999999.99, with at most two decimal places. Set `available=false` to hide a topping while preserving assignments.

## Product sizes and topping assignments

- `GET /api/admin/products/{productId}/sizes`
- `POST /api/admin/products/{productId}/sizes` with `{ "size": "M", "priceAddition": 0.00 }`
- `PUT /api/admin/products/sizes/{sizeId}` with the same fields; omitted values remain unchanged
- `DELETE /api/admin/products/sizes/{sizeId}`
- `GET /api/admin/products/{productId}/toppings`
- `POST /api/admin/products/{productId}/toppings` with `{ "toppingId": 4 }`
- `DELETE /api/admin/products/{productId}/toppings/{toppingId}`

Only M/L are accepted, once per product. `priceAddition` is added to the legacy product price. Duplicate assignments return 409; invalid input returns 400 and missing records return 404.

## Product labels and options

The existing `POST /api/products` and `PUT /api/products/{id}` accept optional `isNew`, `isBestseller`, `available`, `supportsSugar`, `supportsIce`, and `supportsTemperature` alongside the old request fields. Omitted fields in updates remain unchanged. `available` remains the on-sale/in-stock switch. Size and topping support is exposed from configured records. These options can be used by products in any category.

## User profile and addresses

`PUT /api/users/me` retains `name` and `phone` and accepts optional `birthday`, `gender`, and `avatarUrl`; its response keeps all existing fields and adds the new profile fields plus `memberCode`.

Clients manage addresses through `/api/me/addresses`; see `MOC_MIEN_API_CLIENT.md` for request JSON. The API derives ownership from JWT and accepts no user ID in the body. Existing `/api/admin/statistics` remains unchanged.

## Order details (Phase 3)

- `GET /api/orders/admin/{id}` returns a full order by numeric ID.
- `GET /api/orders/admin/by-code/{orderCode}` returns a full order by code.

Both routes require ADMIN. The response keeps existing order and item fields, and includes customer and delivery snapshots, fulfillment, pricing breakdown, payment state, notes, ratings, and item option/topping snapshots. Existing admin order list and paged search remain available. Status transitions follow the Stage 4 state machine documented below.

## Stores and cafe tables (Phase 4)

Store endpoints (ADMIN bearer JWT): `GET /api/admin/stores`, `POST /api/admin/stores`, `PUT /api/admin/stores/{id}`, `DELETE /api/admin/stores/{id}`. Store request example:

```json
{"code":"HCM-Q1","name":"Moc Mien District 1","address":"12 Le Loi, District 1","phone":"0912345678","openingTime":"07:00:00","closingTime":"22:00:00","isOpen":true,"available":true}
```

Table endpoints (ADMIN bearer JWT): `GET /api/admin/tables?storeId=3&available=true&serviceStatus=AVAILABLE`, `POST /api/admin/tables`, `PUT /api/admin/tables/{id}`, `DELETE /api/admin/tables/{id}`, and `GET /api/admin/tables/{id}/orders`. Create/update body:

```json
{"storeId":3,"tableNumber":"A1","tableName":"Window","capacity":4,"available":true}
```

The response includes Backend-generated `qrCode` such as `MM:TABLE:0123456789ABCDEF0123456789ABCDEF`, plus `serviceStatus` (`AVAILABLE`, `OCCUPIED`, `INACTIVE`). Table numbers are unique within each store. Store/table rows with order history cannot be hard-deleted; set `available=false` to stop use. The Client scan contract and minimal resolve response are documented in `MOC_MIEN_API_CLIENT.md`.

## Order state machine (Phase 4)

`PUT /api/orders/{id}/status` remains the Admin status endpoint. Allowed routes depend on the saved fulfillment:

- DELIVERY: `PENDING -> CONFIRMED -> PREPARING -> DELIVERING -> COMPLETED`.
- PICKUP/DINE_IN: `PENDING -> CONFIRMED -> PREPARING -> READY -> COMPLETED`.

Admin may transition an active order to `CANCELLED` only with a nonblank reason up to 500 characters. COMPLETED and CANCELLED are terminal. Status row locking serializes concurrent updates. `GET /api/orders/{id}/history` is unchanged: Admin may read all; USER may read their own only. Each event stores old/new state, actor identity, and timestamp. Historical rows without fulfillment retain the prior lifecycle; no fulfillment is guessed.

Admin order details now include `storeName`, `storeId`, `tableId`, and table number snapshots along with existing line items, options, prices, total, order code, and status.


## Membership and loyalty administration (Phase 5)

All routes below require ADMIN.

- `GET /api/admin/members?search=MM0123456789AB&tier=SPROUT&page=0&size=20` searches by name, email, phone, member code, or tier.
- `GET /api/admin/members/{memberCode}` reads member balances and tier.
- `GET /api/admin/members/resolve?code=MM%3AMM0123456789AB` resolves a member QR payload to the same admin member summary. QR is lookup data, not an authorization credential.
- `GET /api/admin/members/{memberCode}/beans/history?page=0&size=20` reads the member ledger.
- `POST /api/admin/members/{memberCode}/beans` adjusts spendable beans. Supply a unique `Idempotency-Key` header and body `{"amount":5,"reason":"Manual correction"}`. Amount is signed, cannot be zero, and a debit cannot make the spendable balance negative. Every change is recorded with actor, reason, and resulting balance. Adjustments do not change tier qualifying beans.
- `GET /api/admin/tiers` lists tier policies; `PUT /api/admin/tiers/{id}` updates a tier's threshold and benefits. Thresholds are unique and SEED remains the zero threshold.

Order earning and refund reversal are idempotent ledger operations. Reversals retain ledger history, reduce qualifying beans, and cap the spendable debit at the remaining balance. No redemption endpoint is exposed in this phase.

Admin adjustment request and response:

```http
POST /api/admin/members/MM0123456789AB/beans
Authorization: Bearer <admin-jwt>
Idempotency-Key: correction-20261221-001
Content-Type: application/json
```

```json
{"amount":5,"reason":"Manual correction"}
```

```json
{"id":81,"orderId":null,"amount":5,"balanceBefore":18,"balanceAfter":23,"type":"ADJUST","referenceId":null,"note":"Manual correction","performedBy":"admin@example.test","createdAt":"2026-12-21T10:30:00"}
```

Tier update request example:

```json
{"name":"Chồi Non","minBeans":30,"keepBeans":30,"earnMultiplier":1.0000,"discountPercent":0,"freeShipPerMonth":0,"description":"Configured threshold; benefits await policy approval","available":true}
```

`GET /api/admin/tiers` and the PUT response return tier `id`, `code`, `name`, thresholds, multiplier, discount, monthly free-shipping allowance, description, sort order, availability, and timestamps. The admin member summary includes `memberCode`, `tier`, `tierSince`, `beanBalance`, and `tierQualifyingBeans`.

## Payment confirmation (Phase 7)

- `POST /api/orders/{id}/payment/confirm` confirms `CASH`, `COD`, or `VIETQR` as `PAID`. The route requires an ADMIN bearer JWT.
- Optional body: `{"reference":"COD-REF-001","note":"Customer paid on delivery"}`. Reference and note are audit fields only.
- Repeating confirmation for an already `PAID` order is idempotent.
- If the order is already `COMPLETED`, confirming payment triggers existing paid-completed loyalty earning. Otherwise earning remains triggered by the completed-order status transition.
- Unsupported payment methods or non-`UNPAID` states return 400/409.

No external VietQR gateway/callback is included in this stage. Static VietQR is generated from environment configuration and Admin performs manual confirmation.

## Home and notification administration (Phase 9 partial)

Admin routes require ROLE_ADMIN:

- `/api/admin/banners`, `/api/admin/popups`, `/api/admin/posts` CRUD.
- `/api/admin/notifications` list/send. Send target supports ALL, USER and TIER request fields.

No production seed is created. Image fields are URLs (prefer HTTPS), not Base64 or Railway filesystem uploads.

## Stage 10 statistics, refund and app config

- Existing `GET /api/admin/statistics` remains compatible; new fields are appended.
- Reports: `GET /api/admin/statistics/revenue|orders|products|customers|membership|vouchers|tables`.
- Revenue filters: `fromDate`, `toDate`, `storeId` where supported.
- Manual full refund: `POST /api/orders/{id}/payment/refund` with `{reason,refundReference,idempotencyKey}`. ROLE_ADMIN only; does not transfer money.
- `GET/PUT /api/admin/app-config`.
- Static page admin: `GET/POST/PUT /api/admin/pages`.

## Account security (Phase 8 partial)

Phase 8 preserves USER/ADMIN roles. Disabled accounts cannot authenticate and JWT access is rejected. Refresh families are revoked on password reset/change and account disable. Email/phone change confirmation, SMS ownership verification and security audit logging are not implemented; SMS ownership must not be represented as verified by this backend until an SMS provider is integrated.

## Voucher administration (Phase 6)

All endpoints below require ADMIN:

- `GET /api/admin/vouchers?search=welcome&available=true&page=0&size=20`
- `GET /api/admin/vouchers/{id}`
- `POST /api/admin/vouchers`
- `PUT /api/admin/vouchers/{id}`
- `DELETE /api/admin/vouchers/{id}` disables the campaign and retains its wallet, usage, and audit history.
- `GET /api/admin/vouchers/{id}/usage` includes used and restored order history.
- `POST /api/admin/vouchers/gift` grants a voucher with source `ADMIN_GIFT`; body: `{"memberCode":"MM0123456789AB","voucherId":12}`.

Create/update request example:

```json
{"code":"WELCOME10","title":"Welcome 10%","description":"For a first order","imageUrl":"https://cdn.example.test/vouchers/welcome.png","type":"PERCENT","value":10,"maxDiscount":30000,"minOrder":50000,"startAt":"2026-12-01T00:00:00","endAt":"2026-12-31T23:59:59","usageLimit":1000,"usageLimitPerUser":1,"beanCost":0,"tierRequired":null,"firstOrderOnly":true,"freeProductId":null,"available":true}
```

The response includes the normalized uppercase `code`, all campaign fields, and timestamps. `type` supports `PERCENT`, `FIXED`, `FREESHIP`, and `FREE_ITEM`. Percentage values must be above 0 and at most 100; monetary values and bean cost cannot be negative; `endAt` must follow `startAt`; `FREE_ITEM` requires an existing available product. `imageUrl`, when supplied, must be HTTP or HTTPS. Important Admin changes, gifts, claims, redemptions, and cancellations are audited.

Birthday and tier gift source values are reserved, but no automatic gift program or voucher campaign is activated by this phase. No demo campaign is seeded.
