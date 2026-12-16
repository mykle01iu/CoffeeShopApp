# Ngày 12 – Kết quả kiểm thử E2E Client

## Chạy lại Espresso sau final-01/final-02

Lượt 1 trên release 1.0.1/emulator ngày 16/12: tất cả case đã thực hiện PASS, gồm smoke xoay Giỏ/Checkout và kéo làm mới lịch sử. Riêng CART-08 UI không chạy vì thao tác 100 lần/50 biến thể quá dài; backend chặn 101 PASS (API-10).

Trên Pixel_6a API 37, `:client:connectedDebugAndroidTest` hoàn tất với **10/10 PASS**, 0 FAIL. E06 tạo đơn thành công và E07 xác nhận đơn mới nhất ở trạng thái chờ; helper cuộn tới nút Đặt hàng trước khi chờ/bấm được thêm ở commit `54c18e5`.

Lần chạy 8/10 trước đó E06 không thấy `btnPlaceOrder` vì nút nằm ngoài màn hình; helper cuộn được thêm ở `54c18e5`. Một lượt chạy sau đó đạt 0/10 do backend/emulator mất kết nối (`Failed to connect to 10.0.2.2:8080`), làm E06 không tạo đơn và E07 lỗi dây chuyền. Chạy lại đạt 10/10 PASS.

Nhánh `client/bugfix`. Test API dùng backend đang chạy tại `localhost:8080`; Espresso chạy trên emulator Pixel 6a API 37. Không khởi động hay dừng backend.

## Kết quả theo nhóm

| Nhóm | Tổng | Pass | Fail | Chưa chạy |
|---|---:|---:|---:|---:|
| AUTH | 8 | 7 | 0 | 1 |
| MENU | 7 | 4 | 0 | 3 |
| CART | 8 | 7 | 0 | 1 |
| CHECKOUT | 8 | 6 | 0 | 2 |
| ORDERS | 7 | 3 | 0 | 4 |
| PROFILE | 4 | 4 | 0 | 0 |
| SESSION | 2 | 2 | 0 | 0 |
| CHUNG | 6 | 6 | 0 | 0 |
| **Tổng** | **50** | **39** | **0** | **11** |

Kết quả kế hoạch được cập nhật trong [E2E_TEST_PLAN.md](E2E_TEST_PLAN.md). Coverage hiện tại gồm các case Lượt 1 đã xác nhận, Lượt 2 PASS và 11 mục còn CHƯA CHẠY (10 DB/Admin và CART-08 UI; API-10 PASS).

Snapshot sau Ngày 12 là **50 case (19 pass, 0 fail, 31 chưa chạy)**. Sau đồng bộ kết quả Lượt 1 và Lượt 2: **50 case (39 pass, 0 fail, 11 chưa chạy)**.

## Kết quả tự động

- API smoke: **18 PASS, 0 FAIL**; kiểm thử Admin được bỏ qua vì không có credential được cấu hình.
- Espresso đầy đủ: **10 PASS, 0 FAIL, 0 Ignore** (`E2E-01..03`, `E2E-04..10`) trên Pixel_6a API 37. Lần chạy 8/10 do `btnPlaceOrder` ngoài màn hình, đã sửa bằng helper cuộn ở `54c18e5`; lần 0/10 sau đó do backend/emulator mất kết nối `10.0.2.2:8080`; chạy lại đạt 10/10 PASS.
- `E2E-01` từng được đánh dấu `@Ignore`; đã bỏ Ignore, thêm wake/keyguard trong `@Before` và test đăng ký chạy PASS.
- `E2E-09` xác nhận view rating của món không đánh giá trên Home có `GONE`.
- `E2E-10` bấm nút đặt hàng hai lần đồng bộ; `GET /orders/my` xác nhận chỉ tăng một đơn.
- Ảnh hai test mới được lưu tại `Client/docs/e2e/screens/E2E-09.png` và `E2E-10.png`.
- Unit test JVM và `assembleDebug`: PASS; số lượng test giữ nguyên 38.

## Bug và thứ tự ưu tiên

