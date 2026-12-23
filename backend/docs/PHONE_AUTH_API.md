# Đăng nhập bằng email hoặc số điện thoại

## Phạm vi

- `src/main/java/com/coffeeshop/backend/entity/User.java`: thêm `phone` nullable, unique.
- `src/main/java/com/coffeeshop/backend/repository/UserRepository.java`: tra cứu/kiểm tra số trùng.
- `src/main/java/com/coffeeshop/backend/util/VietnamPhoneNumber.java`: chuẩn hóa về `0xxxxxxxxx`.
- `src/main/java/com/coffeeshop/backend/dto/{RegisterRequest,LoginRequest,UpdateProfileRequest,UserProfileResponse}.java`: DTO phone/identifier.
- `src/main/java/com/coffeeshop/backend/service/{AuthService,UserProfileService}.java`: đăng ký, login, cập nhật profile.
- `src/test/java/com/coffeeshop/backend/BackendApplicationTests.java`: H2 context, phone login qua JWT và chặn USER khỏi API ADMIN, đăng ký phone đồng thời.
- `src/test/resources/application.properties`: datasource H2 `create-drop`, chỉ có hiệu lực trong test.
- `pom.xml`: H2 dependency scope `test`.
- `src/test/java/com/coffeeshop/backend/{service/AuthServiceTest.java,service/UserProfileServiceTest.java,util/VietnamPhoneNumberTest.java,security/JwtPhoneLoginCompatibilityTest.java}`: unit tests.
- `database/V1__add_users_phone.sql`: migration cộng thêm.

`AuthController`, `SecurityConfig`, `JwtService` và `JwtAuthFilter` giữ nguyên. JWT tiếp tục dùng email làm subject và các claim/thời hạn cũ. Response login không đổi. Đăng ký luôn gán role `USER`; mật khẩu dùng BCrypt.

## Đăng ký

`POST /api/auth/register`

```json
{"name":"Nguyen Van A","email":"customer@example.com","phone":"+84912345678","password":"ExamplePassword123"}
```

`phone` có thể bỏ qua hoặc `null` cho request cũ. Hỗ trợ `0xxxxxxxxx` và `+84xxxxxxxxx`, lưu về `0xxxxxxxxx`. Email được trim và chuyển chữ thường. Email hoặc phone đã tồn tại trả HTTP 400.

`birthday` and `gender` are optional for compatibility with older clients. When supplied, `birthday` must be an ISO calendar date (`yyyy-MM-dd`) and cannot be in the future. `gender` accepts `MALE`, `FEMALE`, `OTHER`, or `PREFER_NOT_TO_SAY` (case-insensitive); the backend stores the normalized uppercase value. Omitted values remain `NULL`.

```json
{"name":"Nguyen Van A","email":"customer@example.com","phone":"+84912345678","password":"ExamplePassword123","birthday":"2000-08-15","gender":"FEMALE"}
```

The registration response remains unchanged. After login, `GET /api/users/me` returns the persisted `birthday` and `gender`; `PUT /api/users/me` continues to update them using the existing profile contract.

Headers: `Content-Type: application/json`. Thành công trả HTTP 200:

HTTP 200. Response hiện tại được giữ nguyên (không thêm phone vào response đăng ký):

```json
{"id":42,"name":"Nguyen Van A","email":"customer@example.com","role":"USER"}
```

## Đăng nhập

`POST /api/auth/login`, headers `Content-Type: application/json`; gửi email hoặc phone trong `identifier`:

```json
{"identifier":"customer@example.com","password":"ExamplePassword123"}
```

```json
{"identifier":"+84912345678","password":"ExamplePassword123"}
```

Request cũ `{"email":"customer@example.com","password":"..."}` vẫn được hỗ trợ. Khi gửi đồng thời `email` và `identifier`, hai giá trị phải khớp. Cả phone và email đều tìm cùng bản ghi User; không tạo tài khoản khi login. Sai định danh và sai mật khẩu cùng trả HTTP 401, cùng thông báo.

```http
HTTP/1.1 200 OK
Content-Type: application/json
```

```json
{"token":"<JWT>","name":"Nguyen Van A","email":"customer@example.com","role":"USER"}
```

Response không thay đổi để Client/Admin hiện tại tương thích.

Lỗi credentials trả HTTP 401 cùng một cấu trúc và thông báo dù tài khoản không tồn tại hay mật khẩu sai:

```json
{"timestamp":"2026-12-21T10:15:30.123","status":401,"error":"Unauthorized","message":"Email/so dien thoai hoac mat khau khong dung","path":"/api/auth/login"}
```

Đăng ký trùng email/phone và phone profile trùng trả HTTP 400; response dùng cùng envelope `{ "timestamp": "...", "status": 400, "error": "Bad Request", "message": "...", "path": "..." }`.

## Cập nhật profile

`PUT /api/users/me` giữ trường `name`, có thể thêm `phone`:

```json
{"name":"Nguyen Van A","phone":"0912345678"}
```

