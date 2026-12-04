# Kế hoạch kiểm thử E2E Client

Chạy trên backend local/staging với dữ liệu test. Điền ba cột cuối sau mỗi case. Nếu Fail, ghi mã bug tại cột Bug và tạo một file theo `BUG_TEMPLATE.md`. Không ghi mật khẩu hoặc token vào kết quả.

| Mã | Nhóm | Tiền điều kiện | Bước thực hiện | Dữ liệu | Kết quả mong đợi | Kết quả thực tế | Pass/Fail | Bug |
|---|---|---|---|---|---|---|---|---|
| TC-AUTH-01 | AUTH | App mở, email chưa tồn tại | Đăng ký, tick điều khoản, gửi form | `test1@moc.vn`, mật khẩu hợp lệ ≥8 ký tự có chữ và số | Tạo tài khoản USER, đăng nhập thành công và vào app | CẦN KIỂM TAY — E2E-01 `@Ignore`: Espresso không đọc được Home sau đăng ký; cần xác nhận trên emulator. |  |  |
| TC-AUTH-02 | AUTH | Đã có tài khoản test1 | Thử đăng ký lại email đó; sau đó thử email sai định dạng | `test1@moc.vn`; `not-an-email` | Email trùng báo lỗi phù hợp; email sai định dạng bị chặn; không tạo tài khoản sai | (auto) API đăng ký trùng email trả `Email đã tồn tại`; email sai định dạng chưa kiểm. |  |  |
| TC-AUTH-03 | AUTH | Form đăng ký đang mở | Thử lần lượt hai mật khẩu yếu | `12345678`; `abcdefgh` | Cả hai đều bị từ chối vì thiếu điều kiện mật khẩu; không gửi đăng ký thành công |  |  |  |
| TC-AUTH-04 | AUTH | Email/mật khẩu đăng ký hợp lệ | Bỏ tick điều khoản rồi gửi form | `test1@moc.vn` | Không cho đăng ký và chỉ rõ cần đồng ý điều khoản |  |  |  |
| TC-AUTH-05 | AUTH | Tài khoản USER đã tạo | Đăng nhập đúng, đóng/mở lại app | `test1@moc.vn`, mật khẩu test | Đăng nhập được; session vẫn còn sau khi mở lại app |  |  |  |
| TC-AUTH-06 | AUTH | Có tài khoản test1 | Thử đăng nhập sai mật khẩu và email chưa đăng ký | Email đúng + mật khẩu sai; `absent@moc.vn` | Báo sai thông tin đăng nhập; không hiện thông báo hết phiên; không vào app | (auto) E2E-03 sai mật khẩu hiện lỗi xác thực, vẫn ở Login. | Pass |  |
| TC-AUTH-07 | AUTH | Đang đăng nhập USER | Đăng xuất ở Profile rồi bấm Back | `test1@moc.vn` | Trở về màn đăng nhập/khách; Back không đưa lại màn đã đăng nhập | (auto) E2E-02 đăng xuất rồi đăng nhập lại thành công; hành vi Back sau logout chưa kiểm. |  |  |
| TC-AUTH-08 | AUTH | Tạo user qua API với mật khẩu 6 ký tự | Đăng nhập tài khoản đó trên app | Tài khoản riêng chỉ dùng test API | Client đăng nhập được vì login chỉ yêu cầu trường không rỗng |  |  |  |
| TC-MENU-01 | MENU | Backend/seed chạy; ghi nhận DB trước test | Mở menu và đối chiếu danh sách với SQL | `SELECT id,name,price,category,available FROM products WHERE available=1 ORDER BY id;` | Tên, giá, danh mục và số món khớp sản phẩm available từ DB | (auto) E2E-04 Menu tải và hiện ít nhất một món sau khi đổi view thành RecyclerView. | Pass |  |
| TC-MENU-02 | MENU | Có ≥2 danh mục available | Chọn lần lượt danh mục khác nhau | COFFEE, TEA, JUICE | Danh sách chỉ còn món thuộc danh mục đã chọn; chọn tất cả khôi phục danh sách |  |  |  |
| TC-MENU-03 | MENU | Có sản phẩm `Trà đào cam sả` | Tìm không dấu, có dấu và đổi hoa/thường | `tra dao`; `Trà đào`; `TRÀ ĐÀO` | Các biến thể tìm được đúng món, không phân biệt dấu/hoa thường |  |  |  |
| TC-MENU-04 | MENU | Ghi lại `available` gốc của một món | Đặt món thành `available=0`; kéo làm mới hoặc đóng/mở menu | SQL mục 6 trong setup | Món ngừng bán không hiện; sau đó khôi phục `available=1` |  |  |  |
| TC-MENU-05 | MENU | Ghi lại `available` gốc của danh mục TEA | Đặt danh mục thành `available=0`; tải lại menu | `UPDATE categories SET available=0 WHERE code='TEA'` | Danh mục không còn để lọc và món thuộc danh mục đó không hiện; khôi phục sau test |  |  |  |
| TC-MENU-06 | MENU | Menu đã tải xong | Tắt backend rồi mở/tải lại menu, bấm Thử lại; bật backend lại | Backend cổng 8080 | Hiện khối lỗi và nút Thử lại; không âm thầm hiển thị menu mẫu như dữ liệu thật |  |  |  |
| TC-MENU-07 | MENU | Có mạng và sản phẩm có ảnh URL/WebP | Mở danh sách và chi tiết; tải ảnh xong rồi tắt mạng, mở lại | Ảnh các món seed và ảnh WebP có sẵn | Ảnh tải đúng, không sai món; ảnh đã cache còn hiển thị khi mất mạng | CẦN KIỂM TAY |  |  |
| TC-CART-01 | CART | Đang đăng nhập; có món hỗ trợ tuỳ chọn | Thêm món, chọn size, đường, đá và topping rồi xác nhận | Một món cà phê/trà, size M, 50% đường, ít đá, 1 topping | Dòng mới được tích sẵn; giỏ có đúng món, tuỳ chọn và phụ thu tương ứng | (auto) E2E-05 mở sheet tuỳ chọn, thêm món; giỏ có một dòng và tổng tiền > 0. | Pass |  |
| TC-CART-02 | CART | Giỏ có thể thêm món | Thêm cùng món/cùng tuỳ chọn hai lần, rồi thêm lại cùng món với size khác | Cùng productId, cùng options rồi đổi size | Cùng tuỳ chọn gộp thành 1 dòng; khác tuỳ chọn thành dòng riêng |  |  |  |
| TC-CART-03 | CART | Giỏ có một dòng số lượng ≥2 | Bấm +, bấm −; đưa số lượng về 1 rồi bấm − và thử Không/Có | Món có số lượng 2 | +/− cập nhật số lượng; Không giữ dòng; Có xoá dòng và có thể Hoàn tác | (auto) E2E-08 chọn Không tại xác nhận xoá; món vẫn còn. | Pass |  |
| TC-CART-04 | CART | Giỏ có ít nhất một dòng | Bấm nút × của một dòng | Dòng test | Dòng bị xoá; nếu có Hoàn tác thì thao tác đó khôi phục đúng dòng |  |  |  |
| TC-CART-05 | CART | Giỏ có ≥2 dòng | Bỏ tích một dòng, xem tiền; bấm “Tất cả” | Hai món khác nhau | Dòng bỏ tích vẫn hiện rõ nhưng không được đặt/tính vào tổng; “Tất cả” chọn lại toàn bộ |  |  |  |
| TC-CART-06 | CART | Ghi giá món và tuỳ chọn từ app | Thêm 2 ly, tự tính giá rồi so tổng giỏ | Ví dụ món 35.000, size M +6.000, topping trân châu +7.000, số lượng 2 | Tổng ví dụ là 96.000 VND, khớp chi tiết và tổng giỏ |  |  |  |
| TC-CART-07 | CART | Giỏ có sản phẩm đã chọn | Đóng app hoàn toàn, mở lại và vào giỏ | Một dòng có options | Giỏ, số lượng, options và trạng thái tích được lưu đúng |  |  |  |
| TC-CART-08 | CART | Có thể thêm nhiều dòng và tăng số lượng | Tăng cùng món đến 100 ly rồi thử ly thứ 101; tạo 50 dòng rồi thử dòng thứ 51 nếu có đủ biến thể | Giới hạn 100 ly/món, 50 dòng | Chặn vượt từng giới hạn, thông báo phù hợp; không làm sai tổng hoặc dữ liệu giỏ |  |  |  |
| TC-CHECKOUT-01 | CHECKOUT | Có món đã tích trong giỏ, chưa đăng nhập | Vào Checkout; đăng nhập khi được yêu cầu | Tài khoản test1 | Mở Login rồi quay lại đúng Checkout, giữ giỏ/đơn dự kiến |  |  |  |
| TC-CHECKOUT-02 | CHECKOUT | Đăng nhập; giỏ có món tích và món bỏ tích | Đặt hàng; đối chiếu `orders` và `order_details` bằng SQL | `SELECT o.id,u.email,o.total_amount,o.status FROM orders o JOIN users u ON u.id=o.user_id WHERE u.email='test1@moc.vn' ORDER BY o.id DESC;` và SELECT details theo order_id | Tạo đúng một đơn PENDING; DB chỉ có món đã tích; tổng backend theo giá gốc món như ghi chú Client | (auto) E2E-06 đặt đơn thành công và hiện màn xác nhận. | Pass |  |
| TC-CHECKOUT-03 | CHECKOUT | Checkout đang mở | Nhập ghi chú đủ 200 ký tự và gửi | Ghi chú 200 ký tự | Nhận đủ nội dung hợp lệ hoặc chặn đúng giới hạn đã thiết kế; không crash/mất dữ liệu im lặng |  |  |  |
| TC-CHECKOUT-04 | CHECKOUT | Có đơn sẵn sàng gửi | Bấm Đặt hàng liên tục/nhanh nhiều lần | Một payload đơn | Chỉ tạo một đơn; nút/tiến trình chặn gửi lặp |  |  |  |
| TC-CHECKOUT-05 | CHECKOUT | Checkout có món đã tích | Bật chế độ máy bay đúng lúc gửi đơn, sau đó bật lại | Một payload đơn | Báo lỗi mạng rõ ràng, không báo thành công giả; có thể thử lại an toàn |  |  |  |
| TC-CHECKOUT-06 | CHECKOUT | Checkout có món đã tích | Dừng backend rồi bấm Đặt hàng | Backend tắt | Báo lỗi kết nối, không crash và không tạo đơn giả |  |  |  |
| TC-CHECKOUT-07 | CHECKOUT | Checkout có món; biết productId | Đặt `available=0` trong DB ngay trước khi gửi | Product đang có trong giỏ | Backend từ chối; Client báo “Sản phẩm đang ngừng bán”; không tạo đơn |  |  |  |
| TC-CHECKOUT-08 | CHECKOUT | Checkout đang gửi đơn | Xoay màn hình trong lúc tiến trình đang chạy | Một payload đơn | Không tạo hai đơn, không mất trạng thái hoặc crash; kết quả cuối cùng hiển thị đúng |  |  |  |
| TC-ORDERS-01 | ORDERS | USER 1 có ít nhất hai đơn | Mở lịch sử đơn | Các đơn test1 | Đơn mới nhất nằm trên cùng; đơn mới có nhãn “CHỜ XÁC NHẬN” | (auto) E2E-07 đơn mới nhất có nhãn `CHỜ XÁC NHẬN`. | Pass |  |
| TC-ORDERS-02 | ORDERS | Có đơn mới | So tổng hiển thị Client với DB | `orders.total_amount` theo order ID tương ứng | Tổng hiển thị khớp tổng backend; hiểu rõ backend tính giá gốc món |  |  |  |
| TC-ORDERS-03 | ORDERS | Có đơn PENDING và tài khoản Admin đã tạo | Admin đổi PREPARING rồi COMPLETED; kéo làm mới Client và mở lịch sử trạng thái | ID đơn test; API admin trong setup | Client cập nhật trạng thái; lịch sử hiện đúng thứ tự PENDING → PREPARING → COMPLETED |  |  |  |
| TC-ORDERS-04 | ORDERS | Có nhiều đơn ở các trạng thái | Dùng chip lọc từng trạng thái | PENDING, PREPARING, COMPLETED/CANCELLED | Mỗi chip chỉ hiển thị đơn phù hợp; bỏ lọc hiển thị lại tất cả |  |  |  |
| TC-ORDERS-05 | ORDERS | USER 1 có đơn; USER 2 đã đăng ký | Đăng nhập test2, mở lịch sử đơn | Hai tài khoản test | USER 2 không thấy đơn của USER 1 |  |  |  |
| TC-ORDERS-06 | ORDERS | USER 1 đã có đơn | Đóng app, mở lại, xem lịch sử | test1 | Đơn vẫn tải từ backend và nội dung chính còn đúng |  |  |  |
| TC-ORDERS-07 | ORDERS | Có đơn đã hoàn thành hoặc đơn phù hợp để đặt lại | Chọn “Đặt lại đơn này” | Một đơn có sản phẩm còn available | Món được đưa lại vào giỏ với dữ liệu hợp lệ; sản phẩm ngừng bán được xử lý rõ ràng |  |  |  |
| TC-PROFILE-01 | PROFILE | Đăng nhập test1 | Mở Profile | test1 | Hiện tên và email thật từ backend, đúng tài khoản |  |  |  |
| TC-PROFILE-02 | PROFILE | Đăng nhập; tên hiện tại đã ghi lại | Sửa tên, lưu rồi kiểm tra `GET /api/users/me` hoặc DB | Tên mới hợp lệ | Tên mới hiển thị và được lưu vào `users.name` |  |  |  |
| TC-PROFILE-03 | PROFILE | Màn sửa profile mở | Thử tên rỗng và tên 101 ký tự | `""`; chuỗi 101 ký tự | Cả hai bị chặn/hiện lỗi; dữ liệu cũ không bị ghi đè sai |  |  |  |
| TC-PROFILE-04 | PROFILE | Màn sửa profile mở; mật khẩu tài khoản đang có | Nhập số điện thoại sai định dạng; vào Đổi mật khẩu | SĐT sai; màn đổi mật khẩu | SĐT sai được báo lỗi; Đổi mật khẩu báo “đang phát triển”, không giả vờ đổi thành công |  |  |  |
| TC-SESSION-01 | SESSION | Backend chạy với `JWT_EXPIRATION=120000`; đăng nhập và giữ giỏ | Chờ hơn 2 phút, mở Đơn hàng | Session test1 | Bị đưa về Login với thông báo hết phiên; đăng nhập lại quay về đúng màn; giỏ còn nguyên |  |  |  |
| TC-SESSION-02 | SESSION | Đăng nhập; App Inspection truy cập SharedPreferences | Sửa token trong `moc_mien_api_session` thành giá trị sai, mở Đơn hàng | Token giả không phải token thật | Xử lý như 401/hết phiên, xoá session sai và yêu cầu đăng nhập lại; không crash |  |  |  |
| TC-CHUNG-01 | CHUNG | Đăng nhập và backend sẵn sàng | Xoay màn lần lượt ở Home/Menu, Cart, Checkout, Orders, Profile | Emulator | Mỗi màn giữ trạng thái hợp lý, không crash hoặc gửi lặp đơn | CẦN KIỂM TAY — ADB direct launch không chạy được vì Activity không exported; emulator sau đó báo mất window focus. |  |  |
| TC-CHUNG-02 | CHUNG | Đang ở các màn chính và màn con | Bấm Back tuần tự từ từng màn | Luồng Home → màn con | Back về đúng màn trước; không kẹt, không quay lại màn đã logout | CẦN KIỂM TAY — ADB Back không xác nhận được vì app mất window focus. |  |  |
| TC-CHUNG-03 | CHUNG | App đang tải menu/đơn | Bật chế độ máy bay, thử thao tác, bật lại và retry | Network offline/online | Có trạng thái lỗi mạng rõ ràng; retry sau khi có mạng hoạt động, không crash | CẦN KIỂM TAY — khi bật airplane, app dừng ở splash và emulator báo mất window focus. |  |  |
| TC-CHUNG-04 | CHUNG | Thiết bị có cỡ chữ lớn nhất và Dark theme hệ thống | Mở các màn chính | Font scale lớn nhất; Dark theme bật | Nội dung/nút vẫn đọc và thao tác được; màu chữ/nền còn tương phản | CẦN KIỂM TAY |  |  |
| TC-CHUNG-05 | CHUNG | Emulator cấu hình màn nhỏ | Chạy luồng chính trên 360×640 | 360×640 px | Không mất nút quan trọng; màn cuộn được và không che thao tác chính | CẦN KIỂM TAY |  |  |

## Tổng kết

Điền số case sau khi hoàn thành chạy tay.

| Nhóm | Tổng | Pass | Fail | Chưa chạy |
|---|---:|---:|---:|---:|
| AUTH | 8 | 1 | 0 | 7 |
| MENU | 7 | 1 | 0 | 6 |
| CART | 8 | 2 | 0 | 6 |
| CHECKOUT | 8 | 1 | 0 | 7 |
| ORDERS | 7 | 1 | 0 | 6 |
| PROFILE | 4 | 0 | 0 | 4 |
| SESSION | 2 | 0 | 0 | 2 |
| CHUNG | 5 | 0 | 0 | 5 |
| **Tổng** | **49** | 6 | 0 | 43 |
