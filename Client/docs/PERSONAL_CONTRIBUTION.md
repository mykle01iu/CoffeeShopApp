# Đóng góp cá nhân — Client

Tài liệu này ghi phần việc Client có thể đối chiếu trong repository và lịch sử commit. Không gán phần backend/Admin cho đóng góp Client.

## Phạm vi

- Phát triển và hoàn thiện ứng dụng Android Client trong module `Client`/`:client`, gồm luồng đăng nhập, thực đơn, giỏ hàng, Checkout, danh sách đơn, chi tiết đơn và hồ sơ.
- Sửa lỗi tổng tiền ở `final-01` và `final-02`. Với `final-02`, Client lưu `OrderExtras.itemsSubtotal` (đã gồm size/topping) cùng phí giao và giảm giá; `OrderTotals` dùng dữ liệu này để giữ số tiền nhất quán ở Checkout, OrderSuccess, danh sách đơn và OrderDetail. Không sửa DTO, API hoặc backend.
- Bổ sung kiểm thử đơn vị cho cách tính tổng đơn, cùng kiểm thử UI/luồng liên quan đã được ghi trong `BUGFIX_REPORT.md` và `E2E_TEST_PLAN.md`.
- Chuẩn bị tài liệu release, Final QA, kịch bản demo, checklist merge và công cụ ghi hình để nhóm có thể lặp lại thao tác kiểm tra.

## Bằng chứng trong mã nguồn

- Tính tổng phía Client: `Client/src/main/java/com/coffeeshop/client/model/OrderTotals.java`, `OrderExtras.java`, `OrderMapper.java`.
- Lưu dữ liệu bổ sung lúc đặt: `Client/src/main/java/com/coffeeshop/client/data/OrderRepository.java`.
- Hiển thị tổng tại các màn: `CheckoutActivity.java`, `OrderSuccessActivity.java`, `OrdersActivity.java`, `OrderDetailActivity.java` trong `Client/src/main/java/com/coffeeshop/client/ui/home/`.
- Kiểm thử và kết quả: `Client/src/test/`, `Client/docs/bugs/final-01.md`, `Client/docs/bugs/final-02.md`, `Client/docs/FINAL_QA.md`.

## Ghi nhận vai trò

Tên thành viên, tỷ lệ đóng góp và phần việc của các thành viên khác cần được nhóm điền theo phân công thực tế. Lịch sử Git và báo cáo kiểm thử là bằng chứng kỹ thuật; tài liệu này không tự suy ra danh tính tác giả từ môi trường máy.
