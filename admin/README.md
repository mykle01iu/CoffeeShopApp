# Admin Android — bản demo Ngày 13

## APK

APK demo cài được được tạo tại `artifacts/MocMienAdmin-debug.apk`. Đây là bản debug có chữ ký debug của Android; dùng cho học tập và demo, không dùng để phát hành lên cửa hàng ứng dụng. Để tạo lại từ mã nguồn:

```powershell
cd admin
.\gradlew.bat assembleDebug
```

File build gốc nằm tại `app/build/outputs/apk/debug/app-debug.apk`. Cài bằng Android Studio hoặc:

```powershell
adb install -r artifacts/MocMienAdmin-debug.apk
```

## Backend và đăng nhập

Admin mặc định kết nối Backend Spring Boot production trên Railway qua HTTPS tại `https://backend-production-25e0f37a.up.railway.app`. Health check: `https://backend-production-25e0f37a.up.railway.app/api/health`. Có thể override URL lúc build bằng `-PadminBackendBaseUrl=...`.

Để phát triển local, cấu hình `DB_PASSWORD` và `JWT_SECRET` theo hướng dẫn trong README gốc, sau đó chạy Backend:

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Kiểm tra Backend tại `http://localhost:8080/api/health`.

- **Android Emulator:** APK mặc định dùng Backend Railway qua HTTPS.
- **Backend local trên emulator:**

```powershell
cd admin
.\gradlew.bat assembleDebug -PadminBackendBaseUrl=http://10.0.2.2:8080
```

- **Điện thoại thật:** build lại với địa chỉ LAN của máy chạy Backend, ví dụ:

```powershell
cd admin
.\gradlew.bat assembleDebug -PadminBackendBaseUrl=http://192.168.1.20:8080
```

Thay IP ví dụ bằng IP LAN thật của máy, cho phép kết nối cổng `8080` trên firewall và đảm bảo điện thoại cùng mạng. Khi ứng dụng hỏi quyền truy cập mạng cục bộ, chọn cho phép.

Đăng nhập bằng tài khoản có role `ADMIN` trong Backend. API đăng ký mặc định tạo role `USER`; màn hình đăng ký cục bộ trong Admin không tạo tài khoản Backend. Với database demo cục bộ, có thể tạo user qua `POST /api/auth/register`, rồi cấp quyền trong MySQL Workbench:

```sql
UPDATE users SET role = 'ADMIN' WHERE email = 'EMAIL_DEMO_CUA_BAN';
```

Chỉ chạy lệnh cấp quyền này trên database demo/local và thay bằng đúng email vừa đăng ký. Không dùng trên database production hoặc tài khoản không thuộc quyền quản lý của bạn. Không lưu mật khẩu, JWT hay token trong README hoặc repository.

## Dữ liệu demo

Chạy Backend ít nhất một lần để Hibernate tạo bảng, sau đó chạy hai script theo thứ tự trong MySQL Workbench:

1. `demo-data/CoffeeShopApp_seed_ngay5.sql` — thêm danh mục và sản phẩm mẫu nếu chưa có.
2. `demo-data/CoffeeShopApp_admin_demo_seed.sql` — thêm một khách hàng `.invalid`, ba đơn mẫu ở trạng thái chờ xác nhận/đang chuẩn bị/hoàn thành và lịch sử trạng thái.

Seed đơn hàng dùng email `demo.customer@example.invalid`; đây là dữ liệu giả để hiển thị đơn, không phải tài khoản đăng nhập. Script không xóa hoặc cập nhật dữ liệu đang có và có thể chạy lại mà không tạo trùng các đơn mẫu.

## Luồng demo gợi ý

1. Đăng nhập bằng tài khoản Backend role `ADMIN`.
2. Mở danh mục/sản phẩm để xem, thêm, sửa, xóa và bật/tắt trạng thái kinh doanh.
3. Mở đơn hàng, xem chi tiết, email khách, tổng tiền và lịch sử người đổi trạng thái.
4. Chuyển đơn chờ xác nhận sang đang chuẩn bị; chuyển đơn đang chuẩn bị sang hoàn thành hoặc hủy.
5. Trở về dashboard để xem số liệu và đơn gần đây.

Admin chỉ hiển thị các trường đơn hàng mà Backend hiện lưu/trả về. Backend chưa cung cấp số điện thoại, địa chỉ nhận hàng, ghi chú, phương thức thanh toán hoặc phí giao hàng nên các trường đó không xuất hiện trong chi tiết đơn.
