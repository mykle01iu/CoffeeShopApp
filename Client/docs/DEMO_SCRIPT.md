# Kịch bản demo Client 1.0.1 — PHẦN C

Thời lượng mục tiêu: 5–7 phút. Dùng tài khoản và địa chỉ demo, không đọc to mật khẩu/token hoặc thông tin cá nhân. Tên màn/nút dưới đây khớp UI Client hiện tại. Thành viên 2 cần sẵn sàng trên Admin ở đoạn đổi trạng thái.

| Mốc (mm:ss) | Thao tác | Lời nói | Người xem cần thấy |
|---|---|---|---|
| 00:00–00:25 | Mở app từ Splash, qua “Chào mừng”; chọn “Đăng ký”, nhập tài khoản demo, tick điều khoản và bấm “Tạo tài khoản”. | “Đây là luồng khách hàng mới; thông tin tài khoản chỉ dùng cho buổi demo.” | Splash → Chào mừng → form Đăng ký → “Trang chủ”. |
| 00:25–01:05 | Chọn tab “Thực đơn”; lọc một danh mục rồi chọn “Tất cả”; nhập `tra dao` vào ô tìm kiếm. | “Có thể lọc danh mục và tìm món không dấu.” | Danh sách lọc được, kết quả tìm “Trà đào” phù hợp. |
| 01:05–01:35 | Mở một món có tuỳ chọn. Chọn size M và một topping; xác nhận thêm vào giỏ. | “Giá dòng món tính cả tuỳ chọn trước khi đặt.” | Chi tiết món, size M, topping và phụ thu được chọn. |
| 01:35–02:15 | Mở “Giỏ hàng”; tích chọn dòng. Thêm cùng món/cùng tuỳ chọn để gộp; bấm `+`, `−`; thử xoá dòng bằng `×` rồi chọn “Hoàn tác”. | “Giỏ giữ lựa chọn, gộp dòng giống nhau và cho phép hoàn tác xoá.” | Trạng thái tích chọn, số lượng/tạm tính đổi đúng; dòng được khôi phục sau “Hoàn tác”. |
| 02:15–03:05 | Bấm “Thanh toán”. Chọn/nhập địa chỉ demo; ghi chú ngắn; chọn “Tiền mặt khi nhận hàng (COD)”. Đọc các dòng tiền trước khi bấm “Đặt hàng”. | “Client hiển thị Tiền món, Phí giao hàng và Cần thanh toán; voucher nếu dùng sẽ hiện ở Giảm giá.” | Các nhãn “Tiền món”, “Phí giao hàng”, “Giảm giá”, “Cần thanh toán”; giá size/topping đã được tính. |
| 03:05–03:30 | Bấm “Đặt hàng” một lần; ở màn “Đặt hàng thành công!” chọn “Xem đơn hàng”. | “Đơn được tạo và màn thành công hiện cùng số tiền.” | Mã đơn và tổng khớp Checkout. |
| 03:30–04:15 | Trong “Lịch sử đơn hàng”, ghi nhận đơn PENDING. Thành viên 2 dùng Admin đổi PENDING→PREPARING. Trở Client và kéo danh sách xuống làm mới. | “Thành viên 2 cập nhật trạng thái bằng vai trò Admin; Client tải trạng thái mới.” | Đơn chuyển sang “ĐANG CHUẨN BỊ” sau refresh. |
| 04:15–04:45 | Mở đơn vào “Chi tiết đơn hàng”; xem dòng lịch sử trạng thái. | “Chi tiết đơn hiển thị trạng thái và lịch sử thay đổi.” | Timeline có PENDING rồi PREPARING; tổng tiền khớp. |
| 04:45–05:20 | Chọn tab “Tài khoản”, vào “Chỉnh sửa hồ sơ”, sửa “Họ và tên” thành tên demo khác rồi “Lưu thay đổi”. | “Tên hồ sơ được cập nhật qua API.” | Thông báo lưu thành công và tên mới hiển thị. |
| 05:20–06:10 | Bật chế độ máy bay; vào “Thực đơn”/tải lại để hiện trạng thái offline. Tắt chế độ máy bay, bấm “Thử lại”. | “Khi mất mạng app báo rõ trạng thái, không crash; sau khi mạng trở lại có thể tải lại.” | Thông báo lỗi mạng, sau đó danh sách tải lại thành công. |
| 06:10–06:30 | Mở “Tài khoản”, bấm “Đăng xuất”. | “Kết thúc bằng đăng xuất để không để lại phiên người dùng.” | Về màn Đăng nhập/Chào mừng; Back không mở lại session đã đăng xuất. |

## Checklist T−30 phút

