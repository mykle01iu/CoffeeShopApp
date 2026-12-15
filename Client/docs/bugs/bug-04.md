# [Client] Checkout: đặt hàng có thể gửi lặp sau khi Activity bị tạo lại

- **Mức độ:** Critical — gửi lặp có thể tạo nhiều đơn thật cho cùng một lần đặt hàng.
- **Thuộc:** Client
- **Màn:** Checkout
- **Môi trường:** Android Client, backend local/staging; nhánh `client/bugfix`.
- **Test case:** TC-CHECKOUT-04, TC-CHUNG-01

## Tái hiện

1. Mở Checkout với món đã chọn và địa chỉ hợp lệ.
2. Bấm Đặt hàng để request bắt đầu.
3. Khi request đang chạy, xoay màn hoặc bật “Don't keep activities” để tạo lại Checkout, rồi bấm Đặt hàng lần nữa.

- **Dữ liệu:** Một payload đặt hàng; không ghi thông tin đăng nhập.
- **Mong đợi:** Chỉ một request `createOrder`; màn tạo lại khóa nút khi request đang chạy và tới OrderSuccess nếu request trước đã thành công.
- **Thực tế:** Trước sửa, cờ `placing` chỉ tồn tại trong instance CheckoutActivity; OrderRepository chưa có cờ `inFlight` hoặc kết quả chờ điều hướng.
- **Nguyên nhân gốc:** Trạng thái request chỉ nằm trong Activity và callback gắn với instance cũ; Activity mới có thể gửi request thứ hai.
- **Trạng thái:** Đã sửa ở `97e95be`, `7db5624` và `330d5e7`.
- **Ảnh/log:** Espresso `E2E-10` PASS: bấm nhanh nút Đặt hàng hai lần, số đơn qua API tăng đúng một; sau commit cuối emulator offline nên không rerun được; chưa kiểm xoay/Don't keep activities khi request đang chạy.
- **Ghi chú:** Repository giữ cờ request in-flight, kết quả thành công chờ Activity Checkout hiện tại nhận và khôi phục OrderSuccess sau recreation; kết quả lỗi cũng mở khóa Activity mới.

## Tạo GitHub issue (người phụ trách tự chạy)

```powershell
gh issue create --title "[Client] Checkout: đặt hàng có thể gửi lặp sau khi Activity bị tạo lại" --label bug --body-file Client/docs/bugs/bug-04.md
```
