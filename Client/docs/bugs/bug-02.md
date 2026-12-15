# [Client] Menu: không báo mất mạng khi giữ danh sách đã tải

- **Mức độ:** Minor — trạng thái offline không rõ ràng; danh sách cache vẫn dùng được.
- **Thuộc:** Client
- **Màn:** Menu
- **Môi trường:** Emulator `sdk_gphone16k_x86_64`, Android API 37; backend local `http://localhost:8080`; nhánh `client/e2e-test`, commit `38ad2a1`.
- **Test case:** TC-CHUNG-03

## Tái hiện

1. Mở app online, để Menu tải danh sách món.
2. Bật airplane mode rồi chuyển sang Đơn hàng và quay lại Menu.
3. Quan sát trạng thái Menu khi offline.

- **Dữ liệu:** Danh sách menu đã tải trước đó.
- **Mong đợi:** Menu hiển thị thông báo mất mạng hoặc khối lỗi theo test case.
- **Thực tế:** Trước sửa, Orders hiện lỗi offline; Menu giữ danh sách 17 món nhưng không có thông báo mất mạng. App không crash.
- **Ảnh/log:** `Client/docs/e2e/screens/TC-CHUNG-03_orders_offline_retry.png`, `TC-CHUNG-03_orders_retry_online.png`, `TC-CHUNG-03_menu_offline.png`; không có dòng crash mới trong logcat.
- **Nguyên nhân gốc:** `MenuActivity` hiển thị catalog cache trong `onResume()` mà không kiểm tra trạng thái mạng.
- **Trạng thái:** Đã sửa ở commit `5b7f02a` trong `HomeActivity.java`, `MenuActivity.java` và `strings.xml`.
- **Kiểm lại:** Chưa chạy lại airplane-mode trên emulator sau sửa; dữ liệu cache không bị xóa.

## Tạo GitHub issue (người phụ trách tự chạy)

```powershell
gh issue create --title "[Client] Menu: không báo mất mạng khi giữ danh sách đã tải" --label bug --body-file Client/docs/bugs/bug-02.md
```
