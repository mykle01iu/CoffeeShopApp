# Final QA – Client 1.0.1

## Thông tin bản test

- Nhánh: `client/final`; mốc tích hợp sau Release 1.0.0: `c1cc3e6`.
- Mã nguồn Client hiện tại: `24d9f2d` (trước các commit Final QA trong lượt này).
- Bản mục tiêu: versionName `1.0.1`, versionCode `2`, package release `com.coffeeshop.client`.
- Thiết bị ghi nhận trước đó: Pixel_6a, Android API 37; Base URL emulator `http://10.0.2.2:8080/api/`.
- Ngày lập: 2026-12-16. Release 1.0.1; final-01/final-02 đã được sửa và kiểm lại trên emulator.

### Bản tích hợp

`git log --oneline c1cc3e6..develop` hiện không có commit mới hơn mốc release. `git log --oneline -20 develop` bắt đầu tại merge PR #49 `c1cc3e6`; các commit ngay dưới là chuỗi commit Client và merge PR #48/#47. Không thấy commit backend/Admin mới sau mốc Release trong `develop`.

### Đối chiếu API

| Endpoint | Method | Client gửi/nhận | Backend hiện tại | Khớp? |
|---|---|---|---|---|
| `auth/login` | POST | `{email,password}`; nhận `token,name,email,role` | `LoginRequest` cùng field; `AuthResponse` cùng field | Có |
| `auth/register` | POST | `{name,email,password}`; nhận `id,name,email,role` | `RegisterRequest` và response map cùng tên field | Có |
| `categories` | GET | nhận `id,code,name,description,available` | Entity `Category` có đúng field và thêm `createdAt` | Có; field dư được Gson bỏ qua |
| `products` | GET | nhận `id,name,description,price,imageUrl,category,available`; `price` là `BigDecimal` | Entity `Product` cùng field, `price` là `BigDecimal`, thêm `createdAt` | Có |
| `orders` | POST | gửi `items[{productId,quantity}]`; nhận `OrderResponseDto` | `CreateOrderRequest` cùng tên/kiểu số; response `totalAmount` và line amounts là `BigDecimal` | Có |
| `orders/my` | GET | nhận danh sách `OrderResponseDto` | `List<OrderResponse>` với cùng tên field và `BigDecimal` | Có |
| `orders/{id}/history` | GET | nhận `id,orderId,fromStatus,toStatus,changedBy,changedAt` | `OrderStatusHistoryResponse` có cùng field | Có |
| `orders/{id}/status` | PUT | Client không gọi; dùng bởi Admin | body `{status}`; ADMIN only; trả history DTO | Không phải endpoint Client; không có mismatch của luồng Client |
| `users/me` | GET | nhận `id,name,email,role,createdAt` | `UserProfileResponse` cùng field | Có |
| `users/me` | PUT | gửi `{name}`; nhận profile DTO | `UpdateProfileRequest.name`, trả `UserProfileResponse` | Có |

Client enum và backend enum đều là `PENDING`, `PREPARING`, `COMPLETED`, `CANCELLED`. Backend trả lỗi có `status,error,message,path`; Client `ApiErrorDto` có các field đó. Validation/business 400, chưa đăng nhập/401, không quyền/403 và tài nguyên không tồn tại/404 có dạng tương thích. Không thấy mismatch nên tiếp tục QA.

### ADMIN và Admin app

Seed `backend/database/CoffeeShopApp_seed_ngay5.sql` không tạo người dùng ADMIN. `admin/demo-data/CoffeeShopApp_admin_demo_seed.sql` chỉ thêm `demo.customer@example.invalid` với role `USER`, không phân phối mật khẩu hợp lệ. Admin README xác nhận đăng ký user qua `POST /api/auth/register`, sau đó nâng role trong database demo; app Android tồn tại tại `admin/app` và có APK debug `admin/artifacts/MocMienAdmin-debug.apk`.

Nếu người phụ trách Backend chưa có tài khoản ADMIN, đăng ký `admin_test.demo@example.com` qua app (tên `Demo Admin`) hoặc API, rồi trong MySQL Workbench chọn đúng DB `coffee_shop`. Giữ cùng session Workbench để biến `@admin_role_before` còn hiệu lực:

```sql
SELECT id, email, role FROM users WHERE email = 'admin_test.demo@example.com';
SET @admin_user_id := (SELECT id FROM users WHERE email = 'admin_test.demo@example.com');
SET @admin_role_before := (SELECT role FROM users WHERE id = @admin_user_id);
UPDATE users SET role = 'ADMIN' WHERE id = @admin_user_id;
SELECT id, email, role FROM users WHERE id = @admin_user_id;
-- Sau lượt Admin: khôi phục role ban đầu ngay.
UPDATE users SET role = @admin_role_before WHERE id = @admin_user_id;
SELECT id, email, role FROM users WHERE id = @admin_user_id;
```

Nhờ người phụ trách Backend cấp/trao mật khẩu qua kênh riêng; không ghi mật khẩu vào tài liệu. Không chạy SQL này trên production.

### Lệnh tôi chạy

```powershell
# API smoke (Admin status tests chỉ chạy nếu có credential Admin trong môi trường).
.\Client\docs\e2e\api-smoke.ps1

# Espresso trên emulator; tắt Don't keep activities trước.
adb shell settings put global always_finish_activities 0
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio4\jbr'
.\gradlew.bat :client:connectedDebugAndroidTest

# Build release 1.0.1 và cài đè release 1.0.0 cùng keystore.
.\Client\scripts\build-release.ps1
.\Client\scripts\install-smoke.ps1 -DeviceLabel emulator -NoScreens
```

## Case và lượt chạy

P0 là toàn bộ luồng demo bên dưới và bắt buộc PASS trên APK release 1.0.1. P1 là các case E2E còn lại, V12-02 form recreation, V12-03 expiry, xoay Giỏ/Checkout và kéo làm mới lịch sử. P2 gồm 360×640, font lớn/dark mode và máy thật.

