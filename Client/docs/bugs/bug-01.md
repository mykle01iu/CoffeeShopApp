# [Client] Menu: crash khi mở danh sách món

- **Mức độ:** Blocker — không vào được Menu nên không thể đặt món.
- **Trạng thái:** Đã sửa ở Ngày 11 (1 dòng XML).
- **Thuộc:** Client
- **Màn:** Menu
- **Môi trường:** Pixel_6a emulator, API 37; backend local `http://localhost:8080`; nhánh `client/e2e-test`.
- **Bước tái hiện:** Mở app, chạm tab Thực đơn.
- **Mong đợi:** Danh sách sản phẩm tải và hiển thị.
- **Thực tế:** App crash khi tạo MenuActivity.
- **Nguyên nhân gốc:** Ngày 10 chuyển MenuActivity sang RecyclerView nhưng layout chưa đổi; build không bắt được lỗi ép kiểu.
- **Nguyên nhân từ log:** `ClassCastException: android.widget.LinearLayout cannot be cast to androidx.recyclerview.widget.RecyclerView` tại `MenuActivity.java:63`. `activity_menu.xml` khai báo `menuProductRows` là `LinearLayout`.
- **Ảnh/log:** `Client/docs/e2e/screens/E2E-04.png`; báo cáo `Client/build/reports/androidTests/connected/debug/com.coffeeshop.client.e2e.MainFlowE2ETest.html`.
- **Ghi chú:** Đã đổi `menuProductRows` thành `RecyclerView` trong XML; giữ nguyên id và các thông số kích thước/lề.
