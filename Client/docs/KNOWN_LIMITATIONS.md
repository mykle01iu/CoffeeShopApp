# Hạn chế đã biết

- Unit test 46/46, `:client:assembleDebug` PASS; Espresso 10/10 trên emulator API 37, API smoke 18/18 đã đạt trước đó.
- V12-02 LOGIN/REGISTER/CHECKOUT và V12-03 token expiry chưa xác nhận trên máy; chuyển Final QA Ngày 14. bug-05 đã sửa code nhưng vẫn cần kiểm thực tế.
- Backend `orders.total_amount` vẫn chỉ tính giá gốc món, chưa gồm phụ thu size/topping, phí giao hàng hoặc voucher. Client lưu tiền món đã gồm size/topping, phí và giảm giá trong `OrderExtras` cục bộ để hiển thị nhất quán; Thành viên 3 cần cập nhật backend sau. Xem `bugs/final-02.md`.
- Backend chưa hỗ trợ API đổi mật khẩu, khách tự huỷ đơn, hoặc điểm/hạng thành viên.
- Backend chỉ lưu tên và email hồ sơ; số điện thoại, ngày sinh và avatar không đồng bộ. Đăng nhập hiện chỉ hỗ trợ email.
- Địa chỉ, ghi chú và tuỳ chọn món trong `OrderExtras` lưu trên thiết bị, không đồng bộ khi đổi máy.
- `BASE_URL` đọc Gradle property `clientBaseUrl`, mặc định emulator `http://10.0.2.2:8080/api/`; máy thật cần IP LAN backend.
- `usesCleartextTraffic="true"` phục vụ demo backend HTTP nội bộ. Bản phát hành thật phải dùng HTTPS và tắt cleartext traffic.
- Một số kiểm thử cần tương tác UI, DB hoặc quyền Admin còn chờ; xem trạng thái từng case tại `E2E_TEST_PLAN.md`.
- TC-CHUNG-03 chưa chạy lại airplane-mode sau khi sửa bug-02; TC-CHECKOUT-08 chưa xác nhận recreation khi request đặt hàng đang chạy.

