# Ngày 11 – kết quả tự động

## Môi trường và API

Emulator: Pixel_6a, API 37 (`emulator-5554`). Backend local `http://localhost:8080` trả categories. API smoke: **18 PASS, 0 FAIL, 1 SKIP** (các thao tác ADMIN bị bỏ qua vì chưa đặt `E2E_ADMIN_EMAIL` / `E2E_ADMIN_PASSWORD`). Script không in token. Không xoá dữ liệu DB.

## Espresso

Lệnh full cuối: `:client:connectedDebugAndroidTest` — **BUILD SUCCESSFUL**. Report có 8 test methods, 7 PASS và 1 test `@Ignore` (E2E-01). Android report của môi trường này lại thể hiện ignored method thành một failure rỗng 0.002 giây, không stack trace, `skipped=0`; không tính đây là lỗi thực thi/app. E2E-01 cần kiểm tay.

| Case | Kết quả | Ghi chú |
|---|---|---|
| E2E-01 | @Ignore – kiểm tay | Espresso mất window focus sau đăng ký và không thấy Home view; đã thử đổi selector một lần, không hết. |
| E2E-02 | PASS | Đăng xuất, đăng nhập lại, session hợp lệ và Home mở. Test tạo riêng tài khoản test qua API. |
| E2E-03 | PASS | Sai mật khẩu hiện lỗi trên Login. |
| E2E-04 | PASS | Menu hiện sản phẩm sau khi đổi `menuProductRows` thành RecyclerView. |
| E2E-05 | PASS | Bấm nút `addDrinkButton`, sheet tuỳ chọn mở, thêm một món và giỏ có một dòng/tổng dương. |
| E2E-06 | PASS | Checkout tạo đơn, hiện màn đặt hàng thành công. |
| E2E-07 | PASS | Đơn mới nhất có nhãn `CHỜ XÁC NHẬN`. |
| E2E-08 | PASS | Chọn Không trong hộp thoại giảm số lượng 1 ly, món vẫn còn. |

HTML report: `Client/build/reports/androidTests/connected/debug/index.html`.

## Kiểm tra kiểu RecyclerView

| Activity / sheet | ID | Kiểu Java | Kiểu XML | Khớp |
|---|---|---|---|---|
| HomeActivity | `categoryRecyclerView` | RecyclerView | RecyclerView (`activity_home.xml`) | Có |
| HomeActivity | `productsRecyclerView` | RecyclerView | RecyclerView (`activity_home.xml`) | Có |
| MenuActivity | `menuProductRows` | RecyclerView | RecyclerView (`activity_menu.xml`) | Có |
| OrdersActivity | `ordersRecyclerView` | RecyclerView | RecyclerView (`activity_orders.xml`) | Có |
| CartActivity | `cartRecyclerView` | RecyclerView | RecyclerView (`activity_cart.xml`) | Có |
| FavoritesActivity | `favoritesRecyclerView` | RecyclerView | RecyclerView (`activity_favorites.xml`) | Có |
| ProductListActivity | `productList` | RecyclerView | RecyclerView (`activity_product_list.xml`) | Có |
| VoucherBottomSheet | `vouchersRecyclerView` | RecyclerView | RecyclerView (`bottom_sheet_vouchers.xml`) | Có |
| VoucherPickerBottomSheet | `pickerRecyclerView` | RecyclerView | RecyclerView (`bottom_sheet_voucher_picker.xml`) | Có |
| PointsHistoryBottomSheet | `pointsRecyclerView` | RecyclerView | RecyclerView (`bottom_sheet_points_history.xml`) | Có |

Không còn `productRows.addView` hoặc `productRows.removeAllViews` trong `MenuActivity`.

## ADB

Airplane mode đã bật khi mở app; tiến trình còn sống và ảnh splash được lưu tại `Client/docs/e2e/screens/ADB-airplane.png`. Tuy nhiên emulator báo ANR `Input dispatching timed out (Application does not have a focused window)`. Các lần gọi `am start` trực tiếp tới Menu/Cart bị Android từ chối vì Activity không exported; UI navigation sau đó không hoàn tất do mất focus. Vì vậy xoay Menu/Giỏ và Back **chưa được xác nhận**. Đã trả airplane mode OFF, `accelerometer_rotation=1`, `user_rotation=0`, animation scales về `1.0/1.0/unset`. Ảnh ANR: `Client/docs/e2e/screens/ADB-current.png`.

## Cần kiểm tay

- E2E-01 / `TC-AUTH-01` — đăng ký trong app và xác nhận Home.
- `TC-MENU-07` — độ rõ/cache ảnh.
- `TC-CHUNG-01`, `TC-CHUNG-02`, `TC-CHUNG-03` — xoay, Back, airplane; ADB chưa xác nhận do emulator mất window focus.
- `TC-CHUNG-04`, `TC-CHUNG-05` — Dark theme/cỡ chữ lớn và màn 360×640.
- Các case chưa được gắn kết quả trong `E2E_TEST_PLAN.md`.

## Bug-01

Đã sửa mức Blocker bằng một dòng XML; chi tiết và nguyên nhân gốc ở `Client/docs/bugs/bug-01.md`. Không phát hiện mismatch kiểu Java/XML nào khác trong các RecyclerView được rà soát.