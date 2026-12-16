# Đóng góp cá nhân — PHẦN D

## D1. Lịch sử Git

```powershell
git log --format="%h %as %an %s" -- Client/src/main/java Client/src/test Client/src/androidTest
git shortlog -sne --all -- Client/src/main/java Client/src/test Client/src/androidTest
```

Kết quả hiện tại trên các đường dẫn Client: một tác giả, **Client**, với 26 commit. PR tham chiếu dưới đây lấy từ merge history; commit hiển thị là bằng chứng cụ thể cho thay đổi Client.

## D2. Việc theo Ngày 5–14

| Ngày | Việc | Màn/file chính | PR # / commit | Khó khăn và cách giải quyết | Kiến thức học được |
|---|---|---|---|---|---|
| 5 | Connect Auth/Menu: nối đăng nhập, đăng ký và thực đơn Client với backend. | Auth Activities, MenuActivity, ApiClient/ApiService, SessionManager. | PR #37/#38 (`client/auth-menu`); `3900e94`, `16720ed` | Đồng bộ request/response và token giữa UI với API; session được lưu ở Client để gắn vào request cần đăng nhập. | Tích hợp Retrofit/Gson, DTO và Bearer token. |
| 6 | Giỏ hàng: lưu món/options, số lượng, giới hạn, gộp dòng và Hoàn tác. | CartRepository, CartActivity, OrderLineMerger. | PR #41 (`client/cart`), #42 (`client/cart-fix`); `61339ea`, `a39889d` | Không gộp cùng món nếu options khác nhau; tạo key dòng theo sản phẩm/options và giữ thứ tự giỏ ổn định. | SharedPreferences, model dòng hàng và cập nhật danh sách. |
| 7 | Checkout: gửi đơn thật, chỉ gửi các dòng được chọn và xử lý xoá dòng. | CheckoutActivity, OrderRepository, CartActivity. | PR #43 (`client/checkout`); `060dc5a` | Chuyển giỏ đã chọn thành payload tạo đơn và xử lý lỗi/điều hướng theo response. | DTO request/response và luồng async của Checkout. |
| 8 | Lịch sử đơn & Profile: tải đơn, timeline trạng thái, đặt lại và sửa hồ sơ. | OrdersActivity, OrderDetailActivity, ProfileActivity, UserRepository. | PR #44 (`client/history-profile`); `4ea695d` | Nối dữ liệu lịch sử/hồ sơ với backend và giữ luồng logout/session nhất quán. | Ánh xạ profile/order và timeline trạng thái. |
| 9 | UX & Validation: tập trung lỗi API, trạng thái mạng và kiểm tra form. | ErrorMessages, network checks, state views, auth forms. | PR #45 (`client/ux-validation`); `a3b4c29` | Phân biệt lỗi kết nối/HTTP và chặn dữ liệu form không hợp lệ trước khi gửi. | Validation, phân loại lỗi và trạng thái loading/error. |
| 10 | Hoàn thiện UI: danh sách món dạng lưới, ảnh Glide/WebP, style và dialog. | Menu adapters/layouts, ImageLoader, shared styles. | PR #46 (`client/ui-polish`); `ff43362` | Hoàn thiện hiển thị danh sách/ảnh và thống nhất thành phần giao diện. | Tái sử dụng view với RecyclerView, tải ảnh bất đồng bộ và Material UI. |
| 11 | E2E: thêm API smoke/Espresso và sửa crash Menu. | MainFlowE2ETest.java, api-smoke.ps1, activity_menu.xml. | PR #47 (`client/e2e-test`); `38ad2a1`, `bc46ef0` | bug-01 do kiểu view XML không khớp cách Java dùng RecyclerView; sửa cấu trúc menu rồi thêm kiểm tra luồng. | Test API/UI và tái hiện lỗi bằng test có thể lặp lại. |
| 12 | Bugfix: xử lý offline, rating rỗng, request trùng, session 401 và callback. | Home/Menu, OrderRepository, AuthExpiredHelper, các Activity. | PR #48 (`client/bugfix`); `5b7f02a`, `2c79833`, `97e95be`, `526176e`, `7db5624`, `79d63ef`, `9b29c71`, `330d5e7` | Sửa bug-02..bug-06: báo offline, ẩn rating 0, giữ cờ request qua recreation và chống mở nhiều Login/hành động ghi lặp. | Lifecycle, request in-flight, error handling và bảo vệ session. |
| 13 | Release: BASE_URL, ký APK, scripts, README, ảnh/release notes và lint. | Client/build.gradle, Client/scripts, Client README, docs/RELEASE.md, screenshots. | PR #49 (`client/release`); `d455554`, `39536c6`, `553410f`, `ecad762`, `d7d3b62`; tag `client-v1.0.0` | Cấu hình BASE_URL theo môi trường, release signing qua biến môi trường; sửa README/path/script và bỏ setHasFixedSize khỏi list wrap_content để qua lint. | Cấu hình build/release, signing an toàn và checklist cài APK. |
| 14 | Final QA & Demo: final-01/final-02, kết quả QA, demo script và tài liệu. | OrderTotals/OrderExtras, Final QA/E2E, DEMO_SCRIPT, QA_PREP, Espresso tests. | PR — (`client/final` chưa có merge tương ứng trong develop); `df89771`, `23d4994`, `54c18e5`, `9cc12e7`, `4a5fcc4` | final-01/02 xử lý tổng tiền phía Client do backend chưa tính phí/options; E06 cần cuộn tới nút Đặt hàng, đã thêm helper dùng chung. Lượt DB/Admin chưa chạy nên ghi riêng phần cần quyền/dữ liệu. | Kiểm tra nhất quán totals, test UI theo viewport và ghi rõ giới hạn tích hợp. |