| Mã | Mức | Lượt | Điều kiện | Bước | Kỳ vọng | Kết quả | Ảnh/Ghi chú |
|---|---|---|---|---|---|---|---|
| P0-DEMO-01..18 | P0 | 1 | Release 1.0.1 build sau final-02, backend online, fake account | Thực hiện lần lượt luồng demo ở checklist Lượt 1 | Các màn đến được, một đơn tạo thành công, không lỗi ngoài ý muốn | PASS | Lượt 1 emulator: các bước P0 PASS. final-02 đã được kiểm lại; đơn size M + topping hiển thị Cần thanh toán khớp ở Checkout, OrderSuccess, danh sách đơn và OrderDetail. Không crash. |

### Các case theo E2E_TEST_PLAN.md

| Mã | Mức | Lượt | Điều kiện | Bước | Kỳ vọng | Kết quả | Ảnh/Ghi chú |
|---|---|---:|---|---|---|---|---|
| TC-AUTH-01 | P1 | 1 | App mở, email chưa tồn tại | Đăng ký, tick điều khoản, gửi form | Tạo tài khoản USER, đăng nhập thành công và vào app | PASS | (auto-adb) Đăng ký trong app, tick điều khoản và vào Home thành công; API-01 cũng đăng ký tài khoản test thành công. Ảnh: TC-AUTH-01_step1_register_form.png, TC-AUTH-01_step2_filled.png, TC-AUTH-01_step3_home.png. |
| TC-AUTH-02 | P1 | 1 | Đã có tài khoản test1 | Thử đăng ký lại email đó; sau đó thử email sai định dạng | Email trùng báo lỗi phù hợp; email sai định dạng bị chặn; không tạo tài khoản sai | PASS | (auto-api API-02) Đăng ký email trùng trả “Email đã tồn tại” (PASS). Email sai định dạng không thuộc Lượt 1. |
| TC-AUTH-03 | P1 | 1 | Form đăng ký đang mở | Thử lần lượt hai mật khẩu yếu | Cả hai đều bị từ chối vì thiếu điều kiện mật khẩu; không gửi đăng ký thành công | PASS | Lượt 1, release 1.0.1, emulator, 16/12: hai mật khẩu yếu bị từ chối. |
| TC-AUTH-04 | P1 | 1 | Email/mật khẩu đăng ký hợp lệ | Bỏ tick điều khoản rồi gửi form | Không cho đăng ký và chỉ rõ cần đồng ý điều khoản | PASS | Lượt 1, release 1.0.1, emulator, 16/12: bỏ tick điều khoản thì không thể gửi đăng ký. |
| TC-AUTH-05 | P1 | 1 | Tài khoản USER đã tạo | Đăng nhập đúng, đóng/mở lại app | Đăng nhập được; session vẫn còn sau khi mở lại app | PASS | Lượt 1, release 1.0.1, emulator, 16/12: đăng nhập và session còn sau khi mở lại app. |
| TC-AUTH-06 | P1 | 1 | Có tài khoản test1 | Thử đăng nhập sai mật khẩu và email chưa đăng ký | Báo sai thông tin đăng nhập; không hiện thông báo hết phiên; không vào app | PASS | (auto-api API-05; auto-espresso E2E-03) Sai mật khẩu trả lỗi xác thực. Lượt 1, release 1.0.1, emulator, 16/12: email chưa đăng ký bị từ chối tại Login. |
| TC-AUTH-07 | P1 | 1 | Đang đăng nhập USER | Đăng xuất ở Profile rồi bấm Back | Trở về màn đăng nhập/khách; Back không đưa lại màn đã đăng nhập | PASS | Lượt 1, release 1.0.1, emulator, 16/12: sau đăng xuất, Back không quay lại màn đã đăng nhập. |
| TC-AUTH-08 | P1 | 3 | Tạo user qua API với mật khẩu 6 ký tự | Đăng nhập tài khoản đó trên app | Client đăng nhập được vì login chỉ yêu cầu trường không rỗng | CHƯA CHẠY | CHƯA CHẠY – cần DB/Admin, không thuộc luồng demo. |
| TC-MENU-01 | P1 | 3 | Backend/seed chạy; ghi nhận DB trước test | Mở menu và đối chiếu danh sách với SQL | Tên, giá, danh mục và số món khớp sản phẩm available từ DB | CHƯA CHẠY (SQL) | API-07 và E2E-04 đã PASS ở mức API/UI; SQL: CHƯA CHẠY – cần DB/Admin, không thuộc luồng demo. |
| TC-MENU-02 | P1 | 1 | Có ≥2 danh mục available | Chọn lần lượt danh mục khác nhau | Danh sách chỉ còn món thuộc danh mục đã chọn; chọn tất cả khôi phục danh sách | PASS | Lượt 1, release 1.0.1, emulator, 16/12: lọc danh mục và chọn tất cả hoạt động đúng. |
| TC-MENU-03 | P1 | 1 | Có sản phẩm `Trà đào cam sả` | Tìm không dấu, có dấu và đổi hoa/thường | Các biến thể tìm được đúng món, không phân biệt dấu/hoa thường | PASS | Lượt 1, release 1.0.1, emulator, 16/12: tìm kiếm các biến thể tên trà đào trả đúng món. |
| TC-MENU-04 | P1 | 3 | Ghi lại `available` gốc của một món | Đặt món thành `available=0`; kéo làm mới hoặc đóng/mở menu | Món ngừng bán không hiện; sau đó khôi phục `available=1` | CHƯA CHẠY | CHƯA CHẠY – cần DB/Admin, không thuộc luồng demo. |
| TC-MENU-05 | P1 | 3 | Ghi lại `available` gốc của danh mục TEA | Đặt danh mục thành `available=0`; tải lại menu | Danh mục không còn để lọc và món thuộc danh mục đó không hiện; khôi phục sau test | CHƯA CHẠY | CHƯA CHẠY – cần DB/Admin, không thuộc luồng demo. |
| TC-MENU-06 | P1 | 2 | Menu đã tải xong | Tắt backend rồi mở/tải lại menu, bấm Thử lại; bật backend lại | Hiện khối lỗi và nút Thử lại; không âm thầm hiển thị menu mẫu như dữ liệu thật | PASS | Lượt 2 emulator: khối lỗi/Retry đúng; backend khởi động lại và trả dữ liệu bình thường. |
| TC-MENU-07 | P1 | 1 | Có mạng và sản phẩm có ảnh URL/WebP | Mở danh sách và chi tiết; tải ảnh xong rồi tắt mạng, mở lại | Ảnh tải đúng, không sai món; ảnh đã cache còn hiển thị khi mất mạng | PASS | (auto-adb) Menu online tải 17 món; airplane + force-stop + mở launcher lại cho khối lỗi offline “Không thể tải dữ liệu”, không crash. Ảnh: Client/docs/e2e/screens/TC-MENU-07_step1_menu_online.png, TC-MENU-07_step2_menu_offline.png. |
| TC-CART-01 | P1 | 1 | Đang đăng nhập; có món hỗ trợ tuỳ chọn | Thêm món, chọn size, đường, đá và topping rồi xác nhận | Dòng mới được tích sẵn; giỏ có đúng món, tuỳ chọn và phụ thu tương ứng | PASS | (auto-espresso E2E-05) Mở sheet tuỳ chọn, thêm món, giỏ có một dòng và tổng > 0. |
| TC-CART-02 | P1 | 1 | Giỏ có thể thêm món | Thêm cùng món/cùng tuỳ chọn hai lần, rồi thêm lại cùng món với size khác | Cùng tuỳ chọn gộp thành 1 dòng; khác tuỳ chọn thành dòng riêng | PASS | Lượt 1, release 1.0.1, emulator, 16/12: cùng tuỳ chọn được gộp; size khác tạo dòng riêng. |
| TC-CART-03 | P1 | 1 | Giỏ có một dòng số lượng ≥2 | Bấm +, bấm −; đưa số lượng về 1 rồi bấm − và thử Không/Có | +/− cập nhật số lượng; Không giữ dòng; Có xoá dòng và có thể Hoàn tác | PASS | Lượt 1, release 1.0.1, emulator, 16/12: nhánh Không, Có/xoá và Hoàn tác đã kiểm. |
| TC-CART-04 | P1 | 1 | Giỏ có ít nhất một dòng | Bấm nút × của một dòng | Dòng bị xoá; nếu có Hoàn tác thì thao tác đó khôi phục đúng dòng | PASS | Lượt 1, release 1.0.1, emulator, 16/12: xoá dòng và Hoàn tác đã kiểm. |
| TC-CART-05 | P1 | 1 | Giỏ có ≥2 dòng | Bỏ tích một dòng, xem tiền; bấm “Tất cả” | Dòng bỏ tích vẫn hiện rõ nhưng không được đặt/tính vào tổng; “Tất cả” chọn lại toàn bộ | PASS | Lượt 1, release 1.0.1, emulator, 16/12: bỏ tích không tính vào tiền; “Tất cả” chọn lại dòng. |
| TC-CART-06 | P1 | 1 | Ghi giá món và tuỳ chọn từ app | Thêm 2 ly, tự tính giá rồi so tổng giỏ | Tổng ví dụ là 96.000 VND, khớp chi tiết và tổng giỏ | PASS | Lượt 1, release 1.0.1, emulator, 16/12: tổng món và phụ thu tính tay khớp tổng giỏ. |
| TC-CART-07 | P1 | 1 | Giỏ có sản phẩm đã chọn | Đóng app hoàn toàn, mở lại và vào giỏ | Giỏ, số lượng, options và trạng thái tích được lưu đúng | PASS | Lượt 1, release 1.0.1, emulator, 16/12: giỏ, số lượng, options và trạng thái tích còn sau khi mở lại. |
| TC-CART-08 | P1 | 1 | Có thể thêm nhiều dòng và tăng số lượng | Tăng cùng món đến 100 ly rồi thử ly thứ 101; tạo 50 dòng rồi thử dòng thứ 51 nếu có đủ biến thể | Chặn vượt từng giới hạn, thông báo phù hợp; không làm sai tổng hoặc dữ liệu giỏ | UI CHƯA CHẠY; API PASS | UI không chạy – thao tác 100 lần/50 biến thể quá dài; backend chặn 101 đã PASS (API-10). |
| TC-CHECKOUT-01 | P1 | 1 | Có món đã tích trong giỏ, chưa đăng nhập | Vào Checkout; đăng nhập khi được yêu cầu | Mở Login rồi quay lại đúng Checkout, giữ giỏ/đơn dự kiến | PASS | Lượt 1, release 1.0.1, emulator, 16/12: cần đăng nhập; sau Login quay lại Checkout và giữ giỏ. |
| TC-CHECKOUT-02 | P1 | 3 | Đăng nhập; giỏ có món tích và món bỏ tích | Đặt hàng; đối chiếu `orders` và `order_details` bằng SQL | Tạo đúng một đơn PENDING; DB chỉ có món đã tích; tổng backend theo giá gốc món như ghi chú Client | CHƯA CHẠY (SQL) | API-08 và E2E-06 đã PASS ở mức API/UI; SQL: CHƯA CHẠY – cần DB/Admin, không thuộc luồng demo. |
| TC-CHECKOUT-03 | P1 | 1 | Checkout đang mở | Nhập ghi chú đủ 200 ký tự và gửi | Nhận đủ nội dung hợp lệ hoặc chặn đúng giới hạn đã thiết kế; không crash/mất dữ liệu im lặng | PASS | Lượt 1, release 1.0.1, emulator, 16/12: ghi chú dài được xử lý đúng, không crash. |
| TC-CHECKOUT-04 | P1 | 1 | Có đơn sẵn sàng gửi | Bấm Đặt hàng liên tục/nhanh nhiều lần | Chỉ tạo một đơn; nút/tiến trình chặn gửi lặp | PASS | (auto-espresso E2E-10) Bấm nút hai lần đồng bộ; GET /orders/my xác nhận số đơn tăng đúng một. PASS. Ảnh: `Client/docs/e2e/screens/E2E-10.png`. Đã sửa ở commit `97e95be` và `7db5624`. |
| TC-CHECKOUT-05 | P1 | 1 | Checkout có món đã tích | Bật chế độ máy bay đúng lúc gửi, sau đó bật lại | Báo lỗi mạng rõ ràng, không báo thành công giả; có thể thử lại an toàn | PASS | Lượt 1 emulator: xử lý mạng và đặt lại PASS; không crash. |
| TC-CHECKOUT-06 | P1 | 2 | Checkout có món đã tích | Dừng backend rồi bấm Đặt hàng | Báo lỗi kết nối, không crash và không tạo đơn giả | PASS | Lượt 2 emulator: báo lỗi kết nối, không OrderSuccess/đơn giả, không crash. Backend đã được khởi động lại. |
| TC-CHECKOUT-07 | P1 | 3 | Checkout có món; biết productId | Đặt `available=0` trong DB ngay trước khi gửi | Backend từ chối; Client báo “Sản phẩm đang ngừng bán”; không tạo đơn | CHƯA CHẠY | CHƯA CHẠY – cần DB/Admin, không thuộc luồng demo. |
| TC-CHECKOUT-08 | P1 | 1 | Checkout đang gửi đơn | Xoay màn hình trong lúc tiến trình đang chạy | Không tạo hai đơn, không mất trạng thái hoặc crash; kết quả cuối cùng hiển thị đúng | PASS | Lượt 1 emulator: PASS theo kết quả người kiểm thử; không crash. |
| TC-ORDERS-01 | P1 | 1 | USER 1 có ít nhất hai đơn | Mở lịch sử đơn | Đơn mới nhất nằm trên cùng; đơn mới có nhãn “CHỜ XÁC NHẬN” | PASS | (auto-espresso E2E-07; auto-api API-11) Đơn mới nhất của user nằm trên cùng và có nhãn “CHỜ XÁC NHẬN”. |
| TC-ORDERS-02 | P1 | 3 | Có đơn mới | So tổng hiển thị Client với DB | Client dùng itemsSubtotal cục bộ gồm phụ thu; backend `orders.total_amount` hiện vẫn chỉ giá gốc món. | CHƯA CHẠY (DB) | UI Lượt 1 sau final-02 PASS: tổng khớp ở 4 màn. Đối chiếu DB: CHƯA CHẠY – cần DB/Admin, không thuộc luồng demo. |
| TC-ORDERS-03 | P1 | 3 | Có đơn PENDING và tài khoản Admin đã tạo | Admin đổi PREPARING rồi COMPLETED; kéo làm mới Client và mở lịch sử trạng thái | Client cập nhật trạng thái; lịch sử hiện đúng thứ tự PENDING → PREPARING → COMPLETED | CHƯA CHẠY | API-13/API-15 đã PASS ở mức API; CHƯA CHẠY – cần DB/Admin, không thuộc luồng demo; xác nhận khi tập demo cùng Thành viên 2. |
| TC-ORDERS-04 | P1 | 3 | Có nhiều đơn ở các trạng thái | Dùng chip lọc từng trạng thái | Mỗi chip chỉ hiển thị đơn phù hợp; bỏ lọc hiển thị lại tất cả | CHƯA CHẠY | CHƯA CHẠY – cần DB/Admin, không thuộc luồng demo. |
| TC-ORDERS-05 | P1 | 3 | USER 1 có đơn; USER 2 đã đăng ký | Đăng nhập test2, mở lịch sử đơn | USER 2 không thấy đơn của USER 1 | CHƯA CHẠY (UI) | API-12 đã PASS ở mức API; UI: CHƯA CHẠY – cần DB/Admin, không thuộc luồng demo. |
| TC-ORDERS-06 | P1 | 1 | USER 1 đã có đơn | Đóng app, mở lại, xem lịch sử | Đơn vẫn tải từ backend và nội dung chính còn đúng | PASS | Lượt 1, release 1.0.1, emulator, 16/12: lịch sử tải lại đúng sau khi mở lại app. |
| TC-ORDERS-07 | P1 | 1 | Có đơn đã hoàn thành hoặc đơn phù hợp để đặt lại | Chọn “Đặt lại đơn này” | Món được đưa lại vào giỏ với dữ liệu hợp lệ; sản phẩm ngừng bán được xử lý rõ ràng | PASS | Lượt 1, release 1.0.1, emulator, 16/12: đặt lại đơn đưa món hợp lệ vào giỏ. |
| TC-PROFILE-01 | P1 | 1 | Đăng nhập test1 | Mở Profile | Hiện tên và email thật từ backend, đúng tài khoản | PASS | (auto-api API-17) GET /users/me trả email đúng tài khoản. Lượt 1, release 1.0.1, emulator, 16/12: tên và email hiển thị đúng trên Profile. |
| TC-PROFILE-02 | P1 | 1 | Đăng nhập; tên hiện tại đã ghi lại | Sửa tên, lưu rồi kiểm tra `GET /api/users/me` hoặc DB | Tên mới hiển thị và được lưu vào `users.name` | PASS | (auto-api API-18) API lưu tên mới. Lượt 1, release 1.0.1, emulator, 16/12: sửa tên trên Edit Profile và hiển thị tên mới. |
| TC-PROFILE-03 | P1 | 1 | Màn sửa profile mở | Thử tên rỗng và tên 101 ký tự | Cả hai bị chặn/hiện lỗi; dữ liệu cũ không bị ghi đè sai | PASS | Lượt 1, release 1.0.1, emulator, 16/12: tên rỗng và 101 ký tự bị chặn. |
| TC-PROFILE-04 | P1 | 1 | Màn sửa profile mở; mật khẩu tài khoản đang có | Nhập số điện thoại sai định dạng; vào Đổi mật khẩu | SĐT sai được báo lỗi; Đổi mật khẩu báo “đang phát triển”, không giả vờ đổi thành công | PASS | Lượt 1, release 1.0.1, emulator, 16/12: SĐT sai được báo; Đổi mật khẩu hiện “đang phát triển”. |
| TC-SESSION-01 | P1 | 2 | Backend chạy với `JWT_EXPIRATION=120000`; đăng nhập và giữ giỏ | Chờ token hết hạn, mở Đơn hàng | Bị đưa về Login với thông báo hết phiên; đăng nhập lại quay về đúng màn; giỏ còn nguyên | PASS | V12-03 kiểm trên bản debug: a về Login; b đăng nhập lại về “Lịch sử đơn hàng”; c giỏ còn Nâu đá; d Login kèm toast hết phiên. Script ghi FAIL vì đếm theo package release trong khi app chạy debug (`.debug`), nên LoginActivity=0; top chỉ cho thấy một Login, không có bằng chứng mở hai Login. |
| TC-SESSION-02 | P1 | 2 | Đăng nhập; App Inspection truy cập SharedPreferences | Sửa token trong `moc_mien_api_session` thành giá trị sai, mở Đơn hàng | Xử lý như 401/hết phiên, xoá session sai và yêu cầu đăng nhập lại; không crash | PASS | Lượt 2 debug emulator: token sai được xử lý về Login một lần, không crash; API-16 đã PASS ở mức API trước đó. |
| TC-CHUNG-01 | P1 | 1 | Đăng nhập và backend sẵn sàng | Xoay màn lần lượt ở Home, Menu, Giỏ | Mỗi màn giữ trạng thái hợp lý, không crash hoặc gửi lặp đơn | PASS | (auto-adb) Landscape tại Home/Menu/Giỏ; PID còn, logcat crash không có dòng mới. XEM ẢNH: Client/docs/e2e/screens/TC-CHUNG-01_home_landscape.png, TC-CHUNG-01_menu_landscape.png, TC-CHUNG-01_cart_landscape.png. |
| TC-CHUNG-02 | P1 | 1 | Đang ở các màn chính và màn con | Bấm Back tuần tự từ từng màn | Back về đúng màn trước; không kẹt, không quay lại màn đã logout | PASS | (auto-adb) Back 3 lần từ Giỏ; không về Login, PID còn, logcat crash không có dòng mới. XEM ẢNH: Client/docs/e2e/screens/TC-CHUNG-02_back_1.png, TC-CHUNG-02_back_2.png, TC-CHUNG-02_back_3.png. |
| TC-CHUNG-03 | P1 | 1 | App đang tải menu/đơn | Bật chế độ máy bay, thử thao tác, bật lại và retry | Có trạng thái lỗi mạng rõ ràng; retry sau khi có mạng hoạt động, không crash | PASS | Lượt 1, release 1.0.1, emulator, 16/12: offline hiện thông báo; retry sau khi bật mạng hoạt động, app không crash. |
| TC-CHUNG-04 | P2 | 1 | Thiết bị có cỡ chữ lớn nhất và Dark theme hệ thống | Mở các màn chính | Nội dung/nút vẫn đọc và thao tác được; màu chữ/nền còn tương phản | PASS | (auto-adb + xem ảnh) PASS – nền vẫn sáng, chữ không bị cắt; chip danh mục bị cắt nhưng cuộn ngang được. TC-CHUNG-04_menu2_large_dark.png là ảnh Menu, đã đổi tên thành TC-CHUNG-04_menu2_large_dark.png; màn Giỏ chưa chụp. Ảnh Home/Menu/Menu2/Profile trong Client/docs/e2e/screens/. |
| TC-CHUNG-05 | P2 | 1 | Emulator cấu hình màn nhỏ | Chạy luồng chính trên 360×640 | Không mất nút quan trọng; màn cuộn được và không che thao tác chính | PASS | (auto-adb + xem ảnh) PASS – Home/Menu/Giỏ/Checkout hiển thị đủ; nút Thanh toán không bị che. |
| TC-CHUNG-06 | P1 | 1 | Home hiển thị ít nhất một món không có rating | Mở Home, kiểm tra rating trên thẻ món | Ẩn view rating khi chưa có lượt đánh giá | PASS | (auto-espresso E2E-09) Thẻ đầu tiên trong danh sách Home có `drinkRating=GONE`. PASS. Ảnh: `Client/docs/e2e/screens/E2E-09.png`. Đã sửa ở commit `2c79833`. |

