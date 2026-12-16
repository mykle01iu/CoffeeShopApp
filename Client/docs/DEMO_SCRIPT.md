# Kịch bản demo Client 1.0.1

Kịch bản thao tác theo nhãn đang có trong Client Android. Dùng tài khoản demo và dữ liệu không nhạy cảm; không chiếu mật khẩu, token hoặc thông tin cá nhân. Demo tập trung vào luồng khách hàng. Bước Admin đổi trạng thái thuộc buổi tập riêng với Thành viên 2.

| # | Thao tác | Kết quả cần xác nhận |
|---:|---|---|
| 1 | Mở app, chọn “Đăng ký”; nhập tên/email/mật khẩu test, đồng ý Điều khoản sử dụng và Chính sách bảo mật, bấm “Tạo tài khoản”. | Tạo tài khoản thành công và vào “Trang chủ”. |
| 2 | Ở thanh điều hướng, chọn “Thực đơn”. Chọn một món có tuỳ chọn; trong màn tuỳ chọn chọn size M và topping, rồi xác nhận thêm vào giỏ. | Món và các tuỳ chọn hiện trong “Giỏ hàng”; số tiền phản ánh phụ thu. |
| 3 | Mở “Giỏ hàng”, kiểm tra dòng món được tích và tổng, rồi bấm “Thanh toán”. | Checkout hiển thị địa chỉ, phương thức thanh toán, “Tiền món”, “Phí giao hàng”, “Giảm giá” và “Cần thanh toán”. |
| 4 | Nếu app yêu cầu đăng nhập, đăng nhập bằng tài khoản demo rồi tiếp tục Checkout. Chọn/nhập địa chỉ và phương thức thanh toán hợp lệ. | Quay lại đúng luồng Checkout, giỏ vẫn giữ món và tuỳ chọn. |
| 5 | Đối chiếu “Cần thanh toán”, sau đó bấm “Đặt hàng” một lần. | Mở “Đặt hàng thành công!”; tổng tiền thanh toán bằng Checkout, không tạo đơn lặp. |
| 6 | Chọn “Xem đơn hàng”, hoặc mở tab “Đơn hàng”; mở đơn vừa tạo. | Đơn mới hiện ở đầu danh sách; OrderDetail giữ cùng tiền món và cần thanh toán. |
| 7 | Trở về “Trang chủ” và kết thúc demo. | Không có crash; backend phản hồi bình thường. Nếu cần chuyển trạng thái đơn, Thành viên 2 thao tác trên Admin trong buổi tập riêng. |

## Ghi hình

Từ thư mục gốc repository, liệt kê bước để đối chiếu trước khi ghi:

```powershell
.\Client\scripts\record-demo.ps1 -ListSteps
```

Ghi màn hình emulator tối đa 180 giây (mặc định 120 giây):

```powershell
.\Client\scripts\record-demo.ps1 -DurationSec 120
```

Video được lưu dưới `Client/artifacts/demo-recordings/`. Script cần Android Debug Bridge (ADB), một emulator/thiết bị được kết nối và app đang mở ở màn hình đầu demo.
