package com.coffeeshop.client.data.remote;

import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class ApiErrorsTest {
    @Test public void keepsAccentedBackendMessage() { assertEquals("Email đã tồn tại", ApiErrors.translate(" Email đã tồn tại ", "fallback")); }
    @Test public void translatesSystemError() { assertEquals("Hệ thống đang gặp sự cố. Vui lòng thử lại sau.", ApiErrors.translate("Loi he thong. Vui long thu lai sau.", "fallback")); }
    @Test public void translatesInvalidRequest() { assertEquals("Dữ liệu gửi lên không hợp lệ.", ApiErrors.translate("Du lieu JSON khong hop le", "fallback")); }
    @Test public void translatesUnknownPermission() { assertEquals("Bạn không có quyền xem đơn hàng này.", ApiErrors.translate("khong co quyen xem lich su don hang", "fallback")); }
    @Test public void translatesProductConflict() { assertEquals("Sản phẩm đang ngừng bán.", ApiErrors.translate("San pham dang ngung ban", "fallback")); }
    @Test public void translatesStatusChangePrefix() { assertEquals("Không thể đổi trạng thái đơn hàng.", ApiErrors.translate("Khong the chuyen tu A sang B", "fallback")); }
    @Test public void unknownAsciiReturnsCallerFallback() { assertEquals("Please retry", ApiErrors.translate("Unlisted backend error", "Please retry")); }
    @Test public void nullAndEmptyReturnFallback() {
        assertEquals("fallback", ApiErrors.translate(null, "fallback"));
        assertEquals("fallback", ApiErrors.translate("  ", "fallback"));
    }
}