### Các kiểm tra ngoài 50 case

| Mã | Mức | Lượt | Điều kiện | Bước | Kỳ vọng | Kết quả | Ảnh/Ghi chú |
|---|---|---:|---|---|---|---|---|
| V12-02-LOGIN | P1 | 1 | Form Login đã nhập dữ liệu test | Nhập dữ liệu rồi xoay màn dọc→ngang→dọc | Dữ liệu form còn sau khi xoay | PASS | Lượt 1: dữ liệu còn sau khi xoay dọc→ngang→dọc. |
| V12-02-REGISTER | P1 | 1 | Form Register nhập dữ liệu giả, tick điều khoản | Nhập dữ liệu rồi xoay màn dọc→ngang→dọc | Dữ liệu form và tick được giữ | PASS | Lượt 1: dữ liệu và tick còn sau khi xoay dọc→ngang→dọc. |
| V12-02-CHECKOUT | P1 | 1 | Checkout có món, địa chỉ và phương thức chọn | Nhập dữ liệu rồi xoay màn dọc→ngang→dọc | Dữ liệu checkout được giữ | PASS | Lượt 1: dữ liệu còn sau khi xoay dọc→ngang→dọc. |
| V12-03 token expiry | P1 | 2 | Backend JWT_EXPIRATION=60000; app debug đăng nhập và có món trong giỏ | Chạy day12-token.ps1; đối chiếu package app đang cài với tham số đếm | Hết hạn mở Login; đăng nhập lại về Lịch sử đơn hàng; giỏ còn món | PASS (kiểm trên bản debug) | 03a về Login; 03b đăng nhập lại về “Lịch sử đơn hàng”; 03c giỏ còn “Nâu đá”; 03d Login + toast “Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại”. Script báo FAIL vì app `.debug` nhưng đếm package release nên LoginActivity=0; top chỉ có một Login, không có bằng chứng mở hai Login. Ảnh V12-03a-orders-expired.png đến V12-03d-detail-expired.png. |
| Smoke xoay Giỏ/Checkout | P1 | 1 | Release 1.0.1, dữ liệu trong giỏ/checkout | Xoay dọc/ngang rồi quay lại | Dữ liệu còn; app không crash | PASS | Lượt 1, release 1.0.1, emulator, 16/12: dữ liệu còn sau xoay, không crash. |
| Smoke kéo làm mới lịch sử | P1 | 1 | Orders có ít nhất một đơn | Kéo danh sách xuống | Danh sách tải lại, không nhân đôi/biến mất đơn | PASS | Lượt 1, release 1.0.1, emulator, 16/12: lịch sử tải lại, đơn không nhân đôi/biến mất. |
| TC-CHUNG-05 360×640 | P2 | 1 | Emulator cấu hình 360×640dp | Chạy màn Home/Menu/Cart/Checkout | Nút chính dùng được | PASS cũ | Theo E2E_TEST_PLAN |
| TC-CHUNG-04 font/dark | P2 | 1 | Font scale lớn, dark mode | Mở màn chính | Nội dung đọc được | PASS một phần cũ | Cart chưa có ảnh |
| Máy thật | P2 | — | Điện thoại sẵn có | Cài release và smoke | Hoạt động qua IP LAN | CHƯA CHẠY | Chưa xác nhận có máy |

