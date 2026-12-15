# Smoke test - emulator

- Thiet bi: sdk_gphone16k_x86_64
- Android: 17
- Package: com.coffeeshop.client
- Version: 1.0.0
- Thoi gian: 2026-12-15 17:03:53 +07:00

| Mục | Kết quả | Ghi chú |
|---|---|---|
| Cài lần đầu → Splash | Đạt |  |
| Chọn Đăng nhập/Đăng ký | Đạt |  |
| Đăng ký | Đạt |  |
| Đăng nhập | Đạt |  |
| Home tải món và ảnh | Đạt |  |
| Menu lọc/tìm | Đạt |  |
| Chi tiết món và tuỳ chọn | Đạt | Theo ảnh 07. |
| Thêm giỏ | Đạt | Theo ảnh 08. |
| Giỏ: tích chọn, sửa số lượng, xoá có xác nhận | Đạt |  |
| Checkout | Đạt | Theo ảnh 09. |
| Đặt hàng thành công | Đạt | Theo ảnh 10. |
| Lịch sử đơn và kéo làm mới | Đạt một phần | Lịch sử đạt theo ảnh 11; kéo làm mới chưa xác nhận. |
| Chi tiết đơn | Đạt | Theo ảnh 12. Số tổng tiền chưa khớp phí giao hàng; theo dõi tại final-01. |
| Profile sửa tên | Đạt |  |
| Đăng xuất | Đạt |  |
| Tắt mạng: báo lỗi, không crash | Đạt |  |
| Xoay màn ở Giỏ/Checkout không mất dữ liệu | Chưa kiểm | Chuyển Final QA Ngày 14. |
| Không crash trong adb logcat -b crash | Đạt | 0 dòng crash cho package. |

Crash log lines for package: 0

