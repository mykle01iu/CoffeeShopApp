# Chuẩn bị hỏi đáp Final QA — PHẦN E

Các câu trả lời dựa trên code hiện có và nêu rõ phần lưu local/giới hạn backend.

## Hỏi — đáp

### 1. JWT được lưu ở đâu?

SessionManager ghi token trong private SharedPreferences tên moc_mien_api_session, cùng tên/email/role. Đây không phải EncryptedSharedPreferences; token không được ghi vào log và không nên chia sẻ file dữ liệu app.

Dẫn chứng: data/session/SessionManager.java.

### 2. Client gắn JWT vào request thế nào?

ApiClient cấu hình OkHttp với AuthInterceptor. Interceptor đọc token rồi thêm header Authorization: Bearer <token> nếu request chưa có header Authorization; request auth không bị xử lý như phiên đã đăng nhập.

Dẫn chứng: data/remote/ApiClient.java, AuthInterceptor.java.

### 3. Khi token hết hạn, app làm gì và tránh mở hai Login ra sao?

Response 401 được bảo vệ làm sạch session, đánh dấu phiên hết hạn và chuyển sự kiện cho UI. AuthExpiredHelper tập trung việc mở Login để nhiều phản hồi 401 đồng thời không xếp chồng nhiều Login; đăng nhập lại có thể quay về màn đích.

Dẫn chứng: ui/common/AuthExpiredHelper.java, AuthInterceptor.java, LoginActivity.java; SESSION-01/V12-03.

### 4. Vì sao emulator dùng 10.0.2.2? Máy thật cấu hình thế nào?

Android Emulator dùng 10.0.2.2 để truy cập host máy tính; mặc định backend local là http://10.0.2.2:8080/api/. Máy thật dùng IP LAN của máy backend, cùng Wi‑Fi/VLAN, mở firewall và build với -PclientBaseUrl=http://<IP>:8080/api/.

Dẫn chứng: Client/build.gradle, data/remote/ApiClient.java.

### 5. Retrofit và Gson tham gia ở đâu?

ApiService khai báo đường dẫn HTTP và DTO đầu vào/đầu ra. ApiClient tạo Retrofit với GsonConverterFactory để chuyển JSON sang DTO; repository đưa dữ liệu về model UI.

Dẫn chứng: data/remote/ApiService.java, ApiClient.java, data/remote/dto/.

### 6. Vì sao Tiền món/phí giao tính phía Client, và rủi ro gì?

Backend hiện chỉ tính giá gốc sản phẩm trong orders.total_amount; chưa gồm size/topping, phí giao hoặc voucher. Client lưu OrderExtras.itemsSubtotal đã gồm phụ thu cùng shippingFee và discount, rồi OrderTotals dùng chúng để các màn hiển thị nhất quán. Rủi ro là extras chỉ local, có thể mất khi đổi máy/gỡ app và chưa phải tổng chuẩn phía server.

Dẫn chứng: bugs/final-01.md, bugs/final-02.md, model/OrderExtras.java, model/OrderTotals.java.

### 7. Client chặn đặt hàng trùng thế nào?

Checkout khoá nút trong khi gửi; OrderRepository giữ cờ in-flight dùng chung qua recreation để Activity mới không gửi request thứ hai. E2E10 kiểm hai lần chạm nhanh chỉ tạo một đơn; E06/E07 được sửa để cuộn đến nút trước khi kiểm/nhấn và cần chạy lại Espresso.

Dẫn chứng: data/OrderRepository.java, ui/home/CheckoutActivity.java, MainFlowE2ETest.java, bugs/bug-04.md.

### 8. Xoay màn hình ảnh hưởng form/request thế nào?

Android tạo lại Activity khi xoay; trạng thái form do view/framework khôi phục theo id, còn request đặt hàng được giữ ở repository thay vì chỉ trong Activity. V12-02 Login/Register/Checkout kiểm theo cách nhập dữ liệu rồi xoay dọc→ngang→dọc; dữ liệu còn.

Dẫn chứng: FINAL_QA.md mục V12-02, OrderRepository.java, các layout login/register/checkout.

