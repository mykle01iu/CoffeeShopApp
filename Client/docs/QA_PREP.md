# Chuẩn bị Final QA / demo Client

## Trạng thái đã xác nhận

- Release 1.0.1 trên emulator: các case Lượt 1 đã chạy PASS, P0 Lượt 1 PASS; CART-08 không chạy phần UI do thao tác 100 lần/50 biến thể quá dài, API-10 xác nhận backend chặn quantity 101.
- Lượt 2: MENU-06, CHECKOUT-06, SESSION-01, SESSION-02 và V12-03 PASS theo kết quả người kiểm thử. Backend đã được khôi phục và `JWT_EXPIRATION` đã bỏ.
- `final-01` và `final-02` đã sửa, kiểm trên emulator. Với đơn size M + topping, “Cần thanh toán” khớp ở Checkout, OrderSuccess, danh sách đơn và OrderDetail.
- Lượt 3 DB/Admin không chạy trong Ngày 14. Các case SQL/DB/Admin/UI phụ thuộc chuẩn bị dữ liệu hoặc quyền được ghi CHƯA CHẠY; API-level PASS vẫn giữ nguyên. ORDERS-03 xác nhận khi tập demo cùng Thành viên 2.

## Câu hỏi cần thống nhất với Thành viên 3 (Backend)

Backend `orders.total_amount` hiện chỉ tính giá gốc món, chưa tính phụ thu size/topping, phí giao hàng hoặc voucher. Client lưu `OrderExtras.itemsSubtotal` đã gồm phụ thu món cùng `shippingFee` và `discount` cục bộ để hiển thị tổng nhất quán; dữ liệu extras không được backend đồng bộ. Thành viên 3 có thể cập nhật backend/DTO/API để lưu và trả về đầy đủ các khoản này không? Cần thống nhất nguồn dữ liệu chuẩn, tương thích với đơn cũ và thời điểm tích hợp.

## Trước buổi chạy

- [ ] Chọn emulator, cài đúng build 1.0.1 và kiểm tra backend/base URL.
- [ ] Dùng tài khoản demo và dữ liệu test; không đưa mật khẩu/token vào ảnh, video hoặc log được chia sẻ.
- [ ] Chuẩn bị món có size M và topping; ghi nhận phí giao hàng/voucher nếu áp dụng.
- [ ] Chạy theo `DEMO_SCRIPT.md`; đối chiếu “Cần thanh toán” ở Checkout, OrderSuccess, danh sách đơn và OrderDetail.
- [ ] Nếu tập Admin, phối hợp Thành viên 2 cho ORDERS-03; dùng dữ liệu test và hoàn nguyên trạng thái DB sau các case SQL.
- [ ] Ghi kết quả vào `FINAL_QA.md`/`E2E_TEST_PLAN.md`; lưu video hoặc ảnh vào thư mục artifact của buổi chạy.
