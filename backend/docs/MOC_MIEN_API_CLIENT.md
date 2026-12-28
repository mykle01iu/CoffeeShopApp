# Má»™c MiÃªn Client API

> Payment update: new VIETQR/Banking orders use PENDING and SePay automatic settlement. See [SePay API and configuration](SEPAY_PAYMENT_HANDOVER.md); it supersedes the older static/manual VietQR descriptions below. COD/CASH behavior is unchanged.

Base URL production (documentation only): `https://backend-production-25e0f37a.up.railway.app`. All amounts are decimal VND values. Existing product and profile fields are retained.

## Products

`GET /api/products`, `GET /api/products/{id}`, and `GET /api/products/search` return legacy product fields plus `isNew`, `isBestseller`, `sizes`, `toppings`, and `customizationOptions`. Search retains its Spring `Page` envelope and existing query parameters.

```json
{
  "id": 12,
  "name": "CÃ  phÃª sá»¯a Ä‘Ã¡",
  "price": 35000.00,
  "category": "COFFEE",
  "available": true,
  "isNew": true,
  "isBestseller": false,
  "sizes": [{"id": 31, "size": "M", "priceAddition": 0.00}],
  "toppings": [{"id": 4, "name": "TrÃ¢n chÃ¢u", "price": 5000.00}],
  "customizationOptions": {
    "supportsSize": true,
    "supportsToppings": true,
    "sugarPercentages": [0, 25, 50, 75, 100],
    "iceLevels": ["NONE", "LESS", "NORMAL"],
    "temperatures": ["HOT", "COLD"]
  }
}
```

`price` remains the legacy base price. Selected size price is `price + priceAddition`; no L price is inferred. Only M and L can be configured. `available` remains the existing on-sale/in-stock switch. Sugar, ice, and temperature options are configured per product and do not depend on category code. `GET /api/products/toppings` returns currently available toppings.

Option selections are accepted by order preview and checkout below and are stored as order snapshots.

## Profile

`GET /api/users/me` and `PUT /api/users/me` retain `id`, `name`, `email`, `phone`, `role`, and `createdAt`, and add `birthday`, `gender`, `avatarUrl`, and `memberCode`. Existing email/phone login, JWT, and roles remain unchanged. PUT accepts the old `name` and `phone` plus optional `birthday` (`YYYY-MM-DD`), `gender` (`MALE`, `FEMALE`, `OTHER`, `PREFER_NOT_TO_SAY`), and `avatarUrl` (HTTP/HTTPS; empty string clears it).

## Addresses

All endpoints require the caller's JWT and derive ownership from its identity:

- `GET /api/me/addresses`
- `POST /api/me/addresses`
- `PUT /api/me/addresses/{id}`
- `DELETE /api/me/addresses/{id}`
- `PATCH /api/me/addresses/{id}/default`

Create/update JSON fields are `label` (`HOME`, `WORK`, `OTHER`), `customLabel`, `receiverName`, `receiverPhone`, `street`, `ward`, `district`, `province`, optional `detail`, `latitude`, `longitude`, and optional `isDefault`. `customLabel` is required for `OTHER`. Vietnam phone numbers are normalized and stored in domestic `0xxxxxxxxx` form. First address becomes default unless another address is already saved. At most one address per user can be default.

```json
{
  "label": "HOME",
  "receiverName": "Nguyá»…n Thá»‹ Mai",
  "receiverPhone": "+84912345678",
  "street": "12 ÄÆ°á»ng LÃª Lá»£i",
  "ward": "PhÆ°á»ng Báº¿n NghÃ©",
  "district": "Quáº­n 1",
  "province": "ThÃ nh phá»‘ Há»“ ChÃ­ Minh",
  "detail": "Táº§ng 2",
  "latitude": 10.7769,
  "longitude": 106.7009,
  "isDefault": true
}
```

## Orders and checkout (Phase 3)

**Shipping/quote contract update (2026-12-25):** new orders and reorders require
`X-Confirmed-Shipping-Fee` and `X-Confirmed-Total-Amount` headers containing the amounts the customer confirmed.
Missing confirmation returns 409 `QUOTE_CONFIRMATION_REQUIRED`; changed amounts return 409 `QUOTE_CHANGED`.
Both include the current preview in `quote`. Display it and obtain explicit confirmation before retrying with
the same body/key and updated headers. Old clients must integrate this before rollout.
See [Shipping config and quote confirmation handover](SHIPPING_CONFIG_SYNC_HANDOVER.md) for examples,
reorder handling, idempotency and compatibility limits.