## Hướng dẫn chạy theo lượt

Mỗi case trong các bảng dưới đây: ghi **y** nếu thấy đúng kỳ vọng, **n** nếu không; thêm ghi chú/ảnh/số đơn. Không ghi mật khẩu hay token. Dùng email giả `demo14.<mã>@example.com`, tên `Demo`, SĐT `0900000000`, địa chỉ `1 Đường Demo`. Giữ thông tin truy cập đăng nhập ở ngoài repo.

### LƯỢT 1 — UI thường, APK release 1.0.1

**Chuẩn bị:** MySQL/backend đang chạy thông thường, không đặt JWT_EXPIRATION; cài APK release 1.0.1 cùng keystore; emulator Pixel_6a API 37; Always finish activities/Don't keep activities tắt, máy bay tắt. Có một tài khoản dự phòng `demo.backup@example.com` với đơn; ghi trạng thái ban đầu. Với demo từ đầu, `adb shell pm clear com.coffeeshop.client`, sau đó đăng ký `demo14.<mã>@example.com`. Cần hai tài khoản giả cho AUTH-06/ORDERS-05. **QA_PREP hỏi Thành viên 3:** Backend sẽ bổ sung tổng món gồm size/topping, phí giao hàng và voucher vào `orders.total_amount` khi nào?

