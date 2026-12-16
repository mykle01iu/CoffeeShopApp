# final-02 — Phụ thu tuỳ chọn bị mất khỏi tổng đơn

- **Mức độ:** Critical.
- **Trạng thái:** Đã sửa và xác nhận trên emulator release 1.0.1 build sau final-02; P0 pass.
- **Phạm vi:** Checkout, OrderSuccess, danh sách đơn và OrderDetail.
- **Kết quả Lượt 1:** Release 1.0.1 trên emulator hiển thị Cần thanh toán 107.000đ tại Checkout, nhưng OrderSuccess và các màn sau hiển thị 85.000đ (lệch 22.000đ). Các luồng Lượt 1 còn lại PASS ngoại trừ CART-08 UI không chạy; backend chặn quantity 101 đã PASS (API-10). Không crash. Phần mất mạng/thử đặt lại của CHECKOUT-05 PASS.
- **Nguyên nhân:** Backend `orders.total_amount` chỉ tính giá gốc món. `OrderExtras` lưu phí giao và giảm giá nhưng không lưu Tiền món đã gồm phụ thu size/topping; các màn lịch sử tính lại từ tổng backend nên phụ thu bị bỏ.
- **Cách sửa:** Thêm `OrderExtras.itemsSubtotal`, tính từ các món đang tích trong giỏ, bao gồm size/topping, và lưu cùng extras lúc đặt hàng. `OrderTotals` dùng `itemsSubtotal + shippingFee - discount` khi subtotal dương; extras của đơn cũ có subtotal 0 vẫn dùng backend total cộng/trừ điều chỉnh; đơn không có extras dùng backend total. OrderSuccess, danh sách đơn và OrderDetail dùng cùng giá trị. Chú thích đổi thành “Phụ thu tuỳ chọn, phí giao và giảm giá tính trên ứng dụng”. Không đổi backend, DTO hay API.
- **Kiểm thử:** Unit case bao phủ subtotal 92.000đ + phí 15.000đ (backend total 70.000đ) = 107.000đ, extras cũ subtotal 0, không extras và giảm giá làm tổng âm. `:client:testDebugUnitTest` và `:client:assembleDebug` PASS.
- **Giới hạn còn lại:** `orders.total_amount` phía backend vẫn chưa gồm phụ thu, phí giao hoặc voucher; Thành viên 3 cần bổ sung sau.
- **Version:** Giữ `versionName 1.0.1`, chưa phát hành.
- **Commit:** `fix(client): keep option surcharges in order totals (final-02)`.

## Kiểm tra lại trên emulator

- **Kết quả:** PASS trên emulator với release 1.0.1 build sau final-02. Đặt đơn có size M và topping; “Cần thanh toán” khớp nhau ở Checkout, OrderSuccess, danh sách đơn và OrderDetail.