- `POST /api/orders/preview` calculates a quote without creating an order.
- `POST /api/orders` creates an order. Send an `Idempotency-Key` header (1 to 100 printable characters); repeating the same key and payload for the same user returns the same order. Reusing the key for another payload returns 409.
- `GET /api/orders/my`, `GET /api/orders/my/page`, and `GET /api/orders/my/{id}` list or read only the signed-in user's orders.
- `POST /api/orders/my/{id}/cancel` cancels a PENDING order. Optional body: `{ "reason": "Changed my mind" }`.
- `POST /api/orders/my/{id}/reorder` recalculates old selections at current server prices and requires an idempotency key for extended checkout options.
- `POST /api/orders/my/{id}/review` accepts `{ "rating": 1..5, "comment": "Optional text" }`; a completed order can be reviewed once.

Checkout request example:

```json
{
  "items": [{"productId": 12, "quantity": 1, "size": "M", "toppingIds": [4], "sugarLevel": 50, "iceLevel": "LESS", "temperature": "COLD", "warmUp": false}],
  "fulfillment": "DELIVERY", "addressId": 8, "shipNote": "Ring bell", "paymentMethod": "VIETQR", "note": "Call on arrival"
}
```

`fulfillment` supports `DELIVERY`, `PICKUP`, and `DINE_IN`; omitted fulfillment defaults to `PICKUP`. Delivery requires an address belonging to the caller. Receiver name, normalized phone, and the full address are copied into the order so later edits do not change the receipt. Pickup and dine-in reject address IDs. Dine-in store and table validation, plus QR lookup, are defined in the Phase 4 section below.

Prices come from current server product, size, and assigned topping records. A sized product requires an available configured size (M or L); products without size records reject a size. Custom options are validated against per-product capabilities, regardless of category. Duplicate product lines are allowed. Delivery pricing comes from `app_config` via the Admin config API; absent values default to VND 15,000 below VND 99,000 subtotal. At or above the threshold shipping is free; pickup/dine-in fee is always zero. Zero config values are valid and negative values are rejected. Changes apply to new quotes/orders immediately, while saved orders retain their snapshots. The old shipping environment overrides are no longer used. Voucher discounts and bean earning retain the Phase 5/6 rules below. `CASH`, `COD`, and `VIETQR` all begin as `UNPAID`.

Order responses preserve legacy fields (`id`, `userId`, `customerName`, `customerEmail`, `status`, `totalAmount`, `createdAt`, `items`, `customerPhone`) and add order code, fulfillment/address snapshots, server totals, payment state, notes, and item option/topping snapshots. `lineTotal` includes selected size, toppings, and quantity. Historical snapshots remain unchanged after catalog or address edits.



## Stores and tables (Phase 4)

Public store and table APIs:

- `GET /api/stores` lists available stores; `GET /api/stores/{id}` returns an available store.
- `GET /api/stores/{storeId}/tables` lists enabled tables for an available store.
- `GET /api/tables/resolve?code=MM%3ATABLE%3A<32-hex>` resolves a QR payload and returns only `tableId`, `storeId`, `storeName`, `tableNumber`, `tableName`, `capacity`, and `serviceStatus`. It never returns orders or customer data. A disabled table/store cannot be resolved; an OCCUPIED table can be used for another order.

Example resolve response:

```json
{"tableId": 18, "storeId": 3, "storeName": "Moc Mien District 1", "tableNumber": "A1", "tableName": "Window", "capacity": 4, "serviceStatus": "AVAILABLE"}
```

The QR payload is generated by Backend as `MM:TABLE:<opaque UUID hex>`; it contains no token or personal data.

`PICKUP` requires an available, open `storeId` when fulfillment is explicitly supplied. For compatibility, legacy checkout requests that omit fulfillment retain the previous default pickup behavior without requiring a store. `DINE_IN` requires an available, open `storeId` and exactly one of `tableId` or `tableCode`; a QR payload from resolve can be passed as `tableCode`. The selected table must belong to that store and be enabled. Backend stores `storeId`, `storeName`, `tableId`, and canonical `tableNo` snapshots. Neither pickup nor dine-in has a delivery fee. Existing DELIVERY address and fee rules remain.

