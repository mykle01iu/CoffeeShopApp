# Báo cáo sửa lỗi Client – Ngày 12

Nhánh `client/bugfix`; không sửa `backend/` hoặc `admin/`, không push. Các bài test phụ thuộc cấu hình backend/Admin hoặc tương tác tay được đánh dấu chưa kiểm, không suy diễn PASS.

## Bug đã xử lý

| Bug | Mức độ | Nguyên nhân gốc | File sửa | Cách kiểm lại | Commit | Trạng thái |
|---|---|---|---|---|---|---|
| bug-01 | Blocker | XML `menuProductRows` và kiểu `RecyclerView` trong Java không khớp | Đã sửa Ngày 11 trong `activity_menu.xml` | E2E-04 và E2E-05 PASS; Menu hiện danh sách và thêm món | Đã merge trước nhánh này | Đã sửa; không sửa Ngày 12 |
| bug-02 | Minor | Menu hiển thị cache khi offline mà không báo trạng thái mạng | `HomeActivity.java`, `MenuActivity.java`, `strings.xml` | Unit test/build PASS; airplane-mode sau sửa chưa chạy lại | `5b7f02a` | Đã sửa; cần kiểm lại offline trên máy |
| bug-03 | Minor | Adapter luôn gán rating `0.0`; một số view rating không được ẩn | Các adapter Home/catalog, `ProductDetailActivity.java`, `MenuActivity.java`, `MainFlowE2ETest.java` | Espresso E2E-09 PASS; kiểm các rating view ở trạng thái `GONE` | `2c79833` | Đã sửa |
| bug-04 | Critical | Cờ `placing` thuộc Activity; request và kết quả không được giữ qua recreation | `OrderRepository.java`, `CheckoutActivity.java`, `strings.xml` | Espresso E2E-10 PASS: hai lần bấm đồng bộ làm số đơn API tăng một; xoay/Don't keep activities khi request đang chạy chưa kiểm trực tiếp | `97e95be`, `7db5624`, `330d5e7` | Đã sửa; recreation cần xác nhận tay |
| bug-05 | Major | Auth expiry handler không chống nhiều phản hồi 401 mở nhiều Login | `AuthExpiredHelper.java`, `LoginActivity.java` | Unit test/build PASS; SESSION-01/V12-03 PASS ở Lượt 2 trên emulator; nhiều 401 đồng thời chưa stress test riêng | `526176e` | Đã sửa và xác nhận token expiry; stress test nhiều 401 chưa chạy |
| bug-06 | Major | Một số hành động ghi chỉ disable nút mà thiếu cờ boolean; callback dùng lifecycle check không thống nhất | `LoginActivity.java`, `RegisterActivity.java`, `EditProfileActivity.java`, `OrderDetailActivity.java`, `HomeActivity.java`, `MenuActivity.java`, `ProductDetailActivity.java`, `SplashActivity.java`; `Client/docs/bugs/bug-06.md` | Unit test/build và Espresso PASS; bấm nhanh tay trên từng màn chưa kiểm | `79d63ef` | Đã sửa; thao tác tay cần Final QA |

## Xoay màn / Back / request trùng / token

| Màn | Xoay / tạo lại Activity | Back | Request trùng | Token 401 / hết hạn |
|---|---|---|---|---|
| Login | Chưa kiểm với `always_finish_activities=1` | E2E-02 đăng nhập/đăng xuất PASS; Back sau logout chưa kiểm | Cờ `loginInFlight` và nút khóa; chưa stress test tay | Login đóng sẽ reset cờ chống mở chồng; 401 thực tế chưa kiểm |
| Register | Chưa kiểm recreation | E2E-01 đăng ký vào Home PASS; Back chưa kiểm | Cờ `registerInFlight`; chưa stress test tay | Không gọi API cần phiên trong màn này |
| Cart | Xoay cơ bản TC-CHUNG-01 trước đó PASS; recreation chưa kiểm | Back từ Giỏ trong TC-CHUNG-02 trước đó PASS | Không có thao tác ghi API ở màn này; chưa test thao tác nhanh tay | Giỏ giữ nguyên khi interceptor xóa phiên theo code; chưa xác nhận bằng JWT hết hạn |
| Checkout | Đã lưu địa chỉ, phương thức thanh toán, voucher, ghi chú; tạo lại trong lúc gửi chưa kiểm trực tiếp | Back sau OrderSuccess về Home theo luồng hiện có; chưa kiểm ADB Ngày 12 | `OrderRepository` static in-flight; E2E-10 PASS; chưa bấm ADB 5 lần | Handler 401 mở một Login; giữ giỏ theo code; chưa test token thật hoặc hủy Login |
| Orders | Filter lưu qua instance state; recreation chưa kiểm | Back chưa kiểm riêng | Retry/API tải đơn có cờ `loading`; chưa stress test | Request 401 gọi AuthExpiredHelper; luồng quay lại/chọn đúng màn chưa chạy |
| OrderDetail | Cache đơn và cờ `fetchingOrder`; recreation chưa kiểm | Nút Back kết thúc màn về màn trước theo code; chưa ADB kiểm | Reorder có cờ `reordering`; chưa stress test | Lấy đơn/lịch sử 401 có handler; chưa kiểm nhiều 401 hoặc hủy Login |
| Profile | Chưa kiểm recreation | Back chưa kiểm riêng | Tải Profile callback có UiGuard; không có thao tác ghi tại màn này | `users/me` 401 có AuthExpiredHelper; chưa kiểm expiry |
| EditProfile | EditText/radio giữ state Android; recreation chưa kiểm | Back chưa kiểm riêng | `savingProfile` và nút khóa; chưa stress test | Update 401 có AuthExpiredHelper; return code 804 chưa kiểm thực tế |

