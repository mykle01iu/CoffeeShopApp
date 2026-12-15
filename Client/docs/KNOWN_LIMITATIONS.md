# Hạn chế đã biết

- Unit test 38/38, Espresso 10/10 trên emulator API 37, API smoke 18/18 đã đạt.
- V12-02 LOGIN/REGISTER/CHECKOUT và V12-03 token expiry chưa xác nhận trên máy; chuyển Final QA Ngày 14. bug-05 đã sửa code nhưng vẫn cần kiểm thực tế.
- Backend tính tổng đơn theo giá gốc món; chưa tính size, topping, phí giao hàng hoặc voucher.
- Backend chưa hỗ trợ API đổi mật khẩu, khách tự huỷ đơn, hoặc điểm/hạng thành viên.
- Backend chỉ lưu tên và email hồ sơ; số điện thoại, ngày sinh và avatar không đồng bộ. Đăng nhập hiện chỉ hỗ trợ email.
- Địa chỉ, ghi chú và tuỳ chọn món trong `OrderExtras` lưu trên thiết bị, không đồng bộ khi đổi máy.
- `BASE_URL` đọc Gradle property `clientBaseUrl`, mặc định emulator `http://10.0.2.2:8080/api/`; máy thật cần IP LAN backend.
- `usesCleartextTraffic="true"` phục vụ demo backend HTTP nội bộ. Bản phát hành thật phải dùng HTTPS và tắt cleartext traffic.
- Một số kiểm thử cần tương tác UI, DB hoặc quyền Admin còn chờ; xem trạng thái từng case tại `E2E_TEST_PLAN.md`.
- TC-CHUNG-03 chưa chạy lại airplane-mode sau khi sửa bug-02; TC-CHECKOUT-08 chưa xác nhận recreation khi request đặt hàng đang chạy.
- final-01 (Major): backend chưa cộng phí giao hàng vào tổng đơn; UI Checkout và màn sau đặt hàng hiện tổng tiền không nhất quán. Đề xuất xử lý Ngày 14.