- [ ] Xác nhận với Thành viên 2 thời điểm đổi PENDING→PREPARING; kiểm tra Admin đăng nhập và chuẩn bị đúng đơn test.
- [ ] Kiểm tra backend đang chạy, `Invoke-RestMethod http://localhost:8080/api/products` trả dữ liệu và port 8080 không bị process cũ chiếm.
- [ ] Emulator đã boot, đúng thiết bị/độ phân giải, mạng hoạt động; xác nhận `adb devices` và chọn đúng serial.
- [ ] Cài đúng Client release 1.0.1; xác nhận package `com.coffeeshop.client`, versionName 1.0.1 và URL emulator `10.0.2.2`.
- [ ] Kiểm tra APK có chữ ký phù hợp với bản cài. Không commit/gửi keystore, mật khẩu ký, token hoặc tài khoản thật.
- [ ] Chuẩn bị email demo chưa đăng ký, tên giả, địa chỉ demo, món có size M và topping; dùng voucher chỉ khi đã xác nhận còn hợp lệ.
- [ ] Xác nhận món đang bán; chuẩn bị dữ liệu lọc/tìm `tra dao`, tạo đơn và xem lịch sử; ghi trạng thái ban đầu cần khôi phục.
- [ ] Đặt font/màn hình dễ đọc; tắt chế độ máy bay, Do Not Disturb và thông báo cá nhân; dọn thông báo nhạy cảm.
- [ ] Kiểm tra nhanh các màn/nút “Đăng ký”, “Thực đơn”, “Giỏ hàng”, “Thanh toán”, “Đặt hàng”, “Đơn hàng”, “Tài khoản”, “Đăng xuất”.
- [ ] Kiểm tra âm thanh/micro/chiếu màn hình, bộ sạc, dung lượng lưu trữ và quyền lưu video.
- [ ] Chạy `.\Client\scripts\record-demo.ps1 -ListSteps`; dùng công cụ quay dài cho cả demo hoặc ghi nhiều đoạn ADB tối đa 180 giây/đoạn.
- [ ] Mở sẵn video dự phòng 3 phút trong `Client/dist/demo/`, kiểm tra tiếng/hình và cách chuyển nhanh sang phát video.
- [ ] Chốt ai thao tác, ai thuyết minh, ai xử lý Admin và ai phát video; tránh để mật khẩu/token lọt vào khung hình.

## Sự cố và cách xử lý

| Sự cố | Cách xử lý / lệnh |
|---|---|
| Port 8080 đang bận | Xem listener: `Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue`; kiểm tra PID bằng `Get-Process -Id <PID>`. Chỉ dừng đúng backend cũ đã nhận diện: `Stop-Process -Id <PID>`, rồi chạy `.\mvnw.cmd spring-boot:run`. |
| Emulator treo hoặc snapshot lỗi | Device Manager → AVD → “Cold Boot Now”. CLI: đóng AVD cũ rồi `emulator -avd <AVD_NAME> -no-snapshot-load`; kiểm tra `adb devices`. |
| `Couldn't terminate previous instance` | Đóng AVD cũ trong Device Manager, chạy `adb kill-server; adb start-server; adb devices`. Nếu emulator cũ còn treo, đóng đúng process từ Task Manager rồi Cold Boot. |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | APK và app cài có chữ ký khác. Chỉ trên emulator demo: `adb uninstall com.coffeeshop.client`; `adb install <APK_PATH>`. Gỡ app sẽ xoá dữ liệu local. |
| API trả 401 | Đăng xuất/đăng nhập lại bằng tài khoản demo để lấy token mới; xác nhận base URL/backend đúng. Không đưa token vào log/chat; nếu lỗi lặp lại thì phát video dự phòng. |
| Mất mạng LAN giữa điện thoại và backend | Kiểm tra `ipconfig`, cùng Wi‑Fi/VLAN, firewall và `Test-NetConnection <SERVER_IP> -Port 8080`. Build với `-PclientBaseUrl=http://<SERVER_IP>:8080/api/`; emulator dùng `http://10.0.2.2:8080/api/`. |
| Demo trực tiếp bị gián đoạn | Dừng thao tác, báo chuyển phương án và phát video đã kiểm tra: `Start-Process .\Client\dist\demo\<VIDEO_FILE>.mp4`. Ghi nhận để chạy lại; không bấm Đặt hàng lần nữa khi chưa kiểm tra đơn vừa gửi. |

## Bản rút gọn 3 phút

1. 00:00–00:25: mở phiên demo tại “Trang chủ”, giới thiệu app.
2. 00:25–00:55: “Thực đơn” → lọc → tìm `tra dao` → mở món, chọn size M và topping.
3. 00:55–01:25: “Giỏ hàng” → kiểm dòng/tạm tính → “Thanh toán”; chỉ địa chỉ demo, COD, Tiền món/Phí giao hàng/Cần thanh toán.
4. 01:25–01:55: “Đặt hàng” → “Đặt hàng thành công!” → “Xem đơn hàng”; nêu tổng khớp.
5. 01:55–02:20: “Chi tiết đơn hàng” và lịch sử; Thành viên 2 đổi trạng thái trước đó nếu cần trình bày Admin.
6. 02:20–02:45: “Tài khoản” → “Chỉnh sửa hồ sơ” → “Lưu thay đổi”.
7. 02:45–03:00: phát clip offline/retry nếu cần, kết thúc bằng “Đăng xuất”.

## Ghi hình

`ParseFile` đọc bảng timeline ở trên:

```powershell
.\Client\scripts\record-demo.ps1 -ListSteps
```

Ghi tối đa 180 giây mỗi đoạn (giới hạn Android screenrecord), mặc định 120 giây:

```powershell
.\Client\scripts\record-demo.ps1 -DurationSec 120
```

Video được lưu trong `Client/dist/demo/` (đã ignore). Dùng công cụ quay có giới hạn dài hơn hoặc ghép 2–3 đoạn ADB cho demo 5–7 phút.