| # | Case / thao tác | Đạt khi thấy | Kết quả y/n + ghi chú |
|---:|---|---|---|
| 1 | P0: Splash → Chào mừng → Đăng ký; nhập tên Demo, email mới, SĐT 0900000000, địa chỉ 1 Đường Demo nếu được hỏi, tick điều khoản và tạo tài khoản | Vào Trang chủ, không báo lỗi | |
| 2 | Home tải món/ảnh; mở Thực đơn; lọc 2 danh mục, tìm `tra dao` rồi `Trà đào` | Danh sách lọc đúng; tìm không phân biệt dấu | |
| 3 | Mở Chi tiết món; chọn size/đường/đá/topping; thêm giỏ | Tùy chọn/phụ thu thể hiện đúng | |
| 4 | Trong Giỏ: thêm cùng món/cùng tùy chọn (gộp), khác size (dòng riêng); +/−; bấm ×; kiểm Có → Hoàn tác và Không | Mỗi thao tác cập nhật đúng, Hoàn tác trả dòng | |
| 5 | CART-05 bỏ tích một dòng rồi chọn Tất cả; CART-06 tính tổng; CART-07 force-stop/mở lại; CART-08: UI không chạy – thao tác 100 lần/50 biến thể quá dài; backend chặn 101 đã PASS (API-10) | Tổng chỉ tính dòng được chọn; giỏ giữ; giới hạn chặn; nếu thiếu biến thể ghi lý do | |
| 6 | CART-06 phép tính mẫu theo code: giá base 35.000 + size M 6.000 + topping pearls 7.000 = 48.000/ly; 2 ly = 96.000đ | Giá phụ thu và tổng đúng theo từng dòng; topping lấy từ OptionsConfig | |
| 7 | Đăng xuất trước; thêm 1 món vào giỏ khi chưa đăng nhập, rồi mới vào Checkout. Đăng nhập để quay lại; nhập ghi chú 200 ký tự; xác nhận Tiền món/Phí giao hàng/Giảm giá/Cần thanh toán | Quay về Checkout còn dữ liệu; ghi chú hợp lệ; tổng đúng theo Client | |
| 8 | CHECKOUT-05 bật máy bay ngay lúc gửi, kiểm báo lỗi, tắt máy bay; thử lại đơn hợp lệ. CHECKOUT-08 xoay khi đang gửi | Mạng lỗi được báo rõ; đặt lại được; tiến trình hoàn tất ổn định | CHECKOUT-05 PASS; CHECKOUT-08 PASS; không crash. |
| 9 | Đặt một đơn demo; ghi mã đơn. Mở Đơn hàng, kéo làm mới; mở chi tiết và xem timeline; đặt lại đơn nếu phù hợp | Mã đơn đúng; lịch sử và chi tiết tải; đặt lại trả món vào giỏ. Bước Admin đổi trạng thái xác nhận khi tập demo cùng Thành viên 2. | |
| 10 | Profile: đổi tên; thử tên rỗng, 101 ký tự; thử SĐT sai và mở Đổi mật khẩu; đăng xuất, bấm Back | Validation rõ; mật khẩu báo đang phát triển; Back không vào lại session cũ | |
| 11 | AUTH-03 thử mật khẩu yếu `12345678`, `abcdefgh`; AUTH-04 bỏ tick điều khoản; AUTH-05 đóng/mở; AUTH-06 email chưa tồn tại; AUTH-07 Back sau logout | Validation/session/navigation đúng theo bảng case | |
| 12 | V12-02-LOGIN/REGISTER/CHECKOUT: nhập dữ liệu rồi xoay màn (dọc→ngang→dọc), kiểm dữ liệu còn. CHUNG-03 airplane trong lúc tải rồi bật lại/Thử lại | Form giữ trạng thái; offline có thông báo, retry hoạt động | |
| 13 | Chụp xoay Giỏ/Checkout; mở Orders và kéo làm mới; trong profile dùng dữ liệu fake | Không mất dữ liệu; không crash | |

