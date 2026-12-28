package com.coffeeshop.client.data.remote;

import java.util.Locale;

/** Pure Java translation table for backend error messages. */
public final class ErrorMessages {
    private ErrorMessages() { }

    public static String translate(String message, String fallback) {
        if (message == null || message.trim().isEmpty()) return fallback;
        String value = message.trim();
        String key = value.toLowerCase(Locale.ROOT);
        if (key.startsWith("khong the chuyen tu ")) return "Không thể đổi trạng thái đơn hàng.";
        switch (key) {
            case "loi he thong. vui long thu lai sau.": return "Hệ thống đang gặp sự cố. Vui lòng thử lại sau.";
            case "du lieu json khong hop le":
            case "du lieu request khong hop le": return "Dữ liệu gửi lên không hợp lệ.";
            case "yeu cau khong hop le": return "Yêu cầu không hợp lệ.";
            case "can dang nhap de truy cap tai nguyen nay":
            case "can dang nhap": return "Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại.";
            case "khong co quyen truy cap tai nguyen nay": return "Bạn không có quyền thực hiện thao tác này.";
            case "khong co quyen xem lich su don hang": return "Bạn không có quyền xem đơn hàng này.";
            case "nguoi dung khong ton tai": return "Tài khoản không còn tồn tại, vui lòng đăng nhập lại.";
            case "khong tim thay nguoi dung": return "Không tìm thấy tài khoản.";
            case "khong tim thay don hang": return "Không tìm thấy đơn hàng.";
            case "danh sach san pham khong hop le": return "Danh sách sản phẩm không hợp lệ.";
            case "san pham hoac so luong khong hop le": return "Sản phẩm hoặc số lượng không hợp lệ.";
            case "san pham bi trung trong don": return "Sản phẩm bị trùng trong đơn.";
            case "khong tim thay san pham": return "Không tìm thấy sản phẩm.";
            case "san pham dang ngung ban": return "Sản phẩm đang ngừng bán.";
            case "gia san pham khong hop le": return "Giá sản phẩm không hợp lệ.";
            case "don hang phai co san pham": return "Đơn hàng phải có ít nhất 1 món.";
            case "toi da 50 loai san pham": return "Mỗi đơn tối đa 50 món.";
            case "so luong phai >= 1": return "Số lượng phải từ 1 trở lên.";
            case "so luong toi da 100": return "Mỗi món tối đa 100 ly.";
            case "ten khong duoc de trong": return "Tên không được để trống.";
            case "ten phai co tu 1 den 100 ky tu":
            case "ten khong duoc vuot qua 100 ky tu": return "Tên phải có từ 1 đến 100 ký tự.";
            case "email da ton tai": return "Email đã tồn tại";
            case "so dien thoai da ton tai": return "Số điện thoại đã tồn tại";
            case "so dien thoai viet nam khong hop le": return "Số điện thoại Việt Nam không hợp lệ";
            case "email/so dien thoai hoac mat khau khong dung": return "Email/SĐT hoặc mật khẩu chưa đúng";
            case "current password is incorrect": return "Mật khẩu hiện tại không đúng";
            case "new password must differ": return "Mật khẩu mới không được trùng với mật khẩu hiện tại.";
            case "authentication required": return "Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại.";
            case "address not found": return "Không tìm thấy địa chỉ giao hàng.";
            case "addressid is required for delivery": return "Vui lòng chọn địa chỉ giao hàng.";
            case "this product does not support a size": return "Món này không hỗ trợ chọn size.";
            case "a product size is required": return "Vui lòng chọn size cho món.";
            case "selected size is not available for this product": return "Size đã chọn không khả dụng cho món này.";
            case "topping is not configured for this product": return "Topping đã chọn không áp dụng cho món này.";
            case "selected topping is unavailable": return "Topping đã chọn hiện đang hết.";
            case "sugar level is not supported by this product": return "Món này không hỗ trợ tuỳ chọn lượng đường.";
            case "ice level is not supported by this product": return "Món này không hỗ trợ tuỳ chọn đá.";
            case "temperature is not supported by this product": return "Món này không hỗ trợ tuỳ chọn nóng/lạnh.";
            case "payment method is invalid": return "Phương thức thanh toán không hợp lệ.";
            case "fulfillment is invalid": return "Hình thức nhận hàng không hợp lệ.";
            case "product is not available": return "Sản phẩm hiện đang ngừng bán.";
            case "order not found": return "Không tìm thấy đơn hàng.";
            case "only completed orders can be reviewed": return "Chỉ đơn hàng đã hoàn thành mới có thể đánh giá.";
            case "order has already been reviewed": return "Đơn hàng này đã được đánh giá rồi.";
            case "rating must be from 1 to 5": return "Vui lòng chọn số sao từ 1 đến 5.";
            case "only pending orders can be cancelled": return "Chỉ có thể huỷ đơn hàng đang chờ xác nhận.";
            case "birthday must be in the past": return "Ngày sinh phải là ngày trong quá khứ.";
            case "gender must be at most 30 characters":
            case "invalid gender": return "Giới tính không hợp lệ.";
            case "phone changes require a future verified-sms flow and cannot be made through profile update":
                return "Không thể thay đổi số điện thoại tại đây.";
            case "avatar url must be at most 500 characters": return "Đường dẫn ảnh đại diện quá dài.";
            case "voucher not found":
            case "user voucher not found": return "Không tìm thấy voucher.";
            case "voucher is already in the member wallet": return "Đã có trong ví";
            case "voucher is not available in the wallet": return "Không khả dụng";
            case "voucher is not redeemable with beans": return "Không đổi bằng Hạt Mộc";
            case "voucher is unavailable": return "Ngừng áp dụng";
            case "voucher has not started": return "Chưa đến thời gian";
            case "member tier does not qualify": return "Chưa đủ hạng";
            case "not enough beans to redeem": return "Chưa đủ Hạt Mộc";
            case "voucher is not active":
            case "voucher has expired":
            case "voucher expired": return "Voucher đã hết hạn hoặc không còn hiệu lực.";
            case "voucher already claimed":
            case "already claimed": return "Bạn đã nhận voucher này rồi.";
            case "voucher out of stock": return "Voucher đã hết lượt nhận.";
            case "insufficient beans":
            case "not enough beans": return "Bạn không đủ Hạt Mộc để đổi voucher này.";
            case "order total does not meet voucher minimum":
                return "Đơn hàng chưa đạt giá trị tối thiểu để áp dụng voucher.";
            case "voucher has already been used": return "Voucher này đã được sử dụng.";
            default:
                if (key.contains("voucher")) return "Voucher không hợp lệ hoặc không thể áp dụng.";
                if (key.contains("birthday")) return "Ngày sinh không hợp lệ.";
                if (key.contains("gender")) return "Giới tính không hợp lệ.";
                if (key.contains("beans")) return "Số dư Hạt Mộc không đủ.";
                return hasVietnameseDiacritics(value) ? value : fallback;
        }
    }

    private static boolean hasVietnameseDiacritics(String value) {
        for (int i = 0; i < value.length(); i++) if (value.charAt(i) > 127) return true;
        return false;
    }
}
