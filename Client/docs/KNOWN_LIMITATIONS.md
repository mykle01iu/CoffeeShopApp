# Hạn chế đã biết

- Không còn bug Minor đã biết trong danh sách bug Ngày 11; bug-02 và bug-03 đã sửa nhưng bug-02 cần chạy lại bài airplane-mode.
- Backend tính tổng đơn theo giá gốc món và chưa tính size, topping, phí giao hàng hoặc voucher.
- Backend chưa hỗ trợ API đổi mật khẩu.
- Backend chưa hỗ trợ khách tự huỷ đơn.
- Backend chưa có API điểm hoặc hạng thành viên.
- Backend chỉ lưu tên và email hồ sơ; số điện thoại, ngày sinh và avatar không đồng bộ lên backend.
- Đăng nhập hiện chỉ hỗ trợ email.
- Địa chỉ giao hàng, ghi chú và tuỳ chọn món trong `OrderExtras` chỉ lưu trên thiết bị và không xuất hiện khi đổi máy.
- `BASE_URL` hiện cố định ở `10.0.2.2` cho Android Emulator; máy thật cần dùng IP LAN của máy tính.
- 31 case trong E2E plan chưa chạy vì cần thao tác UI/DB/Admin hoặc cấu hình JWT ngắn; xem lý do từng case trong `E2E_TEST_PLAN.md`.
- TC-CHUNG-03 chưa chạy lại airplane-mode sau khi sửa bug-02.
- TC-CHECKOUT-08 chưa xác nhận bằng recreation Activity trong lúc request đặt hàng đang chạy.
- SESSION 401/expiry, nhiều phản hồi 401 đồng thời và thao tác huỷ Login chưa được kiểm trên emulator.
- E2E-01 hiện không còn `@Ignore` và đã chạy PASS trên emulator API 37.
- Lượt Espresso cuối sau commit `330d5e7` không chạy được vì ADB báo emulator `Unknown API Level` rồi offline; lượt đầy đủ ngay trước đó pass 10/10.
