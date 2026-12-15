# final-01 — Tổng đơn không cộng phí giao hàng

- **Mức độ:** Major
- **Khu vực:** Checkout / OrderSuccess / OrderDetail
- **Bằng chứng:** Ảnh emulator 09 (Checkout), 10 (OrderSuccess), 12 (OrderDetail).
- **Hiện tượng:** Checkout hiển thị tổng **44.000đ**, gồm phí giao hàng **15.000đ**. OrderSuccess và OrderDetail hiển thị tổng **29.000đ**. OrderDetail vẫn ghi phí giao hàng **15.000đ** trong khi “Tổng cộng” là **29.000đ**.
- **Nguyên nhân đã xác định:** Backend chưa tính phí giao hàng vào tổng đơn.
- **Kỳ vọng:** Tổng tiền nhất quán giữa Checkout, OrderSuccess và OrderDetail, có tính phí giao hàng.
- **Đề xuất:** Sửa và kiểm tra phép tính tổng phí giao hàng trong Ngày 14. Không sửa code trong lượt release này.
