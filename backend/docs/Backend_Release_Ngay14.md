# CoffeeShopApp - Backend Release v1.0 (Ngày 14)

**Ngày kiểm tra:** 20/12/2026. **Phạm vi:** Backend Spring Boot, MySQL, REST API, JWT, Railway.
**Nhánh:** backend/final-release, base develop d249342. Đây là hồ sơ release đang chờ hoàn tất các gate, chưa phải xác nhận đã release v1.0.

## 1. Kết quả kiểm tra thực tế

| Hạng mục | Kết quả | Ghi chú |
|---|---|---|
| Maven clean verify | BUILD SUCCESS | Sau khi cấu hình MySQL local và JWT_SECRET; theo terminal người thực hiện |
| GET /api/health | 200 PASS | Backend OK |
| GET /api/products | 200 PASS | [] - chưa có sản phẩm |
| GET /api/categories | 200 PASS | [] - chưa có danh mục |
| GET /api/orders/my không token | 401 PASS | Unauthorized |
| GET /api/products/search?page=0&size=5 | 200 PASS | Phân trang hợp lệ |
| GET /api/users/me không token | 401 PASS | Unauthorized |
| GET /api/admin/statistics không token | 401 PASS | Unauthorized |
| GET /api/orders/admin không token | 401 PASS | Unauthorized |
| GET /api/orders/my token sai | 401 PASS | Unauthorized |
| POST /api/auth/login body rỗng | 400 PASS | Validation |
| POST /api/orders không token | 401 PASS | Unauthorized |
| MySQL Railway | PASS kết nối | MySQL 8.0.46; 6 bảng; users rỗng |
| JWT USER/ADMIN thực | Chờ | Tài khoản demo chưa được tạo |
| Dữ liệu menu + luồng đặt món | Chờ | Chưa có dữ liệu menu production |
| Backup SQL production | Chưa xác nhận | Backup volume yêu cầu Pro; lần mysqldump cuối trả lỗi 1045, cần dump lại và tải về máy |
| Merge develop -> main + tag | Chờ | Sau QA và review nhóm |

Smoke public/negative gồm 11/11 ca đạt, không thay thế kiểm thử nghiệp vụ. Backend production và mysql đều Online khi kiểm tra. Không khẳng định số lượng test Maven mới nếu chưa lưu log đầy đủ, chỉ xác nhận BUILD SUCCESS do người thực hiện báo cáo.

## 2. Kiến trúc triển khai

```mermaid
flowchart LR
 C[Android Client] -->|HTTPS REST JSON| S[Spring Security / JWT Filter]
 A[Android Admin] -->|HTTPS REST JSON| S
 S --> CT[REST Controllers]
 CT --> SV[Services - transaction và nghiệp vụ]
 SV --> R[Spring Data JPA Repositories]
 R -->|JDBC nội bộ| DB[(MySQL 8 - coffee_shop)]
```

Java 17, Spring Boot 4, Spring Data JPA, Spring Security, JWT, BCrypt, Maven và Docker. Railway chạy backend và mysql riêng; JDBC nội bộ, backend HTTPS công khai. Profile prod dùng Hibernate validate, không tự tạo/sửa bảng. Không mở TCP proxy MySQL chỉ để backup.

## 3. Mô hình Entity/JPA

```mermaid
erDiagram
 USERS ||--o{ ORDERS : user_id
 ORDERS ||--o{ ORDER_DETAILS : order_id
 ORDERS ||--o{ ORDER_STATUS_HISTORY : order_id
 USERS {
  bigint id PK
  varchar name
  varchar email UK
  varchar password
  enum role
 }
 CATEGORIES {
  bigint id PK
  varchar code UK
  varchar name
  bit available
 }
 PRODUCTS {
  bigint id PK
  varchar name
  decimal price
  varchar category
  bit available
 }
 ORDERS {
  bigint id PK
  bigint user_id FK
  decimal total_amount
  varchar status
  datetime created_at
 }
 ORDER_DETAILS {
  bigint id PK
  bigint order_id FK
  bigint product_id
  varchar product_name
  decimal unit_price
  int quantity
  decimal line_total
 }
 ORDER_STATUS_HISTORY {
  bigint id PK
  bigint order_id FK
  varchar from_status
  varchar to_status
  varchar changed_by
  datetime changed_at
 }
```

3 FK vật lý theo schema: orders.user_id, order_details.order_id, order_status_history.order_id. Mapping JPA @ManyToOne và Order.details @OneToMany. products.category liên kết logic categories.code; order_details.product_id lưu ID và snapshot tên/đơn giá sản phẩm, không phải FK tới products trong schema này. changed_by là chuỗi, không phải FK. Các bảng còn có trường mô tả, ảnh và thời gian tùy entity.

## 4. REST API và phân quyền