**Phục hồi:** Tắt máy bay, bật lại mạng; đóng app và giữ tài khoản/đơn giả để đối chiếu. Không xóa đơn test khỏi DB nếu chưa có câu SQL khôi phục phù hợp.

**Ghi kết quả từng case:** Lượt 1 release 1.0.1/emulator: tất cả case chạy được PASS; CART-08 UI không chạy vì thao tác 100 lần/50 biến thể quá dài, backend chặn 101 PASS (API-10). P0 các bước Lượt 1 PASS sau khi final-02 được kiểm lại. Không crash. CHECKOUT-05 phần mạng PASS. AUTH-03 [ ] AUTH-04 [ ] AUTH-05 [ ] AUTH-06 [ ] AUTH-07 [ ] MENU-02 [ ] MENU-03 [ ] CART-02 [ ] CART-03 [ ] CART-04 [ ] CART-05 [ ] CART-06 [ ] CART-07 [ ] CART-08 [ ] CHECKOUT-01 [ ] CHECKOUT-03 [ ] CHECKOUT-05 [ ] CHECKOUT-08 [ ] ORDERS-06 [ ] ORDERS-07 [ ] PROFILE-01 UI [ ] PROFILE-02 UI [ ] PROFILE-03 [ ] PROFILE-04 [ ] CHUNG-03 [ ] V12-02-LOGIN [ ] V12-02-REGISTER [ ] V12-02-CHECKOUT [ ] xoay Giỏ/Checkout [ ] kéo làm mới Orders [ ] P0 demo [ ].

