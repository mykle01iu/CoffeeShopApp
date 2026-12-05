# Chuẩn bị môi trường E2E Client

Chạy backend local trên máy Windows; app mặc định gọi `http://10.0.2.2:8080/api/`, địa chỉ này chỉ dùng được từ Android Emulator. Không cần khởi chạy `admin/`. Hãy chạy lệnh trong PowerShell; các giá trị nhạy cảm chỉ nhập vào phiên PowerShell hiện tại, không lưu vào file hoặc commit.

## 1. Khởi động MySQL và kiểm tra database

Mở PowerShell **Run as administrator** để khởi động dịch vụ:

```powershell
net start MySQL80
Get-Service MySQL80
```

Mở MySQL Workbench, kết nối MySQL local, rồi chạy:

```sql
SHOW DATABASES LIKE 'coffee_shop';
USE coffee_shop;
SHOW TABLES;
```

Database cần có tên `coffee_shop`; backend dùng DB user `coffee_app`. Nếu database chưa có, tạo database và cấp quyền theo cấu hình MySQL trên máy của bạn trước khi chạy backend. Không đưa mật khẩu DB vào tài liệu.

## 2. Đặt biến môi trường và chạy backend

Mở PowerShell tại thư mục repo, điền đúng đường dẫn JBR nếu Android Studio được cài ở vị trí khác:

```powershell
cd C:\Users\PC\AndroidStudioProjects\CoffeeShopApp\backend
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$secureDbPassword = Read-Host "Nhập mật khẩu DB user coffee_app" -AsSecureString
$env:DB_PASSWORD = (New-Object System.Net.NetworkCredential("", $secureDbPassword)).Password
Remove-Variable secureDbPassword
$rng = [Security.Cryptography.RandomNumberGenerator]::Create()
$jwtBytes = New-Object byte[] 32
$rng.GetBytes($jwtBytes)
$env:JWT_SECRET = [Convert]::ToBase64String($jwtBytes)
$rng.Dispose()
[Array]::Clear($jwtBytes, 0, $jwtBytes.Length)
# Tuỳ chọn: chỉ bật khi kiểm thử hết phiên; thời hạn tính bằng mili giây.
$env:JWT_EXPIRATION = "120000"
.\mvnw.cmd spring-boot:run
```

`JWT_SECRET` được tự tạo trong bộ nhớ phiên PowerShell dưới dạng Base64; không in ra, không ghi vào file và **KHÔNG commit**. Nếu không kiểm thử hết phiên thì bỏ dòng `JWT_EXPIRATION` để dùng mặc định 24 giờ. Để dừng backend, nhấn `Ctrl+C`. Giữ cửa sổ backend mở khi chạy app.

Kiểm tra backend lắng nghe cổng 8080 bằng cửa sổ PowerShell khác:

```powershell
Invoke-RestMethod http://localhost:8080/api/categories
Invoke-RestMethod http://localhost:8080/api/products
```

Nếu backend báo không kết nối được MySQL, kiểm tra service, tên DB, DB user và `DB_PASSWORD` trong phiên backend.

## 3. Nạp dữ liệu seed

Seed chỉ chạy sau khi backend khởi động lần đầu và JPA đã tạo các bảng. Mở `backend/database/CoffeeShopApp_seed_ngay5.sql` bằng MySQL Workbench (**File > Open SQL Script**), chọn kết nối local rồi chạy script. Script có thể chạy lại và không chứa thông tin đăng nhập. Cuối script có câu SELECT để kiểm tra 3 danh mục và 3 sản phẩm; đối chiếu tên, mã danh mục và `available=1`.

Nếu đã cài MySQL CLI, có thể chạy từ PowerShell tại thư mục repo:

```powershell
cmd /c "mysql -u coffee_app -p coffee_shop < backend\database\CoffeeShopApp_seed_ngay5.sql"
```

Nhập mật khẩu khi CLI hỏi. Trong Workbench, có thể kiểm tra dữ liệu bằng:

```sql
USE coffee_shop;
SELECT id, code, name, available FROM categories ORDER BY id;
SELECT id, name, price, category, available FROM products ORDER BY id;
```

## 4. Tạo tài khoản test

Mở Client trên emulator và đăng ký các tài khoản test bằng giao diện:

| Vai trò | Email | Ghi chú |
|---|---|---|
| USER 1 | `test1@moc.vn` | Tài khoản đặt đơn chính |
| USER 2 | `test2@moc.vn` | Dùng kiểm tra cách ly lịch sử đơn |
| ADMIN | `admin@moc.vn` | Đăng ký qua app trước, sau đó nâng role bằng SQL |

Mật khẩu đăng ký trên Client cần ít nhất 8 ký tự, có chữ và số. Không dùng mật khẩu thật. Đăng ký `admin@moc.vn` qua app như tài khoản USER, sau đó kiểm tra cấu trúc DB trước khi đổi role:

```sql
USE coffee_shop;
SHOW COLUMNS FROM users;
SELECT id, email, role FROM users WHERE email = 'admin@moc.vn';
```