Chỉ cập nhật người dùng trong JWT. Số trùng tài khoản khác trả HTTP 400. Bỏ trường giữ số hiện tại; gửi chuỗi rỗng để xóa số.

Profile thành công trả HTTP 200, ví dụ:

```json
{"id":42,"name":"Nguyen Van A","email":"customer@example.com","phone":"0912345678","role":"USER","createdAt":"2026-12-21T10:15:30"}
```

## Migration MySQL 8 / Railway

Schema/entity hiện tại chưa có cột `users.phone`. Script `database/V1__add_users_phone.sql` thêm cột nullable; UNIQUE của MySQL cho phép nhiều giá trị NULL nên tài khoản cũ tiếp tục hợp lệ.

1. Xác nhận đúng Railway MySQL service/environment; tạo backup khôi phục được. Ghi lại kết quả `users_before`.
2. Chạy phần `ALTER TABLE ... ADD COLUMN` trong script. Cột mới cho mọi tài khoản cũ là `NULL`; script không update/delete/copy/drop bất kỳ user nào.
3. Nếu có backfill đã được duyệt, chuẩn hóa số trước đó về `0xxxxxxxxx`. Chạy truy vấn duplicate trong script. Kết quả phải 0 dòng trước khi thêm index.
4. Nếu SELECT có kết quả, dừng tại đó; không chạy `ADD CONSTRAINT`, không tự xóa/chọn một tài khoản trùng. Điều tra và xử lý có phê duyệt rồi chạy lại kiểm tra.
5. Khi không có duplicate, thêm unique constraint. Ghi lại `users_after`; số phải bằng `users_before`. `SHOW INDEX` phải hiện `uq_users_phone` với `Non_unique=0`.
6. Triển khai backend sau khi schema sẵn sàng. Kiểm tra đăng nhập email cũ, đăng ký, login phone và profile trên staging trước production.

Script là migration một lần, không idempotent. Kiểm tra `INFORMATION_SCHEMA.COLUMNS` và `INFORMATION_SCHEMA.STATISTICS` trước khi chạy lại một phần sau lỗi; không chạy lại `ADD COLUMN/CONSTRAINT` nếu đã tồn tại. DDL MySQL có implicit commit, nên backup và kiểm tra từng bước là bắt buộc. Thay đổi này không kết nối hay thực thi migration trên Railway.

### Rollback

Rollback ứng dụng bằng cách deploy lại backend phiên bản trước. Giữ nguyên cột nullable và unique index: schema mở rộng này tương thích với backend cũ, không mất phone của các user đã đăng ký. Không cần rollback database để rollback app. Nếu chính sách buộc phải gỡ schema, trước hết dừng ghi phone, backup và export/đối soát toàn bộ phone; chỉ sau khi được phê duyệt mới chạy riêng `ALTER TABLE users DROP INDEX uq_users_phone` và `ALTER TABLE users DROP COLUMN phone`. Lệnh DROP COLUMN xóa các số đã thu thập, nên không chạy như bước rollback mặc định.

```bash
curl -X POST "$API/api/auth/register" -H 'Content-Type: application/json' \
  -d '{"name":"Nguyen Van A","email":"customer@example.com","phone":"0912345678","password":"ExamplePassword123"}'

curl -X POST "$API/api/auth/login" -H 'Content-Type: application/json' \
  -d '{"identifier":"+84912345678","password":"ExamplePassword123"}'

curl -X PUT "$API/api/users/me" -H 'Content-Type: application/json' \
  -H "Authorization: Bearer $TOKEN" \
  -d '{"name":"Nguyen Van A","phone":"0912345678"}'
```

## Kiểm thử và trạng thái

Đã chạy `clean verify` đầy đủ bằng Maven 3.10.0 được Maven Wrapper tải: **BUILD SUCCESS, 42 tests, 0 failures, 0 errors, 0 skipped**. Test context kết nối `jdbc:h2:mem:coffeeshop_test`, không dùng MySQL local/production. Integration test đăng nhập `+84` nhận JWT rồi gọi `GET /api/users/admin/page` trả 403. Test race chạy hai đăng ký song song với phone chuẩn hóa trùng: đúng một user được lưu, request còn lại trả 400; DB unique index là bảo vệ cuối cùng. Test lưu song song hai legacy user có `phone=NULL` cũng PASS.

Trên Windows, `mvnw.cmd` hiện lỗi môi trường wrapper `Cannot index into a null array`. Để chạy tương đương, dùng Maven 3.10.0 trong cache wrapper với `MAVEN_OPTS=-Duser.home=<user profile>` và `-Dmaven.repo.local=<user profile>/.m2/repository`; full `clean verify` đã chạy theo cách đó, không loại test.

Migration chưa được chạy trên local MySQL hoặc Railway. Nếu backend cần chạy bằng MySQL local thay vì test, cấu hình `DB_PASSWORD` trong environment/process hoặc Run Configuration cục bộ; không ghi mật khẩu vào file được commit và không gửi giá trị mật khẩu trong chat/log.
