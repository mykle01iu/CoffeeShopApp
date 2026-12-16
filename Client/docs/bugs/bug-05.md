# [Client] Session: nhiều phản hồi 401 có thể mở chồng màn Login

- **Mức độ:** Major — người dùng bị đưa vào nhiều màn đăng nhập và có thể lạc khỏi màn đang thao tác.
- **Thuộc:** Client
- **Màn:** Orders / OrderDetail / Profile / Checkout
- **Môi trường:** Android Client, backend local/staging; nhánh `client/bugfix`.
- **Test case:** TC-SESSION-01, TC-SESSION-02

## Tái hiện

1. Mở một màn cần đăng nhập có thể tải nhiều API cùng lúc (ví dụ OrderDetail tải đơn và lịch sử).
2. Làm token hết hạn để nhiều request nhận 401 gần nhau.
3. Quan sát số màn Login được mở.

- **Dữ liệu:** Phiên test với token hết hạn; không lưu token.
- **Mong đợi:** Một thông báo hết phiên và một màn Login duy nhất; sau đăng nhập quay lại màn trước.
- **Thực tế:** Trước sửa, `AuthExpiredHelper.handle()` luôn hiện Toast và gọi `startActivityForResult()`; không có khóa chống gọi lặp.
- **Nguyên nhân gốc:** Không có trạng thái toàn cục `loginLaunchPending` hoặc cơ chế reset khi Login kết thúc.
- **Trạng thái:** Đã sửa ở commit `526176e` bằng cờ `loginLaunchPending`, reset khi Login kết thúc.
- **Kiểm lại:** V12-03 PASS theo ảnh trên bản debug: về Login, đăng nhập lại về Lịch sử đơn hàng, giỏ còn Nâu đá, rồi Login hiện toast hết hạn. Script đếm package release nên báo LoginActivity=0 cho app `.debug`; top chỉ cho thấy một Login, không có bằng chứng mở chồng hai Login. Nhiều phản hồi 401 đồng thời vẫn chưa stress test riêng.
- **Ghi chú:** Không xoá giỏ; luồng interceptor 401 hiện vẫn giữ dữ liệu giỏ.

## Tạo GitHub issue (người phụ trách tự chạy)

```powershell
gh issue create --title "[Client] Session: nhiều phản hồi 401 có thể mở chồng màn Login" --label bug --body-file Client/docs/bugs/bug-05.md
```