A table becomes `OCCUPIED` after a dine-in order is saved. Multiple active orders may refer to that table. It becomes `AVAILABLE` once no order on it is active, unless `available=false`, in which case it is `INACTIVE`. Existing orders with no fulfillment remain unknown; no fulfillment is inferred or backfilled.

## Order status lifecycle

Admin updates continue to use `PUT /api/orders/{id}/status` and history remains at `GET /api/orders/{id}/history`. Only ADMIN can update status; users can read only their own history. Status update body is `{ "status": "CONFIRMED" }`. Admin cancellation requires `{ "status": "CANCELLED", "reason": "Reason text" }`.

For DELIVERY: `PENDING -> CONFIRMED -> PREPARING -> DELIVERING -> COMPLETED`.
For PICKUP and DINE_IN: `PENDING -> CONFIRMED -> PREPARING -> READY -> COMPLETED`.
Admin can cancel an active order with a reason. COMPLETED and CANCELLED are terminal. Legacy orders without fulfillment retain the previous `PENDING -> PREPARING -> COMPLETED` path and are not assigned a new fulfillment.


## Loyalty membership (Phase 5)

- `GET /api/me/membership` returns the signed-in member's code, QR payload, bean balance, tier progress, and current tier benefits.
- `GET /api/me/beans/history?page=0&size=20` returns only that member's paged bean ledger, newest first.
- `GET /api/tiers` lists available tiers and their currently configured benefits.

Example membership response:

```json
{"memberCode":"MM0123456789AB","memberQrContent":"MM:MM0123456789AB","beanBalance":42,"tierQualifyingBeans":42,"tier":"SPROUT","tierName":"Chồi Non","nextTier":"GREEN_LEAF","nextTierName":"Lá Xanh","beansToNext":158,"progress":0.2333,"tierSince":"2026-12-21T10:00:00","benefits":{"earnMultiplier":1.0000,"discountPercent":0,"freeShipPerMonth":0}}
```

Beans accrue only when an order is `COMPLETED` and `PAID`. Earned beans are the floor of eligible spend divided by `LOYALTY_SPEND_PER_BEAN` (default VND 10,000), multiplied by the configured current tier multiplier. Eligible spend is subtotal less discounts; shipping is excluded. Current checkout has no payment confirmation endpoint and creates `UNPAID` orders, so it does not award beans yet. A future payment integration must invoke the loyalty service when an order becomes eligible. Historical orders are not awarded during migration.

Member QR content is `MM:<memberCode>` and contains no personal data. It is an identifier for staff lookup, not proof of identity or authorization.

Example ledger page entry (page envelope fields depend on Spring Data pagination):

```json
{"id":81,"orderId":42,"amount":15,"balanceBefore":27,"balanceAfter":42,"type":"EARN","referenceId":"42","note":"Order completed","performedBy":"SYSTEM","createdAt":"2026-12-21T10:30:00"}
```

## Vouchers and promotions (Phase 6)

Authenticated member routes:

- `GET /api/me/vouchers?status=AVAILABLE&page=0&size=20` lists only the signed-in member's wallet. Status is `AVAILABLE`, `USED`, `EXPIRED`, or `REVOKED`.
- `GET /api/me/vouchers/{id}` returns a wallet entry owned by the caller; another member's ID returns 404.
- `POST /api/me/vouchers/claim` claims a campaign code: `{"code":"WELCOME10"}`. Codes are trimmed and case-normalized. A voucher with `beanCost` greater than zero cannot be claimed by code; it must be redeemed with beans.
- `GET /api/vouchers/redeemable` lists bean-redeemable vouchers with `eligible` and `ineligibleReason`.
- `POST /api/me/vouchers/redeem` requires `Idempotency-Key` and body `{"voucherId":12}`. It deducts spendable beans and creates a wallet entry in one transaction; qualifying beans do not change.

Wallet response example:

```json
{"userVoucherId":41,"voucherId":12,"code":"WELCOME10","title":"Welcome 10%","description":"For a first order","imageUrl":"https://cdn.example.test/vouchers/welcome.png","type":"PERCENT","value":10.00,"maxDiscount":30000.00,"minOrder":50000.00,"beanCost":0,"tierRequired":null,"startAt":"2026-12-01T00:00:00","expiresAt":"2026-12-31T23:59:59","status":"AVAILABLE","source":"CODE","usedOrderId":null,"eligible":true,"ineligibleReason":null,"claimedAt":"2026-12-21T10:00:00","usedAt":null}
```