Chỉ sau khi đã xác nhận bảng có cột `role` và enum role chấp nhận `ADMIN`, chạy:

```sql
UPDATE users SET role = 'ADMIN' WHERE email = 'admin@moc.vn';
SELECT id, email, role FROM users WHERE email = 'admin@moc.vn';
```

Đăng xuất rồi đăng nhập lại tài khoản Admin để nhận JWT có role mới.

## 5. Đổi trạng thái đơn bằng PowerShell

Đăng nhập bằng tài khoản Admin và dùng token để cập nhật trạng thái đơn. Thay email, mật khẩu và ID bằng dữ liệu test của bạn trong phiên PowerShell; đừng lưu token vào file hoặc issue.

```powershell
$api = "http://localhost:8080/api"
$login = Invoke-RestMethod -Method Post -Uri "$api/auth/login" -ContentType "application/json" -Body (@{ email = "admin@moc.vn"; password = "<điền-của-bạn>" } | ConvertTo-Json)
if ($login.role -ne "ADMIN") { throw "Tài khoản chưa có role ADMIN" }
$headers = @{ Authorization = "Bearer $($login.token)" }
$orderId = 1 # thay bằng ID đơn test
$body = @{ status = "PREPARING" } | ConvertTo-Json
Invoke-RestMethod -Method Put -Uri "$api/orders/$orderId/status" -Headers $headers -ContentType "application/json" -Body $body
```

Chạy lại với `COMPLETED` để hoàn tất đơn. Trạng thái hợp lệ gồm `PENDING -> PREPARING -> COMPLETED`; `CANCELLED` cũng là trạng thái cuối. USER không có quyền gọi API đổi trạng thái.

## 6. Tạm ẩn sản phẩm hoặc danh mục

Ghi lại giá trị ban đầu trước khi sửa. Với sản phẩm:

```sql
SELECT id, name, available FROM products WHERE name = '<tên sản phẩm test>';
UPDATE products SET available = 0 WHERE name = '<tên sản phẩm test>';
-- Khôi phục sau test:
UPDATE products SET available = 1 WHERE name = '<tên sản phẩm test>';
```

Với danh mục, xác nhận đúng mã trước khi đổi và khôi phục:

```sql
SELECT id, code, name, available FROM categories WHERE code = 'TEA';
UPDATE categories SET available = 0 WHERE code = 'TEA';
-- Khôi phục sau test:
UPDATE categories SET available = 1 WHERE code = 'TEA';
```

## 7. Kiểm thử trên điện thoại thật (tuỳ chọn)

Điện thoại và máy tính phải cùng Wi-Fi. Trên máy tính chạy `ipconfig`, lấy địa chỉ IPv4 của adapter Wi-Fi (ví dụ `192.168.x.x`). Tạm đổi `BASE_URL` trong `Client/build.gradle` thành `http://<IPv4-máy-tính>:8080/api/`, build và cài app. Không dùng `10.0.2.2` trên điện thoại thật.

Nếu Windows Firewall chặn cổng, mở PowerShell **Run as administrator** và thêm rule tạm:

```powershell
netsh advfirewall firewall add rule name="CoffeeShop E2E 8080" dir=in action=allow protocol=TCP localport=8080
```

Sau test có thể xoá rule bằng:

```powershell
netsh advfirewall firewall delete rule name="CoffeeShop E2E 8080"
```

Trước khi commit, đổi `BASE_URL` về `http://10.0.2.2:8080/api/`; kiểm tra `Client/build.gradle` không còn IP LAN. Không commit thay đổi URL dùng riêng cho điện thoại.

## 8. Reset dữ liệu test

Xoá trạng thái cục bộ trên thiết bị bằng **Settings > Apps > Coffee Shop > Storage > Clear storage**. Thao tác này xoá session và giỏ trên thiết bị; cần đăng nhập lại.

Để xoá đơn chỉ của `test1@moc.vn` và `test2@moc.vn`, kiểm tra các hàng trước:

```sql
SELECT o.id, u.email, o.status, o.created_at
FROM orders o JOIN users u ON u.id = o.user_id
WHERE u.email IN ('test1@moc.vn', 'test2@moc.vn')
ORDER BY o.id;
```

Sau khi xác nhận đúng là dữ liệu test, xoá theo thứ tự phụ thuộc khoá ngoại:

```sql
START TRANSACTION;
DELETE h FROM order_status_history h JOIN orders o ON o.id = h.order_id JOIN users u ON u.id = o.user_id WHERE u.email IN ('test1@moc.vn', 'test2@moc.vn');
DELETE d FROM order_details d JOIN orders o ON o.id = d.order_id JOIN users u ON u.id = o.user_id WHERE u.email IN ('test1@moc.vn', 'test2@moc.vn');
DELETE o FROM orders o JOIN users u ON u.id = o.user_id WHERE u.email IN ('test1@moc.vn', 'test2@moc.vn');
COMMIT;
```

Không xoá user, sản phẩm, danh mục hoặc đơn của tài khoản khác. Nếu câu SELECT trả về đơn không phải dữ liệu test, dừng và kiểm tra lại trước khi xoá.
