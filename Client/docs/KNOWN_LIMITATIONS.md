# Hạn chế đã biết

- Unit test 46/46, `:client:assembleDebug` PASS; API smoke 18/18 PASS. Espresso gần nhất 8/10; E06 timeout vì nút đặt đơn ngoài viewport và E07 thất bại dây chuyền. Đã sửa test cuộn, cần chạy lại.
- V12-02 LOGIN/REGISTER/CHECKOUT PASS Lượt 1 sau nhập dữ liệu rồi xoay dọc→ngang→dọc. V12-03/bug-05 PASS Lượt 2 trên bản debug; script đếm theo package release nên LoginActivity=0, nhưng top chỉ có một Login. Chi tiết trong E2E_TEST_PLAN.md.
- Backend `orders.total_amount` vẫn chỉ tính giá gốc món, chưa gồm phụ thu size/topping, phí giao hàng hoặc voucher. Client lưu tiền món đã gồm size/topping, phí và giảm giá trong `OrderExtras` cục bộ để hiển thị nhất quán; Thành viên 3 cần cập nhật backend sau. Xem `bugs/final-02.md`.
- Backend chưa hỗ trợ API đổi mật khẩu, khách tự huỷ đơn, hoặc điểm/hạng thành viên.
- Backend chỉ lưu tên và email hồ sơ; số điện thoại, ngày sinh và avatar không đồng bộ. Đăng nhập hiện chỉ hỗ trợ email.
- Địa chỉ, ghi chú và tuỳ chọn món trong `OrderExtras` lưu trên thiết bị, không đồng bộ khi đổi máy.
- `BASE_URL` đọc Gradle property `clientBaseUrl`, mặc định emulator `http://10.0.2.2:8080/api/`; máy thật cần IP LAN backend.
- `usesCleartextTraffic="true"` phục vụ demo backend HTTP nội bộ. Bản phát hành thật phải dùng HTTPS và tắt cleartext traffic.
- Một số kiểm thử cần tương tác UI, DB hoặc quyền Admin còn chờ; xem trạng thái từng case tại `E2E_TEST_PLAN.md`.
- Một số case còn cần DB/Admin hoặc thiết bị thật; xem trạng thái cụ thể trong `FINAL_QA.md` và `E2E_TEST_PLAN.md`.