Apply one wallet voucher to order preview or checkout by adding `userVoucherId` to the existing request. For example:

```json
{"items":[{"productId":12,"quantity":1}],"fulfillment":"DELIVERY","addressId":8,"paymentMethod":"CASH","userVoucherId":41}
```

Preview returns the existing server-calculated `subtotal`, `shippingFee`, `discountAmount`, and `totalAmount`, plus `userVoucherId`, `voucherCode`, `voucherTitle`, and `voucherType`. Preview does not consume the voucher. Checkout recalculates and locks the voucher, records its snapshot in the order, and marks it used atomically. A retry with the same order idempotency key returns the prior order.

`PERCENT` applies to item subtotal and respects `maxDiscount`; `FIXED` is capped by item subtotal; `FREESHIP` requires a DELIVERY order with a positive shipping fee and is capped by the configured value/max discount and actual fee; `FREE_ITEM` requires the selected product in the order and discounts one unit's base price only. The client still chooses size/toppings; those additions remain payable. Minimum order, tier and first-order conditions are checked server-side. Tier discounts are not activated.

A valid order cancellation restores the wallet voucher if the campaign is still active. The usage row is retained as `RESTORED`; bean cost spent to redeem the voucher is not automatically refunded. Expiry is checked during claim/use and by the nightly expiry job.

## Static VietQR and payment status (Phase 7)

Checkout continues to accept `CASH`, `COD`, and `VIETQR` and creates `UNPAID` payment status. When VietQR static account settings are configured, an order response with `paymentMethod=VIETQR` includes `vietQrUrl`, built from the VietQR public image endpoint using order code and total amount.

Static VietQR requires `VIETQR_BANK_ID`, `VIETQR_ACCOUNT_NO`, optional `VIETQR_TEMPLATE` (default `compact2`), and optional `VIETQR_ACCOUNT_NAME`. Missing account settings return `vietQrUrl=null`; no QR provider callback or automatic settlement is included. COD and VietQR settlement is confirmed by ADMIN through the payment confirmation route documented in `MOC_MIEN_API_ADMIN.md`.

## Account security (Phase 8 partial)

- `POST /api/auth/forgot-password` accepts email or normalized phone and always returns a non-disclosing response.
- `POST /api/auth/reset-password` accepts identifier, 6-digit OTP and new password.
- `POST /api/me/change-password` requires JWT and verifies the current password.
- `POST /api/auth/refresh` rotates refresh tokens; `POST /api/auth/logout` revokes the corresponding family.
- Login response retains `token`, `name`, `email`, `role` and adds `refreshToken`.
- Password reset/change and account disable increment security version; old access tokens are rejected.
- Email delivery is optional. Brevo can be enabled with `BREVO_ENABLED=true` and Railway
  Brevo variables; existing SMTP configuration remains supported. Mock is test/development
  only and must not be enabled in production.

Email change endpoints:

- `POST /api/me/email/change/request` requires JWT and `{ "newEmail": "...", "currentPassword": "..." }`.
- `POST /api/me/email/change/confirm` requires JWT and `{ "newEmail": "...", "otp": "123456" }`.
- Email OTP is sent to the new address; successful change revokes sessions and increments security version.

Phone changes through `PUT /api/users/me` are rejected. SMS provider integration is pending and no phone ownership claim is made. Direct profile phone updates must not be used as a verified-phone flow.

## Home, posts and notifications (Phase 9 partial)

- `GET /api/home` is public and returns active banners/popup, categories, new/best/top/recommended/featured products and active promotion/event/news posts.
- `GET /api/posts?type=NEWS|EVENT|PROMOTION&page=0&size=20` and `GET /api/posts/{slug}` expose only published available posts.
- `GET /api/me/notifications?page=0&size=20`, unread-count, read and read-all routes require JWT.
- `POST /api/me/devices` registers `{ "fcmToken": "...", "platform": "ANDROID" }`; `DELETE /api/me/devices/{id}` deactivates it for the authenticated owner.
- FCM push is not enabled; REST notifications remain available. Missing Firebase credentials must not be represented as successful push.

Notifications are deduplicated by a server `event_key`. Notification visibility includes personal notifications and system notifications eligible for the member tier. Read status is per user.

## Stage 10 public app config and pages

- `GET /api/app-config` returns public store/application settings; secrets are never included.
- `GET /api/pages/{slug}` returns available static pages. Legal content must be marked by Admin review before production use.
