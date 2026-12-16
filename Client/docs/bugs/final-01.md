# final-01 — Tổng cần thanh toán không nhất quán

- **Mức độ:** Major
- **Trạng thái:** Đã sửa phía Client; cần kiểm tra lại trên emulator.
- **Phạm vi:** Checkout, OrderSuccess, OrderDetail và danh sách đơn.
- **Nguyên nhân còn lại ở backend:** Backend trả tổng tiền món và chưa cộng phí giao hàng/giảm giá; backend không thay đổi trong bản sửa này.
- **Cách sửa:** Thêm hàm thuần `OrderTotals.payable(backendTotal, shippingFee, discount)`; áp dụng tổng `max(0, backendTotal + shippingFee - discount)` ở các màn. Dữ liệu điều chỉnh tiếp tục lấy từ `OrderExtras` cục bộ. Khi không có extras, hiển thị tổng backend và ẩn phí/giảm giá, đồng thời không trình bày tổng đó như đã gồm phí cục bộ. Các màn dùng nhãn “Tiền món”, “Phí giao hàng”, “Giảm giá”, “Cần thanh toán” và chú thích “Phí giao và giảm giá tính trên ứng dụng”.
- **Kiểm thử:** `OrderTotalsTest` bao phủ extras đầy đủ, thiếu extras, giảm giá vượt tổng và phí giao bằng 0. Unit test và assembleDebug đã chạy PASS.
- **Version:** `versionCode 2`, `versionName 1.0.1`.
- **Commit:** `fix(client): consistent order totals (final-01)`.

## Kiểm tra trên emulator

- Đơn mới **#000032**: “Cần thanh toán” hiển thị **44.000đ** nhất quán ở Checkout, OrderSuccess, danh sách đơn và OrderDetail; các dòng cấu thành là Tiền món 29.000đ + Phí giao hàng 15.000đ − Giảm giá 0đ.
- Đơn cũ **#000031** không có extras: hiển thị 29.000đ từ backend và ẩn dòng phí/giảm giá.
- Người dùng xác nhận final-01 hoạt động đúng trên emulator.
