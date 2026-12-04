# Mẫu ghi bug Client E2E

Sao chép mẫu dưới đây vào `Client/docs/bugs/bug-XX.md` cho từng case Fail. Một bug một file. Bug thuộc Backend hoặc Admin vẫn ghi nhận để chuyển đúng nhóm; không sửa các phần đó trong nhiệm vụ này.

## Thông tin bug

- **Tiêu đề:** `[Client] <màn>: <mô tả ngắn>`
- **Mức độ:** Blocker / Critical / Major / Minor
- **Định nghĩa mức độ:**
  - **Blocker:** Không thể tiếp tục luồng chính hoặc app/backend test không khởi động được.
  - **Critical:** Luồng chính chạy nhưng gây mất/sai dữ liệu nghiêm trọng, lộ dữ liệu hoặc không có cách tiếp tục.
  - **Major:** Chức năng quan trọng sai hoặc không dùng được, nhưng còn đường vòng.
  - **Minor:** Lỗi nhỏ về nội dung/hiển thị, ít ảnh hưởng đến hoàn thành luồng.
- **Thuộc:** Client / Backend / Admin
- **Màn:** <tên màn hình hoặc API>
- **Môi trường:** <emulator/máy thật, Android API, backend local/staging, commit SHA>
- **Test case:** <mã TC, nếu có>

## Tái hiện

1. <Bước 1>
2. <Bước 2>
3. <Bước 3>

- **Dữ liệu:** <tài khoản test, sản phẩm, đơn hàng; không ghi mật khẩu hoặc token>
- **Mong đợi:** <kết quả đúng>
- **Thực tế:** <điều đã xảy ra>
- **Ảnh/log:** <đường dẫn ảnh hoặc đoạn log đã lọc; không đính kèm token, mật khẩu, dữ liệu cá nhân thật>
  - Lọc Logcat theo package `com.coffeeshop.client`.
- **Ghi chú:** <tần suất, workaround, phụ thuộc; nếu bug thuộc Backend ghi `Báo nhóm Backend`, nếu thuộc Admin ghi `Báo nhóm Admin`>

## Tạo GitHub issue (người phụ trách tự chạy)

Thay title, label nếu cần, và tên file đúng với bug:

```powershell
gh issue create --title "[Client] <màn>: <mô tả ngắn>" --label bug --body-file Client/docs/bugs/bug-01.md
```