### LƯỢT 2 — Backend tắt / JWT ngắn

**Chuẩn bị:** Ghi trạng thái backend; mở PowerShell tại thư mục `backend`. V12-03 trong lượt đã kiểm trên bản debug; tham số script đếm package release nên LoginActivity=0 là sai lệch bộ đếm. SESSION-02 cũng dùng package debug và App Inspection.

1. MENU-06: để Menu đã tải, Ctrl+C backend, force-stop/mở lại app rồi vào Thực đơn → xác nhận khối lỗi và nút Thử lại, không hiện dữ liệu giả.
2. CHECKOUT-06: khởi động backend bình thường lại, có món trong giỏ, Ctrl+C backend ngay trước Đặt hàng → xác nhận báo lỗi, không OrderSuccess/đơn giả; bật backend lại.
3. Mở PowerShell backend: `$env:JWT_EXPIRATION='60000'; .\mvnw.cmd spring-boot:run`. Với V12-03 mở bản debug, đăng nhập và đảm bảo giỏ có một món; truyền package đúng khi khởi chạy script:

```powershell
.\Client\docs\e2e\day12-token.ps1 -Package com.coffeeshop.client.debug
```

4. Theo prompt script, chờ hết hạn rồi mở Đơn hàng. Ghi ảnh/activity/Login count; đăng nhập lại và xác nhận Orders/giỏ. Chờ lượt detail expiry, ghi kết quả. Đây là SESSION-01 + V12-03.
5. SESSION-02: mở debug build, Android Studio App Inspection → SharedPreferences `moc_mien_api_session`; thay token bằng chuỗi giả, mở Orders → xác nhận xử lý 401, chuyển Login một lần, không crash.

**Phục hồi bắt buộc:** Ctrl+C backend; chạy `Remove-Item Env:JWT_EXPIRATION`; khởi động backend lại; xác nhận `/api/products` trả dữ liệu. Không giữ app với token giả.

**Ghi kết quả:** MENU-06 [x] CHECKOUT-06 [x] SESSION-01 [x] V12-03 [x] SESSION-02 [x]. Backend đã trả về bình thường, đã bỏ `JWT_EXPIRATION`.

### LƯỢT 3 — DB/Admin

**Chuẩn bị:** MySQL Workbench kết nối DB `coffee_shop` bằng user `coffee_app`; chụp/ghi giá trị gốc trước mọi UPDATE; cùng session để giữ biến `@..._before`. Dùng Admin app `admin/artifacts/MocMienAdmin-debug.apk`. Không sửa production.

1. MENU-01: đối chiếu `SELECT id,name,price,category,available FROM products WHERE available=1 ORDER BY id;` với Menu.
2. MENU-04: chọn một sản phẩm có sẵn, giữ và restore giá trị ban đầu như dưới (thay `@target_product_id` bằng ID đã chọn):

```sql
SELECT id, available FROM products WHERE id = @target_product_id;
SET @menu04_available_before := (SELECT available FROM products WHERE id = @target_product_id);
UPDATE products SET available = 0 WHERE id = @target_product_id;
SELECT id, available FROM products WHERE id = @target_product_id;
-- Sau khi xác nhận app không hiện món:
UPDATE products SET available = @menu04_available_before WHERE id = @target_product_id;
SELECT id, available FROM products WHERE id = @target_product_id;
```

3. MENU-05: lấy category TEA và restore đúng trạng thái gốc:

```sql
SELECT id, code, available FROM categories WHERE code = 'TEA';
SET @menu05_available_before := (SELECT available FROM categories WHERE code = 'TEA');
UPDATE categories SET available = 0 WHERE code = 'TEA';
SELECT id, code, available FROM categories WHERE code = 'TEA';
-- Sau khi kiểm tra UI:
UPDATE categories SET available = @menu05_available_before WHERE code = 'TEA';
SELECT id, code, available FROM categories WHERE code = 'TEA';
```

4. CHECKOUT-02: đặt một đơn giả có dòng chọn/bỏ chọn; đối chiếu đơn và chi tiết:

```sql
SELECT o.id, u.email, o.total_amount, o.status FROM orders o JOIN users u ON u.id=o.user_id WHERE u.email='demo14.<mã>@example.com' ORDER BY o.id DESC;
SELECT od.order_id, od.product_id, od.product_name, od.unit_price, od.quantity, od.line_total FROM order_details od WHERE od.order_id = <ORDER_ID>;
```

5. CHECKOUT-07: giữ @available gốc, đổi sản phẩm có trong giỏ sang unavailable ngay trước submit, xác nhận từ chối rồi restore:

