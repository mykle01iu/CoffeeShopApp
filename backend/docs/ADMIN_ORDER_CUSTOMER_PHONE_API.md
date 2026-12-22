# Admin Order API: customer phone

## Authorization

Send an existing Admin JWT on both endpoints. `SecurityConfig` requires `ROLE_ADMIN` for `GET /api/orders/admin` and `GET /api/orders/admin/page`. A USER JWT, including one issued after phone login, receives HTTP 403. The response phone field is populated only by the Admin order service mappings; customer order endpoints return `customerPhone: null`.

There is no separate Admin order detail endpoint returning `OrderResponse` in the current backend. `/api/orders/{orderId}/history` returns status history, not order details.

## Get all Admin orders

`GET /api/orders/admin`

```http
Authorization: Bearer <ADMIN_JWT>
Accept: application/json
```

HTTP 200 response:

```json
[
  {
    "id": 125,
    "userId": 42,
    "customerName": "Nguyen Van A",
    "customerEmail": "customer@example.com",
    "status": "PENDING",
    "totalAmount": 79000.00,
    "createdAt": "2026-12-21T10:15:30",
    "items": [
      {
        "productId": 3,
        "productName": "Ca phe sua da",
        "unitPrice": 39000.00,
        "quantity": 2,
        "lineTotal": 78000.00
      }
    ],
    "customerPhone": "0912345678"
  },
  {
    "id": 124,
    "userId": 18,
    "customerName": "Legacy Customer",
    "customerEmail": "legacy@example.com",
    "status": "PENDING",
    "totalAmount": 25000.00,
    "createdAt": "2026-12-21T09:55:10",
    "items": [],
    "customerPhone": null
  }
]
```

## Get paginated Admin orders

`GET /api/orders/admin/page?page=0&size=20&sortBy=createdAt&direction=desc`

Optional filters: `status`, `fromDate`, `toDate` (`yyyy-MM-dd`). Requires the same Admin JWT.

HTTP 200 response uses Spring Data's page envelope; each item in `content` has the same fields as the array endpoint:

```json
{
  "content": [
    {
      "id": 125,
      "userId": 42,
      "customerName": "Nguyen Van A",
      "customerEmail": "customer@example.com",
      "status": "PENDING",
      "totalAmount": 79000.00,
      "createdAt": "2026-12-21T10:15:30",
      "items": [],
      "customerPhone": "0912345678"
    }
  ],
  "pageable": {"pageNumber": 0, "pageSize": 20, "sort": {"empty": false, "sorted": true, "unsorted": false}, "offset": 0, "paged": true, "unpaged": false},
  "last": true,
  "totalElements": 1,
  "totalPages": 1,
  "size": 20,
  "number": 0,
  "sort": {"empty": false, "sorted": true, "unsorted": false},
  "numberOfElements": 1,
  "first": true,
  "empty": false
}
```

If a user has no phone (legacy account), `customerPhone` is JSON `null`. All previous `OrderResponse` properties remain unchanged; `customerPhone` is appended.

## Data loading

Both Admin queries already fetch the user with `@EntityGraph`. The order detail collection uses Hibernate `FetchMode.SUBSELECT`: paginated response mapping loads details for the selected page in one secondary query rather than one query per order. Integration tests assert a bounded statement count and cover phone present/absent.

No database migration is required. This change does not alter schema or data.

## Verification

Full Maven `clean verify` completed successfully on this branch: **46 tests, 0 failures, 0 errors, 0 skipped**. Coverage includes the Admin array and page responses with phone present and absent, preservation of existing response fields, USER denial on both Admin order endpoints, and bounded SQL statements for collection loading.
