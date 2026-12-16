# Hạn chế đã biết

- Unit test 46/46, `:client:assembleDebug` PASS; Espresso 10/10 trên emulator API 37, API smoke 18/18 đã đạt trước đó.
- V12-02 LOGIN/REGISTER/CHECKOUT đã PASS ở Lượt 1 bằng thao tác nhập dữ liệu rồi xoay dọc→ngang→dọc; V12-03 và bug-05 đã PASS ở Lượt 2. Runner V12-03 có sai khác package `.debug`/bộ đếm Login như ghi trong E2E_TEST_PLAN.md.
- Backend `orders.total_amount` vẫn chỉ tính giá gốc món, chưa gồm phụ thu size/topping, phí giao hàng hoặc voucher. Client lưu tiền món đã gồm size/topping, phí và giảm giá trong `OrderExtras` cục bộ để hiển thị nhất quán; Thành viên 3 cần cập nhật backend sau. Xem `bugs/final-02.md`.
- Backend chưa hỗ trợ API đổi mật khẩu, khách tự huỷ đơn, hoặc điểm/hạng thành viên.
- Backend chỉ lưu tên và email hồ sơ; số điện thoại, ngày sinh và avatar không đồng bộ. Đăng nhập hiện chỉ hỗ trợ email.
- Địa chỉ, ghi chú và tuỳ chọn món trong `OrderExtras` lưu trên thiết bị, không đồng bộ khi đổi máy.
- `BASE_URL` đọc Gradle property `clientBaseUrl`, mặc định emulator `http://10.0.2.2:8080/api/`; máy thật cần IP LAN backend.
- `usesCleartextTraffic="true"` phục vụ demo backend HTTP nội bộ. Bản phát hành thật phải dùng HTTPS và tắt cleartext traffic.
- Một số kiểm thử cần tương tác UI, DB hoặc quyền Admin còn chờ; xem trạng thái từng case tại `E2E_TEST_PLAN.md`.
- Một số case còn cần DB/Admin hoặc thiết bị thật; xem trạng thái cụ thể trong `FINAL_QA.md` và `E2E_TEST_PLAN.md`.