```sql
SELECT id, available FROM products WHERE id = @target_product_id;
SET @checkout07_available_before := (SELECT available FROM products WHERE id = @target_product_id);
UPDATE products SET available = 0 WHERE id = @target_product_id;
SELECT id, available FROM products WHERE id = @target_product_id;
-- Sau khi app từ chối đặt:
UPDATE products SET available = @checkout07_available_before WHERE id = @target_product_id;
SELECT id, available FROM products WHERE id = @target_product_id;
```

6. ORDERS-02: Client lấy Tiền món từ `OrderExtras.itemsSubtotal` nếu >0; Cần thanh toán = itemsSubtotal + shippingFee − discount. Với đơn cũ có extras nhưng `itemsSubtotal=0`, dùng backend total + phí − giảm; không có extras thì dùng backend total. So sánh `orders.total_amount` vẫn chỉ thấy giá gốc món cho tới khi Thành viên 3 cập nhật backend.
7. ORDERS-03: nếu cần ADMIN mới, dùng hướng dẫn ADMIN ở trên; Admin app đổi PENDING→PREPARING→COMPLETED, Client kéo làm mới và kiểm timeline. ORDERS-04 cần ít nhất đơn PENDING/PREPARING/COMPLETED/CANCELLED; không tạo trạng thái giả trong DB.
8. ORDERS-05 UI: đăng nhập tài khoản thứ hai `demo2.<mã>@example.com`, xác nhận không thấy đơn đầu tiên.
9. AUTH-08: đăng ký user demo có mật khẩu 6 ký tự qua API; nhập mật khẩu bằng prompt riêng, không đưa giá trị bí mật vào history/file:

```powershell
$secure = Read-Host 'Nhap mat khau test 6 ky tu' -AsSecureString
$ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
try { $pwd = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr); $body = @{name='Demo';email='auth08.demo@example.com';password=$pwd} | ConvertTo-Json; Invoke-RestMethod -Method Post -Uri 'http://localhost:8080/api/auth/register' -ContentType 'application/json' -Body $body }
finally { if($ptr -ne [IntPtr]::Zero){[Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr)}; $secure.Dispose(); $pwd=$null; $body=$null }
```

**Phục hồi:** xác nhận SELECT cuối cho các trường updated khớp giá trị ban đầu; role ADMIN đổi về role đã lưu; không để category/product unavailable. Ghi mọi đơn demo theo ID, không xóa dữ liệu không thuộc test.

**Kết quả Lượt 3:** KHÔNG CHẠY trong Ngày 14. MENU-01 (SQL), MENU-04, MENU-05, CHECKOUT-02 (SQL), CHECKOUT-07, ORDERS-02 (DB), ORDERS-03, ORDERS-04, ORDERS-05 (UI), AUTH-08: **CHƯA CHẠY – cần DB/Admin, không thuộc luồng demo**. ORDERS-03 xác nhận khi tập demo cùng Thành viên 2. Các kết quả API-level đã PASS (API-07, API-08, API-12, API-13/API-15) được giữ nguyên.

### Kết quả tự động hiện có và kết luận tạm

- Tổng coverage 50 case: **39 PASS, 0 FAIL, 11 CHƯA CHẠY**. Trong 11 mục còn lại, 10 case cần DB/Admin; CART-08 UI chưa chạy do thao tác quá dài, còn backend API-10 PASS.
- Unit test: **46/46 PASS**; `:client:assembleDebug`: PASS trên mã hiện tại.
- API smoke **18/18 PASS**; Espresso `:client:connectedDebugAndroidTest` **10/10 PASS** trên Pixel_6a API 37 sau commit `54c18e5`.
- Espresso lần 8/10 có E06 chờ nút `btnPlaceOrder` ngoài màn hình; helper cuộn được thêm ở `54c18e5`. Lần 0/10 sau đó do backend/emulator mất kết nối `10.0.2.2:8080`; chạy lại đạt 10/10 PASS.
- `:client:assembleDebugAndroidTest` trong môi trường phát triển chưa hoàn tất do Gradle không tải được AndroidX Test/Android Gradle Plugin từ Google Maven; connected test được người dùng chạy thành công trên Pixel_6a API 37.
- P0: PASS 100% cho các bước Lượt 1 trên emulator với release 1.0.1 build sau final-02; tiền đơn size M + topping khớp ở Checkout, OrderSuccess, danh sách đơn và OrderDetail. Ngoại lệ duy nhất là bước Admin đổi trạng thái, xác nhận khi tập demo cùng Thành viên 2.
- P1: Lượt 1 PASS, trừ CART-08 UI không chạy (API-10 PASS); MENU-06, CHECKOUT-06, SESSION-01/02 và V12-03 Lượt 2 PASS. Các case Lượt 3 cần DB/Admin chưa chạy.
- Lượt 3 DB/Admin: KHÔNG CHẠY trong Ngày 14; các case nêu trên cần DB/Admin và không thuộc luồng demo. API-level PASS được giữ lại.
- P2: emulator 360×640 và font/dark mode có kết quả cũ; máy thật CHƯA CHẠY.
- B5: P0 PASS 100% (trừ bước Admin đổi trạng thái, xác nhận khi tập demo cùng Thành viên 2). Không còn Blocker/Critical; final-01 và final-02 đã sửa và kiểm.

## PHẦN F — Checklist trước khi merge vào main

- [ ] Xác nhận nhánh đích và cập nhật `main` từ remote; không merge nhầm nhánh.
- [ ] Kiểm tra `git status --short`, giữ riêng artifact emulator/đầu ra cá nhân chưa được yêu cầu đưa vào commit.
- [ ] Đọc `git log --oneline main..HEAD` và `git diff --stat main...HEAD`; xác nhận chỉ gồm thay đổi Client đã duyệt.
- [ ] Chạy `:client:testDebugUnitTest :client:assembleDebug`; ghi kết quả build và test vào báo cáo merge.
- [ ] Đối chiếu lại versionName 1.0.1, cấu hình API/base URL và danh sách file mới; kiểm tra không có token, mật khẩu hoặc dữ liệu cá nhân.
- [ ] Cập nhật nhánh làm việc từ `main`, giải quyết conflict, rồi chạy lại kiểm tra trước khi tạo merge request/merge.
- [ ] Sau khi merge được duyệt, xác nhận commit merge trên `main` và cập nhật trạng thái tài liệu; không push/deploy ngoài quy trình nhóm.
