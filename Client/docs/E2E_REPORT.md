# Ngày 11 – E2E report chốt kết quả

Nhánh `client/e2e-test`; không sửa code app, không commit. Đã tổng hợp kết quả API smoke, Espresso, ADB và phần xem ảnh đã được cung cấp.

## Kết quả theo nhóm

| Nhóm | Tổng | Pass | Fail | Chưa chạy |
|---|---:|---:|---:|---:|
| AUTH | 8 | 3 | 0 | 5 |
| MENU | 7 | 2 | 0 | 5 |
| CART | 8 | 3 | 0 | 5 |
| CHECKOUT | 8 | 1 | 0 | 7 |
| ORDERS | 7 | 2 | 0 | 5 |
| PROFILE | 4 | 2 | 0 | 2 |
| SESSION | 2 | 0 | 0 | 2 |
| CHUNG | 5 | 4 | 1 | 0 |
| **Tổng** | **49** | **17** | **1** | **31** |

Các case chưa chạy đã có lý do và mốc `Chưa chạy – kiểm ở Ngày 14 (Final QA)` tại `E2E_TEST_PLAN.md`. Kết quả PASS từ API smoke/Espresso chỉ xác nhận đúng assertion được ghi ở từng dòng; phần UI, SQL parity hoặc bước phụ chưa được chạy được nêu rõ trong ghi chú.

## Mapping kết quả tự động

| TC | Nguồn | Assertion đã xác nhận |
|---|---|---|
| TC-AUTH-01 | ADB; API-01 | Đăng ký trong app vào Home; API tạo USER thành công. |
| TC-AUTH-02 | API-02 | Email trùng bị từ chối với “Email đã tồn tại”; format email sai chưa kiểm. |
| TC-AUTH-05 / TC-AUTH-07 | E2E-02; API-04 (chỉ assertion logout/login; các bước giữ session/Back còn hẹn Final QA) | Đăng nhập/logout/login hoạt động; giữ session sau đóng/mở app và Back sau logout chưa xác nhận. |
| TC-AUTH-06 | E2E-03; API-05 | Sai mật khẩu hiện lỗi và vẫn ở Login; email chưa đăng ký chưa kiểm riêng. |
| TC-MENU-01 | E2E-04; API-07 | API trả sản phẩm available, Menu hiển thị sản phẩm; chưa so từng dòng SQL. |
| TC-CART-01 | E2E-05 | Sheet tuỳ chọn mở, thêm món và giỏ có dòng với tổng dương. |
| TC-CART-03 | E2E-08 | Chọn Không ở xác nhận giảm số lượng cuối, món vẫn còn. |
| TC-CART-08 | API-10 | API từ chối quantity 101; giới hạn UI và 50 dòng chưa kiểm. |
| TC-CHECKOUT-02 | E2E-06; API-08 | Client đặt đơn thành công; API tạo đơn PENDING. |
| TC-ORDERS-01 | E2E-07; API-11 | Đơn mới nhất hiện trên đầu với nhãn “CHỜ XÁC NHẬN”. |
| TC-ORDERS-05 | API-12 | `/orders/my` của user 2 không trả đơn user 1; UI chưa kiểm. |
| TC-PROFILE-01 / TC-PROFILE-02 | API-17 / API-18 | API đọc email và cập nhật/lưu tên; thao tác và hiển thị trên Profile chưa kiểm. |

API smoke: **18 PASS, 0 FAIL, 1 SKIP** (kiểm thử Admin bị bỏ qua do không có credential). Espresso: **E2E-02..08 PASS**; E2E-01 vẫn `@Ignore`, nhưng đăng ký app đã PASS bằng ADB ở TC-AUTH-01.

## Kết quả xem ảnh

- **TC-CHUNG-04: PASS.** Nền vẫn sáng, chữ không bị cắt; chip danh mục bị cắt nhưng cuộn ngang được. File cũ `TC-CHUNG-04_cart_large_dark.png` thực chất là ảnh Menu, đã đổi tên thành `TC-CHUNG-04_menu2_large_dark.png`; màn Giỏ chưa chụp.
- **TC-CHUNG-05: PASS.** Home/Menu/Giỏ/Checkout hiển thị đủ; nút Thanh toán không bị che.
- Emulator đã trả về cài đặt ban đầu sau lượt ADB.

## Bug theo mức ưu tiên

| Ưu tiên | Bug | Nhóm | Kế hoạch |
|---|---|---|---|
| Blocker | bug-01 — Menu crash vì kiểu view XML không khớp | Client | ĐÃ SỬA Ngày 11; tạo issue rồi đóng với comment `Fixed in client/e2e-test`. |
| Minor | bug-02 — Menu không báo offline khi còn dữ liệu đã tải | Client | Sửa/đánh giá ở Ngày 12 (`client/bugfix`). |
| Minor | bug-03 — Home hiện `★ 0.0` khi món chưa có đánh giá | Client | Sửa ở Ngày 12 (`client/bugfix`). |

### Lệnh tạo/đóng issue (người phụ trách tự chạy)

```powershell
# bug-01: tạo issue rồi dùng số issue vừa tạo để đóng
gh issue create --title "[Client] Menu: crash khi mở danh sách món" --label bug --body-file Client/docs/bugs/bug-01.md
gh issue close <ISSUE_NUMBER> --comment "Fixed in client/e2e-test"

gh issue create --title "[Client] Menu: không báo mất mạng khi giữ danh sách đã tải" --label bug --body-file Client/docs/bugs/bug-02.md
gh issue create --title "[Client] Home: thẻ 'Được yêu thích' hiện ★ 0.0 khi món chưa có đánh giá" --label bug --body-file Client/docs/bugs/bug-03.md
```

Chi tiết bug: `Client/docs/bugs/bug-01.md`, `bug-02.md`, `bug-03.md`. Không có bug Backend/Admin được ghi nhận.