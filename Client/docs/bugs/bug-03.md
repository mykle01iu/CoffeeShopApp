# [Client] Home: thẻ “Được yêu thích” hiện ★ 0.0 khi món chưa có đánh giá

- **Mức độ:** Minor — điểm đánh giá 0.0 gây hiểu nhầm cho món chưa có lượt đánh giá.
- **Thuộc:** Client
- **Màn:** Home
- **Môi trường:** Emulator `sdk_gphone16k_x86_64`, Android API 37; backend local; nhánh `client/e2e-test`.
- **Test case:** TC-CHUNG-05, TC-CHUNG-04

## Tái hiện

1. Mở Home với dữ liệu món chưa có đánh giá.
2. Quan sát thẻ trong khối “Được yêu thích”.

- **Dữ liệu:** Sản phẩm chưa có rating.
- **Mong đợi:** Ẩn khối sao khi `rating <= 0`, như Menu đã xử lý theo yêu cầu Ngày 10.
- **Thực tế:** Thẻ Home hiện `★ 0.0`.
- **Ảnh/log:** `Client/docs/e2e/screens/TC-CHUNG-05_home_360x640.png`; `Client/docs/e2e/screens/TC-CHUNG-04_home_large_dark.png`.
- **Ghi chú:** Chỉ ghi nhận bug; chưa sửa.

## Tạo GitHub issue (người phụ trách tự chạy)

```powershell
gh issue create --title "[Client] Home: thẻ 'Được yêu thích' hiện ★ 0.0 khi món chưa có đánh giá" --label bug --body-file Client/docs/bugs/bug-03.md
```