| Method | Endpoint | Quyền |
|---|---|---|
| GET | /api/health | Public |
| POST | /api/auth/register, /api/auth/login | Public |
| GET | /api/categories, /api/categories/{id} | Public |
| POST/PUT/DELETE | /api/categories, /api/categories/{id} | ADMIN |
| GET | /api/products, /api/products/{id}, /api/products/search | Public |
| POST/PUT/DELETE | /api/products, /api/products/{id} | ADMIN |
| POST | /api/orders | Authenticated |
| GET | /api/orders/my, /api/orders/my/page | Authenticated |
| GET | /api/orders/admin, /api/orders/admin/page | ADMIN |
| PUT | /api/orders/{orderId}/status | ADMIN |
| GET | /api/orders/{orderId}/history | Chủ đơn/ADMIN |
| GET/PUT | /api/users/me | Authenticated |
| GET | /api/users/admin, /api/users/admin/page | ADMIN |
| GET | /api/admin/statistics | ADMIN |

POST category trả 201, POST order 201, DELETE category 204; product CRUD theo controller trả 200. Giá đơn lấy từ DB, tổng tiền tính tại backend, không tin giá client gửi. Trạng thái PENDING -> PREPARING -> COMPLETED hoặc PENDING/PREPARING -> CANCELLED. Hai trạng thái cuối không chuyển tiếp. Thống kê doanh thu cộng các đơn không CANCELLED, không đồng nghĩa doanh thu đã thu tiền.

## 5. JWT

```mermaid
sequenceDiagram
 participant APP as Android
 participant AUTH as AuthController/AuthService
 participant DB as MySQL
 participant JWT as JwtService
 participant SEC as JwtAuthFilter/Security
 APP->>AUTH: POST login (email,password)
 AUTH->>DB: Tìm tài khoản
 AUTH->>AUTH: BCrypt matches
 AUTH->>JWT: Ký JWT (subject,role,iat,exp)
 JWT-->>AUTH: JWT
 AUTH-->>APP: token + role
 APP->>SEC: Authorization Bearer token
 SEC->>JWT: Xác minh chữ ký và hạn
 SEC->>DB: Kiểm tra user/role hiện tại
 SEC-->>APP: 200 / 401 / 403
```

JWT stateless, 401 thiếu/sai token, 403 đã xác thực nhưng không có quyền. Không commit password, token, JWT_SECRET, DB_PASSWORD, file backup hoặc dữ liệu cá nhân.

## 6. Backup/Restore

Railway -> mysql -> Console. Xác nhận đúng production và sử dụng tài khoản được ủy quyền; nhập mật khẩu ở prompt, không reset password. Trong shell container, chạy:

```bash
umask 077
backup=/tmp/coffee_shop_$(date +%Y%m%d_%H%M%S).sql
mysqldump -h 127.0.0.1 -u coffee_app -p --single-transaction --no-tablespaces --set-gtid-purged=OFF --triggers --result-file="$backup" coffee_shop && test -s "$backup" && ls -lh "$backup" && sha256sum "$backup"
```

Nếu 1045: kiểm tra mật khẩu Railway đúng, không dùng mật khẩu local. Không tin file 0 byte hoặc file dump ở lần lỗi. Nếu cần events/routines, kiểm tra và bổ sung các tùy chọn với tài khoản có quyền. Tải file qua SCP sử dụng Service Instance ID của mysql và key Railway đã đăng ký; hoặc phương thức truyền file bảo mật do nhóm phê duyệt. So khớp checksum, lưu ngoài repo; test restore vào MySQL 8 riêng với database mới rỗng coffee_shop_restore_test. Không restore production khi test. Xem database/BACKUP_RESTORE.md và tài liệu Railway SSH chính thức.

## 7. Checklist trước release

- [x] Đồng bộ develop d249342 và tạo nhánh backend/final-release.
- [x] Maven BUILD SUCCESS theo người thực hiện.
- [x] Smoke public/negative (11/11).
- [x] Kiểm tra kết nối và schema MySQL production.
- [x] Chuẩn bị sơ đồ Entity/JPA, API, JWT, tài liệu bàn giao.
- [ ] Backup đầy đủ có checksum, lưu ngoài repo; kiểm chứng restore.
- [ ] Hai tài khoản demo USER/ADMIN có mật khẩu riêng; login 200, profile đúng role, USER admin API 403, ADMIN statistics 200.
- [ ] Dữ liệu demo được nhóm đồng ý; test tạo order, lấy giá DB, lịch sử, chuyển trạng thái hợp lệ, từ chối thao tác trái quyền.
- [ ] Phối hợp xác nhận APK Client/Admin và API production đúng phiên bản.
- [ ] PR backend/final-release -> develop, ít nhất một người review.
- [ ] Khi các gate đạt và nhóm duyệt: PR develop -> main; triển khai đúng commit, kiểm tra lại smoke, tạo annotated tag v1.0 và push tag, không ghi đè tag đã tồn tại.

## 8. Kịch bản vấn đáp 3-5 phút

1. Trình bày sơ đồ Android - REST - JWT - Spring Boot - MySQL; kiểm tra health.
2. Login USER/ADMIN và minh họa 401/403/200; giải thích BCrypt và JWT.
3. Demo đặt hàng, Admin đổi trạng thái, thống kê; giải thích giá từ DB và snapshot đơn.
4. Trình bày ERD, 3 khóa ngoại, JPA; mở log BUILD SUCCESS và smoke report.
5. Minh chứng backup, PR và tag khi hoàn thành thực tế.