## Kết quả lệnh kiểm tra

| Lệnh | Kết quả |
|---|---|
| `:client:testDebugUnitTest` | PASS; 46 JVM tests. |
| `:client:assembleDebug` | PASS. |
| `:client:connectedDebugAndroidTest` | Lần chạy gần nhất 8/10; E06 timeout vì btnPlaceOrder ngoài viewport, E07 không có đơn do E06 không tạo đơn. Test đã sửa helper cuộn chung; cần chạy lại connected suite. |
| `:client:assembleDebugAndroidTest` | Chưa build được trong môi trường hiện tại: Gradle không tải được artifact AndroidX Test/Android Gradle plugin từ Google Maven (socket permission denied), kể cả khi chạy với quyền ngoài sandbox. |
| `Client/docs/e2e/api-smoke.ps1` | 18 PASS, 0 FAIL; Admin status tests được bỏ qua do không có credential. |

Ngày 11 kết thúc với **49 case: 17 pass, 1 fail, 31 chưa chạy**; tổng hợp Final QA hiện có **50 case: 22 pass, 0 fail, 28 chưa chạy**. Lượt 3 DB/Admin không chạy; các phần SQL/UI tương ứng giữ CHƯA CHẠY dù API-level liên quan đã PASS. Xem trạng thái từng case trong `E2E_TEST_PLAN.md`.

## Lệnh cần người phụ trách chạy

Ẩn và khôi phục sản phẩm bằng SQL, ghi lại giá trị ban đầu:

```sql
UPDATE products SET available = 0 WHERE id = <PRODUCT_ID>;
UPDATE products SET available = 1 WHERE id = <PRODUCT_ID>;
```

Chạy backend với JWT hết hạn nhanh:

```powershell
$env:JWT_EXPIRATION = '60000'
.\mvnw.cmd spring-boot:run
```

Đổi trạng thái đơn cần tài khoản Admin do người phụ trách cấu hình trong session PowerShell:

```powershell
$login = Invoke-RestMethod -Method Post -Uri 'http://localhost:8080/api/auth/login' -ContentType 'application/json' -Body (@{email=$env:E2E_ADMIN_EMAIL;password=$env:E2E_ADMIN_PASSWORD} | ConvertTo-Json)
$headers = @{Authorization = "Bearer $($login.token)"}
Invoke-RestMethod -Method Put -Uri "http://localhost:8080/api/orders/<ORDER_ID>/status" -Headers $headers -ContentType 'application/json' -Body '{"status":"PREPARING"}'
Invoke-RestMethod -Method Put -Uri "http://localhost:8080/api/orders/<ORDER_ID>/status" -Headers $headers -ContentType 'application/json' -Body '{"status":"COMPLETED"}'
```

## Commit trong `develop..HEAD`

```text
330d5e7 fix(client): keep checkout locked during in-flight order (bug-04)
9b29c71 test(client): cover session and duplicate-order flows
79d63ef fix(client): guard duplicate actions and late callbacks (bug-06)
7db5624 fix(client): restore checkout after order failure (bug-04)
526176e fix(client): deduplicate expired-session login (bug-05)
97e95be fix(client): guard order submission across recreation (bug-04)
2c79833 fix(client): hide empty ratings (bug-03)
5b7f02a fix(client): notify stale catalog offline (bug-02)
```

## Day 12 – xác nhận bugfix

- V12-01: **PASS** — đơn #000030 được tạo; số đơn tăng từ 0 lên 1.
- V12-02-ORDERS: **PASS** — chip “Đang xử lý” được giữ sau khi quay lại app.
- V12-02-LOGIN, V12-02-REGISTER, V12-02-CHECKOUT: **PASS** Lượt 1; nhập dữ liệu rồi xoay dọc→ngang→dọc, dữ liệu còn.
- V12-03 (token hết hạn): **PASS** Lượt 2 trên bản debug: 03a Login; 03b về Lịch sử đơn hàng; 03c giỏ còn Nâu đá; 03d Login + toast hết phiên. Script đếm package release nên báo LoginActivity=0; top chỉ một Login, không có bằng chứng mở hai Login.
- Unit test: **46/46 PASS**; `assembleDebug`: **PASS**; API smoke: **18/18 PASS**; Espresso: **8/10** lần chạy gần nhất, test fix cần chạy lại.

Không còn bug Blocker/Critical đã biết. bug-05 đã sửa và token expiry được xác nhận trên emulator ở Lượt 2; stress test nhiều phản hồi 401 đồng thời chưa chạy.
