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
| 5 | Khởi tạo ứng dụng Android Client. | Manifest, Splash, module và resources. | 248a268 | Tạo khung ứng dụng trước khi nối dữ liệu. | Activity, resource và Gradle module. |
| 6 | Hoàn thiện auth UI, validation, catalog và hồ sơ. | Auth Activities, catalog, Profile. | PR #18; b35bd24, 24ed5a3 | Đồng bộ hành vi form và thông báo lỗi. | Form validation và lifecycle cơ bản. |
| 7 | Nối auth/menu với backend và session. | ApiClient, ApiService, SessionManager. | PR #25 (tích hợp ban đầu), PR #38; 16720ed | Khớp payload/DTO và khôi phục phần Client sau khi nhánh tích hợp đầu tiên bị revert. | Retrofit, Gson, HTTP status, Bearer token. |
| 8 | Làm giỏ local, giới hạn số lượng, gộp dòng và Hoàn tác. | CartRepository, CartActivity, OrderLineMerger. | PR #41/#42; 61339ea, a39889d | Không gộp sản phẩm có options khác nhau; key dòng dựa vào sản phẩm và lựa chọn. | SharedPreferences, model dòng hàng và cập nhật RecyclerView. |
| 9 | Nối Checkout tạo đơn thật; lịch sử, timeline và hồ sơ API. | CheckoutActivity, OrderRepository, OrdersActivity, OrderDetailActivity. | PR #43/#44; 060dc5a, 4ea695d | Gửi đúng dòng được chọn và xử lý request/response bất đồng bộ. | DTO mapping, callback và điều hướng theo kết quả API. |
| 10 | Chuẩn hoá lỗi/mạng, validation và UI danh sách. | ErrorMessages, adapters, Glide, layout. | PR #45/#46; a3b4c29, ff43362 | bug-01 do XML khai báo LinearLayout nhưng Java dùng RecyclerView; đồng bộ kiểu view và adapter. | RecyclerView, Glide, loading/error states và kiểm tra layout. |
| 11 | Thêm API smoke/Espresso; sửa bug-01..03. | MainFlowE2ETest.java, api-smoke.ps1, Home/Menu. | PR #47; 38ad2a1, 5b7f02a, 2c79833 | bug-02 thiếu trạng thái offline khi có cache; bug-03 hiện rating 0.0. Thêm báo offline và ẩn rating rỗng. | Kiểm thử API/UI, fixtures và tái hiện lỗi. |
| 12 | Chống đặt trùng, nhiều Login do 401 và callback trễ; sửa bug-04..06. | OrderRepository, AuthExpiredHelper, các Activity thao tác ghi. | PR #48; 97e95be, 526176e, 7db5624, 79d63ef, 9b29c71, 330d5e7 | Cờ chỉ ở Activity không bảo vệ request khi recreation; chuyển in-flight về repository và tập trung xử lý session hết hạn. | Lifecycle, chống gửi trùng, callback guard và luồng 401. |
| 13 | Chuẩn bị release 1.0.1 và sửa final-01. | OrderTotals, màn Checkout/OrderSuccess/Orders/Detail, release docs. | PR #49; df89771, f63f0e0, d7d3b62 | Backend chưa cộng phí/giảm; lấy điều chỉnh từ extras local và xác nhận bốn màn cùng số. | Đối chiếu nguồn tổng và dữ liệu đơn cũ. |
| 14 | Sửa final-02, hoàn thiện QA/demo/tài liệu bảo vệ và test đặt hàng. | OrderExtras.itemsSubtotal, OrderTotals, MainFlowE2ETest, Final QA. | 23d4994, 54c18e5, 9cc12e7, 17e6900 | Backend chưa tính size/topping; lưu subtotal món đã gồm options phía Client. Espresso E06 chờ nút đặt hàng ngoài màn; thêm helper cuộn dùng chung cho E06/E10. Lượt DB/Admin chưa chạy nên tách API PASS và phần chờ quyền/dữ liệu. | Ranh giới Client/backend, lifecycle khi test UI, quản lý giới hạn và demo lặp lại được. |

## D3. Số liệu có thể đối chiếu

- **23 Activity** trong Client/src/main/AndroidManifest.xml.
- **9 endpoint** trong ApiService: login, register, categories, products, create order, my orders, order history, get profile, update profile.
- **46/46 unit tests PASS**.
- **Espresso: lần chạy gần nhất 8/10**. E06 timeout vì nút Đặt hàng nằm ngoài viewport; E07 thất bại dây chuyền vì E06 không tạo đơn. Đã sửa test dùng helper cuộn chung; cần xác nhận bằng lần chạy connectedDebugAndroidTest tiếp theo.
- **API smoke: 18/18 PASS**.
- **8 lỗi đã xử lý:** bug-01..bug-06, final-01, final-02. Hai final bug đã kiểm lại trên emulator.

## D4. Trình bày cá nhân khoảng một phút

“Em phụ trách phần Android Client từ đăng nhập, thực đơn và giỏ hàng đến Checkout, lịch sử đơn và hồ sơ. Em kết nối API bằng Retrofit/Gson, lưu giỏ cùng options ở thiết bị, rồi bổ sung unit test và Espresso cho luồng chính. Khó khăn đáng kể là request đặt hàng có thể bị gửi lặp khi Activity tạo lại, và tổng đơn bị mất phụ thu vì backend mới tính giá gốc. Em đưa trạng thái gửi về OrderRepository, gom xử lý phiên hết hạn để không mở nhiều Login, và thêm itemsSubtotal phía Client để Checkout, màn thành công, danh sách và chi tiết đơn khớp nhau. Em cũng ghi rõ giới hạn cần Backend cập nhật và phần DB/Admin còn chờ buổi tập với Thành viên 2.”

### Ba điểm kỹ thuật

1. **JWT/401:** SessionManager.java, AuthInterceptor.java, ui/common/AuthExpiredHelper.java.
2. **Giỏ và tổng tiền:** CartRepository.java, OrderExtras.java, OrderTotals.java, OrderMapper.java.
3. **Danh sách và kiểm thử:** MenuProductAdapter.java, OrdersActivity.java, MainFlowE2ETest.java, api-smoke.ps1.
