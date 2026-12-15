# [Client] Nhiều thao tác ghi thiếu cờ chống gửi lặp

- **Mức độ:** Major — thao tác nhanh hoặc gọi lại listener có thể gửi mutation lặp hoặc thêm lại nhiều dòng vào giỏ.
- **Thuộc:** Client
- **Màn:** Login, Register, Edit Profile, Order Detail (Đặt lại đơn)
- **Môi trường:** Android Client, nhánh `client/bugfix`.
- **Test case:** TC-AUTH-05, TC-PROFILE-02, TC-ORDERS-07.

## Tái hiện / phát hiện

1. Bấm nhanh liên tiếp nút Đăng nhập, Đăng ký, Lưu hồ sơ hoặc Đặt lại đơn.
2. Quan sát số request hoặc số dòng được thêm vào giỏ.

- **Mong đợi:** Mỗi lần thao tác chỉ chạy một lần; nút được mở lại sau kết quả lỗi hoặc thao tác hoàn tất.
- **Thực tế:** Một số nút chỉ đổi `enabled` mà không có cờ in-flight theo Activity; luồng Đặt lại đơn không khóa listener trước khi thêm món.
- **Nguyên nhân gốc:** Thiếu cờ boolean chống gọi lại tại các handler.
- **Trạng thái:** Đã sửa ở Ngày 12; xác minh qua rà soát code và test Espresso nếu có.
- **Ghi chú:** Chưa tái hiện bằng thao tác tay nhiều lần trên emulator.

## Tạo GitHub issue (người phụ trách tự chạy)

```powershell
gh issue create --title "[Client] Nhiều thao tác ghi thiếu cờ chống gửi lặp" --label bug --body-file Client/docs/bugs/bug-06.md
```
