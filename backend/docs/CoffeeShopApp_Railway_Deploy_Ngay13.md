# CoffeeShopApp – Hướng dẫn Deploy Backend lên Railway

**Ngày thực hiện:** 03/12/2026  
**Thành phần:** Backend Spring Boot + MySQL 8.0  
**Môi trường:** Production  
**Nền tảng:** Railway

## 1. Tổng quan triển khai

Backend CoffeeShopApp được triển khai bằng Docker trên Railway.

- Backend: Spring Boot 4, Java 17, Maven
- Database: MySQL 8.0
- Docker: Multi-stage build
- Database và Backend chạy trong hai service riêng
- Backend kết nối MySQL thông qua mạng nội bộ Railway
- API công khai sử dụng HTTPS

## 2. Thông tin môi trường Production

| Thành phần | Giá trị |
|---|---|
| Project | CoffeeShopApp |
| Environment | production |
| Backend service | backend |
| Database service | mysql |
| Database name | coffee_shop |
| Database user | coffee_app |
| MySQL port | 3306 |
| Backend port | 8080 |

### Base URL

https://backend-production-25e0f37a.up.railway.app/

### Health Check

https://backend-production-25e0f37a.up.railway.app/api/health

## 3. Cấu hình Database

MySQL sử dụng Docker Image `mysql:8.0`.

Persistent Volume:

- Volume: `mysql-volume`
- Mount path: `/var/lib/mysql`
- Dung lượng cấu hình: 500 MB

Database `coffee_shop` đã được khởi tạo schema gồm 6 bảng:

1. `categories`
2. `order_details`
3. `order_status_history`
4. `orders`
5. `products`
6. `users`

Schema được nhập qua Railway SSH từ bản xuất cấu trúc MySQL local, không nhập dữ liệu mẫu.

Không mở MySQL ra Internet bằng TCP Proxy.

## 4. Các biến môi trường Backend

Cấu hình trong Railway → `backend` → Variables:

| Biến | Mục đích |
|---|---|
| `SPRING_DATASOURCE_URL` | JDBC URL kết nối MySQL |
| `DB_PASSWORD` | Mật khẩu tài khoản MySQL |
| `JWT_SECRET` | Khóa ký JWT |

JDBC URL sử dụng mạng nội bộ:

```text
jdbc:mysql://mysql.railway.internal:3306/coffee_shop?useSSL=false&serverTimezone=Asia/Bangkok&allowPublicKeyRetrieval=true
```

Biến `DB_PASSWORD` tham chiếu từ service MySQL:

```text
${{mysql.MYSQL_PASSWORD}}
```

Biến `JWT_SECRET` sử dụng khóa ngẫu nhiên 32 byte mã hóa Base64.

**Không lưu mật khẩu, JWT Secret hoặc SSH private key trong GitHub hay tài liệu này.**

## 5. Cấu hình Spring Boot

Dockerfile sử dụng:

- `maven:3.9-eclipse-temurin-17` để build
- `eclipse-temurin:17-jre` để chạy ứng dụng
- `SPRING_PROFILES_ACTIVE=prod`

Trong `application-prod.properties`:

```properties
spring.jpa.hibernate.ddl-auto=validate
spring.jpa.show-sql=false
```

Hibernate kiểm tra schema có sẵn, không tự tạo hoặc cập nhật bảng trên Production.

## 6. Triển khai Backend

Thực hiện tại thư mục `backend/` sau khi Railway CLI đã đăng nhập và liên kết đúng project, environment và service.

Kiểm tra liên kết:

```bash
railway status
```

Triển khai:

```bash
railway up --service backend --environment production
```

Kiểm tra sau triển khai:

```bash
railway status
```

Cần xác nhận service `backend` hoạt động và kiểm tra log nếu ứng dụng báo lỗi.

## 7. Kiểm thử API sau Deploy

Các kết quả đã xác nhận ngày 03/12/2026:

| Endpoint | Kết quả |
|---|---|
| `GET /api/health` | HTTP 200, `Backend OK` |
| `GET /api/products` | HTTP 200, `[]` |
| `GET /api/categories` | PASS, `[]` |
| `GET /api/orders/my` không JWT | HTTP 401 |

Kiểm tra Health bằng Git Bash:

```bash
curl -sS -o /dev/null -w "HTTP %{http_code}\n" https://backend-production-25e0f37a.up.railway.app/api/health
```

Kết quả mong đợi:

```text
HTTP 200
```

## 8. Bảo mật

- API sử dụng Spring Security và JWT.
- API yêu cầu đăng nhập được bảo vệ bởi JWT.
- Các thao tác quản trị được phân quyền ADMIN.
- Mật khẩu người dùng sử dụng BCrypt.
- JWT Secret được cấu hình qua biến môi trường Railway.
- Không công khai database MySQL trực tiếp.
- Không commit file chứa mật khẩu hoặc thông tin nhạy cảm.

## 9. Lưu ý vận hành

- Railway Free có giới hạn tài nguyên và khả năng service chuyển sang trạng thái Sleeping.
- Cần kiểm tra trạng thái dịch vụ khi không truy cập được API.
- Giám sát mức sử dụng tài nguyên, dung lượng volume và chi phí Railway.
- Không xóa volume MySQL khi redeploy Backend.
- Database hiện chưa có dữ liệu sản phẩm và danh mục.
- Không chạy file seed thử nghiệm vào Production nếu chưa được nhóm thống nhất.

## 10. Bàn giao cho Client và Admin

Base URL đã được bàn giao cho thành viên phụ trách Android Client và Android Admin.

```text
https://backend-production-25e0f37a.up.railway.app/
```

Các ứng dụng có thể cấu hình Base URL này để gọi API qua HTTPS.

**Kết luận:** Backend CoffeeShopApp đã triển khai thành công trên Railway, kết nối MySQL và vượt qua các bài kiểm thử HTTP cơ bản. Các chức năng nghiệp vụ cần tiếp tục được kiểm thử tích hợp với Client và Admin.