### 9. RecyclerView và DiffUtil giải quyết việc gì?

RecyclerView tái sử dụng view danh sách khi cuộn. Menu dùng ListAdapter và DiffUtil.ItemCallback; Cart và Orders dùng DiffUtil.calculateDiff để cập nhật các dòng đổi.

Dẫn chứng: ui/home/adapter/MenuProductAdapter.java, ui/home/CartActivity.java, ui/home/OrdersActivity.java.

### 10. Glide được dùng ở đâu?

ImageLoader gọi Glide tải ảnh món bất đồng bộ, đặt placeholder và ảnh fallback. Adapter không phải tự quản lý bitmap hoặc tải mạng khi cuộn.

Dẫn chứng: ui/common/ImageLoader.java, dependency Glide trong Client/build.gradle.

### 11. Giỏ lưu ở đâu và có đồng bộ qua máy khác không?

CartRepository lưu dòng hàng, quantity, options và trạng thái chọn trong private SharedPreferences tên moc_mien_cart. Giỏ còn trên cùng cài đặt app nhưng hiện không đồng bộ lên backend hay thiết bị khác.

Dẫn chứng: data/CartRepository.java, KNOWN_LIMITATIONS.md.

### 12. APK ký ra sao, vì sao không commit keystore?

Release signing chỉ bật khi có đủ MOCMIEN_KEYSTORE, MOCMIEN_KEYSTORE_PASSWORD, MOCMIEN_KEY_ALIAS, MOCMIEN_KEY_PASSWORD. Keystore là quyền ký bản cập nhật; lộ keystore/password cho phép người khác ký APK dưới danh nghĩa nhóm. Không commit keystore hoặc bí mật ký vào Git.

Dẫn chứng: Client/build.gradle, Client/docs/RELEASE.md, Client/.gitignore.

### 13. Đã kiểm gì và con số hiện tại?

Unit test 46/46 PASS; API smoke 18/18 PASS; `:client:connectedDebugAndroidTest` 10/10 PASS trên Pixel_6a API 37 sau final-01/02. Lần 8/10 trước đó do backend/emulator mất kết nối tới `10.0.2.2:8080`, khiến E06 không tạo đơn và E07 thất bại dây chuyền; lần chạy lại cả hai PASS. Lệnh `:client:assembleDebugAndroidTest` trong môi trường phát triển không tải được AndroidX Test/Android Gradle Plugin từ Google Maven, nhưng connected test đã được chạy thành công.

Dẫn chứng: BUGFIX_REPORT.md, E2E_TEST_PLAN.md, MainFlowE2ETest.java.

### 14. Các lỗi lớn đã xử lý là gì?

Đã xử lý bug-01..bug-06 cùng final-01/final-02. Lỗi gồm mismatch view/adapter, thiếu trạng thái offline, rating rỗng, gửi trùng khi recreation, nhiều Login do 401, callback/hành động lặp và tổng đơn thiếu phí/options.

Dẫn chứng: Client/docs/bugs/bug-01.md đến bug-06.md, final-01.md, final-02.md, BUGFIX_REPORT.md.

### 15. Hạn chế và hướng phát triển?

Backend cần trả tổng có options/phí/voucher; Client hiện lưu extras cục bộ. Lượt 3 SQL/Admin chưa chạy, ORDERS-03 cần tập với Thành viên 2; Espresso cần chạy lại sau fix cuộn. Tiếp theo là bổ sung totals vào API và xác nhận end-to-end.

Dẫn chứng: KNOWN_LIMITATIONS.md, FINAL_QA.md, E2E_TEST_PLAN.md.

## Câu hỏi cho Thành viên 3 (Backend)

Backend orders.total_amount hiện chỉ tính giá gốc; phụ thu size/topping, phí giao và voucher chưa được lưu/trả. Thành viên 3 có thể bổ sung các trường/logic và thống nhất nguồn totals chuẩn, gồm cách đọc đơn cũ? Client hiện dùng OrderExtras.itemsSubtotal, shippingFee, discount local; khi nào có thể tích hợp và kiểm tra tương thích?