## D3. Số liệu có thể đối chiếu

- **23 Activity** trong Client/src/main/AndroidManifest.xml.
- **9 endpoint** trong ApiService: login, register, categories, products, create order, my orders, order history, get profile, update profile.
- **46/46 unit tests PASS**.
- **Espresso: 10/10 PASS** trên Pixel_6a API 37 với `:client:connectedDebugAndroidTest`, sau final-01/02 và commit `54c18e5`. Lần 8/10 trước đó do backend/emulator mất kết nối tới `10.0.2.2:8080`, khiến E06 không tạo đơn và E07 thất bại dây chuyền; chạy lại cả hai đều PASS.
- **API smoke: 18/18 PASS**.
- **8 lỗi đã xử lý:** bug-01..bug-06, final-01, final-02. Hai final bug đã kiểm lại trên emulator.

## D4. Trình bày cá nhân khoảng một phút

“Em phụ trách phần Android Client từ đăng nhập, thực đơn và giỏ hàng đến Checkout, lịch sử đơn và hồ sơ. Em kết nối API bằng Retrofit/Gson, lưu giỏ cùng options ở thiết bị, rồi bổ sung unit test và Espresso cho luồng chính. Khó khăn đáng kể là request đặt hàng có thể bị gửi lặp khi Activity tạo lại, và tổng đơn bị mất phụ thu vì backend mới tính giá gốc. Em đưa trạng thái gửi về OrderRepository, gom xử lý phiên hết hạn để không mở nhiều Login, và thêm itemsSubtotal phía Client để Checkout, màn thành công, danh sách và chi tiết đơn khớp nhau. Em cũng ghi rõ giới hạn cần Backend cập nhật và phần DB/Admin còn chờ buổi tập với Thành viên 2.”

### Ba điểm kỹ thuật

1. **JWT/401:** SessionManager.java, AuthInterceptor.java, ui/common/AuthExpiredHelper.java.
2. **Giỏ và tổng tiền:** CartRepository.java, OrderExtras.java, OrderTotals.java, OrderMapper.java.
3. **Danh sách và kiểm thử:** MenuProductAdapter.java, OrdersActivity.java, MainFlowE2ETest.java, api-smoke.ps1.