| Ưu tiên | Bug | Nguyên nhân gốc | Trạng thái / commit |
|---|---|---|---|
| Blocker | bug-01 — Menu crash do XML dùng LinearLayout trong khi Java ép RecyclerView | Kiểu view trong layout không khớp Java | Đã sửa Ngày 11; không sửa lại Ngày 12. |
| Critical | bug-04 — Có thể đặt trùng khi Checkout Activity bị tạo lại | Cờ chỉ nằm trong Activity; callback cũ không phục hồi màn mới | Đã sửa `97e95be`, `7db5624`, `330d5e7`; E2E-10 PASS. Xoay khi request chạy/Don't keep activities chưa kiểm trực tiếp. |
| Major | bug-05 — Nhiều 401 có thể mở chồng Login | `AuthExpiredHelper` không có khóa launch toàn cục | Đã sửa `526176e`; V12-03 xác nhận luồng hết hạn trên bản debug qua ảnh. Bộ đếm script dùng nhầm package release nên không đếm LoginActivity; không có bằng chứng mở chồng hai Login. Stress test nhiều 401 đồng thời chưa chạy. |
| Major | bug-06 — Thiếu cờ chống thao tác ghi lặp và một số callback dùng guard vòng đời thủ công | Handler phụ thuộc mỗi `setEnabled` hoặc kiểm tra Activity rải rác | Đã sửa `79d63ef`; rà soát code/build pass, thao tác tay lặp chưa kiểm trên mọi màn. |
| Minor | bug-02 — Menu không báo offline khi đang có cache | `onResume` chỉ hiển thị cache, không thông báo trạng thái mạng | Đã sửa `5b7f02a`; giữ nguyên danh sách cache, thông báo một lần mỗi lượt vào màn. Kiểm airplane-mode sau sửa còn hẹn Final QA. |
| Minor | bug-03 — Home hiện sao 0.0 cho món chưa có đánh giá | Adapter luôn gán chuỗi rating | Đã sửa `2c79833`; adapter Home/catalog/detail/Favorites ẩn rating khi <= 0; E2E-09 PASS. |

Không phát hiện bug Backend/Admin. Theo code đã sửa và Espresso hiện có, **không còn bug Blocker/Critical đã biết**; bug-04 chưa được thử trực tiếp trong lúc xoay/Activity recreation.

## Kiểm xoay màn, Back, request trùng và token

| Hạng mục | Kết quả |
|---|---|
| Xoay màn cơ bản Home/Menu/Giỏ | TC-CHUNG-01 của Ngày 11 PASS, không crash. Chế độ `always_finish_activities=1` và các màn Login/Register/Checkout/Orders/OrderDetail/Profile/EditProfile chưa được kiểm Ngày 12. |
| Back tuần tự từ Giỏ | TC-CHUNG-02 của Ngày 11 PASS; Back sau logout và Back từ từng màn con chưa kiểm Ngày 12. |
| Đăng nhập/đăng ký/lưu hồ sơ/đặt lại đơn gửi lặp | Có guard boolean và disable button; chưa thao tác 5 lần trên từng màn. |
| Tạo đơn gửi lặp | E2E-10 PASS, hai click đồng bộ tạo một đơn. Chưa dùng ADB bấm 5 lần và đối chiếu riêng số đơn trước/sau. |
| Token sai/hết hạn, mở Login một lần, đăng nhập quay lại màn trước | API-16 xác nhận token sai nhận HTTP 401; UI flow không chạy lại. Chưa kiểm JWT expiration và hủy Login. |

## Lệnh cần tự chạy cho các kiểm tra phụ thuộc DB/Admin/backend

Ẩn rồi khôi phục một sản phẩm trong MySQL Workbench, thay ID bằng sản phẩm test và ghi giá trị ban đầu:

```sql
UPDATE products SET available = 0 WHERE id = <PRODUCT_ID>;
UPDATE products SET available = 1 WHERE id = <PRODUCT_ID>;
```

Chạy backend với JWT hết hạn nhanh trong PowerShell (tự mở terminal backend; không ghi secret vào file):

```powershell
$env:JWT_EXPIRATION = '60000'
.\mvnw.cmd spring-boot:run
```

Đổi trạng thái đơn bằng tài khoản Admin, sau khi đặt các biến credential trong phiên PowerShell. Token chỉ nằm trong biến phiên:

```powershell
$login = Invoke-RestMethod -Method Post -Uri 'http://localhost:8080/api/auth/login' -ContentType 'application/json' -Body (@{email=$env:E2E_ADMIN_EMAIL;password=$env:E2E_ADMIN_PASSWORD} | ConvertTo-Json)
$headers = @{Authorization = "Bearer $($login.token)"}
Invoke-RestMethod -Method Put -Uri "http://localhost:8080/api/orders/<ORDER_ID>/status" -Headers $headers -ContentType 'application/json' -Body '{"status":"PREPARING"}'
Invoke-RestMethod -Method Put -Uri "http://localhost:8080/api/orders/<ORDER_ID>/status" -Headers $headers -ContentType 'application/json' -Body '{"status":"COMPLETED"}'
```

Tài khoản và token thử nghiệm không được ghi vào tài liệu hoặc output lưu trữ.

Đề xuất README nhóm thêm liên kết: `Chi tiết Client: Client/README.md`.
