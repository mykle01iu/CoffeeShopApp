# Đồng bộ phí giao hàng và xác nhận báo giá

Ngày bàn giao: 25/12/2026. Nhánh: `backend/shipping-config-sync`.
Phạm vi: Backend. Chưa commit, push, merge hoặc deploy; không chạy migration, không đổi dữ liệu production, không thêm QR và không sửa Client/Admin.

## Nguồn cấu hình

`app_config`, bản ghi `id=1`, là nguồn duy nhất cho `shippingFee` và `freeShippingThreshold`.
`GET /api/app-config`, `GET /api/admin/app-config`, phản hồi `PUT /api/admin/app-config` và OrderService dùng chung cấu hình hiệu lực qua `AppConfigService`.

| Trường hợp | Hành vi |
|---|---|
| Chưa có bản ghi | Phí 15000.00, ngưỡng 99000.00; đọc không tự tạo bản ghi |
| Trường DB là null | Chỉ trường null dùng mặc định; đọc không ghi lại DB |
| Phí bằng 0 | Hợp lệ, giao hàng miễn phí |
| Ngưỡng bằng 0 | Hợp lệ, mọi subtotal không âm đều đạt ngưỡng miễn phí |
| Giá trị âm | PUT trả 400, không lưu; nếu dữ liệu âm đã tồn tại trong DB, đọc/báo giá trả 409, không tự sửa dữ liệu |
| Giá trị vượt decimal(15,2) hoặc quá hai chữ số thập phân | PUT trả 400 |

PUT giữ hợp đồng thay thế cấu hình hiện có: Admin nên GET toàn bộ rồi sửa hai trường và PUT toàn bộ. Không phải PATCH; trường thông tin cửa hàng bị bỏ qua có thể bị xóa, trường phí/ngưỡng bỏ qua hoặc null dùng mặc định. ID trong request luôn được đặt thành 1. GET/PUT quản trị cần `ROLE_ADMIN`: chưa đăng nhập trả 401, USER trả 403. GET công khai không cần JWT.

Không còn sử dụng `ORDER_SHIPPING_FEE`, `ORDER_FREE_SHIPPING_THRESHOLD` hay `mocmien.order.*` để ghi đè giá. Không cache cấu hình: sau khi PUT thành công, preview và tạo đơn mới đọc giá mới, không cần restart. Các request đã bắt đầu đồng thời với PUT có thể dùng snapshot cấu hình chúng đã đọc; không khóa giá xuyên suốt thời gian khách xem preview.

## Tính giá

Preview và tạo đơn tiếp tục dùng chung hàm `quote` của OrderService:

- DELIVERY: nếu `subtotal < freeShippingThreshold`, thu `shippingFee`; bằng hoặc lớn hơn ngưỡng thì phí 0.
- PICKUP và DINE_IN: phí 0. Fulfillment bị bỏ qua vẫn mặc định PICKUP như trước.
- Subtotal vẫn tính từ sản phẩm, size, topping và số lượng trước voucher. Không đổi cách tính voucher, tier discount hoặc Hạt Mộc.
- Phí, subtotal, discount và tổng tiền được lưu vào snapshot đơn. Đọc đơn cũ và retry đơn đã tạo không tính lại theo cấu hình hiện tại.

## Hợp đồng Client: xác nhận phí và tổng tiền

Body JSON của preview/create không thay đổi. `POST /api/orders/preview` trả `shippingFee`, `totalAmount` cùng breakdown hiện có. Validation fulfillment, địa chỉ, bàn, voucher và yêu cầu `Idempotency-Key` cho extended checkout vẫn giữ nguyên; thiếu key ở request có extended options trả 400 trước bước xác nhận báo giá.

Khi khách xác nhận, gửi lại đúng hai số đã hiển thị qua header cho `POST /api/orders`:

```http
Authorization: Bearer <access-token>
Idempotency-Key: <unique-checkout-key>
X-Confirmed-Shipping-Fee: 15000.00
X-Confirmed-Total-Amount: 45000.00
Content-Type: application/json
```

Đơn vị VND; dùng số thập phân không có dấu phân nhóm, ký hiệu tiền tệ hoặc dấu phẩy thập phân. Backend tự tính lại giá, chỉ dùng hai header để so sánh; không dùng giá Client làm giá lưu đơn. So sánh theo giá trị số (`15000` bằng `15000.00`). Giá âm/sai định dạng trả 400.

| Kết quả | HTTP/code | Hành động Client |
|---|---|---|
| Thiếu một hoặc cả hai header | 409 / `QUOTE_CONFIRMATION_REQUIRED` | Hiển thị báo giá trong `quote`, chờ khách xác nhận |
| Phí hoặc tổng khác giá đã xác nhận | 409 / `QUOTE_CHANGED` | Thông báo giá đổi, thay breakdown hiển thị bằng `quote`, chờ xác nhận mới |
| Cả hai giá khớp | 201 | Lưu ID đơn và tiếp tục luồng hiện tại |

Ví dụ 409 (các trường của envelope lỗi cũ vẫn có, thêm `code` và `quote`):

```json
{
  "timestamp": "2026-12-25T23:00:00",
  "status": 409,
  "error": "Conflict",
  "message": "The price has changed; confirm the new quote before placing the order",
  "path": "/api/orders",
  "code": "QUOTE_CHANGED",
  "quote": {
    "items": [],
    "subtotal": 30000.00,
    "shippingFee": 20000.00,
    "discountAmount": 0.00,
    "tierDiscount": 0.00,
    "totalAmount": 50000.00,
    "fulfillment": "DELIVERY",
    "paymentMethod": "CASH",
    "paymentStatus": "UNPAID",
    "userVoucherId": null,
    "voucherCode": null,
    "voucherTitle": null,
    "voucherType": null
  }
}
```

`items` được rút gọn trong ví dụ; phản hồi thực trả đầy đủ breakdown như preview. Lỗi xác nhận giá không tạo đơn/history/notification, không dùng voucher, không chiếm bàn hoặc đổi Hạt Mộc.

Client giữ nguyên body và idempotency key khi gửi lại hai header sau khi khách xác nhận giá mới. Không tự động chấp nhận giá mới hoặc retry 409 trong nền. Nếu giá lại đổi, Backend tiếp tục trả 409. Nếu khách sửa giỏ hàng/fulfillment/voucher thì gọi preview lại và dùng key mới. Các lỗi voucher không còn hợp lệ, sản phẩm hết bán, địa chỉ/bàn không hợp lệ vẫn theo hợp đồng lỗi hiện có; không phải mọi 409 đều có `quote`.

Retry sau khi đơn đã tạo thành công với cùng user/key/body trả lại snapshot đơn cũ, kể cả header cũ hoặc thiếu header; không tạo thêm đơn. Header xác nhận không nằm trong fingerprint của body, nên fingerprint lịch sử được giữ nguyên. Cùng key nhưng body khác vẫn trả 409 lỗi idempotency. Client nên luôn gửi key; cơ chế legacy không có key vẫn tồn tại và không bảo vệ khỏi tạo trùng khi retry mạng.

## Reorder và tương thích

`POST /api/orders/my/{id}/reorder` cũng nhận hai header trên. Lần gọi có idempotency key nhưng chưa có hai header xác nhận trả 409 `QUOTE_CONFIRMATION_REQUIRED` kèm báo giá hiện tại cho các lựa chọn hợp lệ của đơn cũ. Hiển thị báo giá, chờ xác nhận rồi gửi lại cùng route/key với hai header. Reorder không mặc nhiên chấp nhận giá của đơn cũ.

**Thay đổi không tương thích về hành vi:** mọi lần tạo đơn mới, gồm legacy chỉ có `items`, PICKUP, DINE_IN và reorder, đều cần xác nhận giá. Client chưa gửi hai header sẽ nhận 409 thay vì 201. Cần tích hợp và phối hợp phát hành Client trước khi triển khai Backend này. Không có chế độ bỏ qua kiểm tra cho Client cũ. Admin không cần đổi cấu trúc payload, nhưng nên hiển thị validation 400 và dùng GET/PUT toàn bộ như trên. Web Client nếu có proxy/CORS riêng cần cho phép chuyển tiếp hai header mới.

Đây là xác nhận số tiền khách đã thấy, không phải token giữ giá hay bằng chứng UI đã hỏi khách. Backend kiểm tra phí và tổng tiền tại lần tính giá trong transaction tạo đơn. Thay đổi thành phần nhưng bù trừ để cả phí và tổng không đổi không yêu cầu xác nhận lại. Không có migration hoặc bảng lưu quote mới.

## Kiểm tra production chỉ đọc

Ngày 25/12/2026, `railway status` xác nhận project CoffeeShopApp / environment production / service backend online. GET HTTPS công khai `/api/app-config` trả HTTP 200 với `id=1`, `shippingFee=15000.00`, `freeShippingThreshold=99000.00`.

**Giới hạn xác minh:** chưa đọc trực tiếp DB, chưa gọi GET quản trị bằng JWT Admin, chưa xác minh `ORDER_SHIPPING_FEE`/`ORDER_FREE_SHIPPING_THRESHOLD` mà phiên bản OrderService đang chạy sử dụng. API công khai hiện có fallback, nên phản hồi này không chứng minh bản ghi DB đã tồn tại và không chứng minh phí checkout production. Không gửi preview/create/PUT trên production, không sửa biến môi trường hoặc dữ liệu. Giá trị 0 nếu được cấu hình là hợp lệ, không coi đó là lỗi.

## Kiểm thử và file thay đổi

Đã chạy `clean test` cho toàn bộ Backend bằng **Eclipse Temurin 17.0.21.1+2**, Maven 3.10.0. Kết quả lúc 23:52 ngày 25/12/2026 (UTC+7): **BUILD SUCCESS; 167 test được ghi nhận, 153 đạt, 0 failures, 0 errors, 14 skipped**. Thời gian 1 phút 12 giây. `ShippingConfigIntegrationTest`: **24/24 đạt**; `Stage6VoucherIntegrationTest`: **14/14 đạt**, gồm ca báo giá đổi không dùng voucher/đổi Hạt Mộc.

14 test bị bỏ qua nằm trong `Stage8SecurityIntegrationTest`: các test OTP concurrency, rollback và khóa/claim đặc thù MySQL có sẵn chủ động yêu cầu MySQL 8. Lần chạy này dùng H2 trong bộ nhớ, chưa xác minh các tình huống đó trên MySQL 8. Không bật profile `mysql-local`, không kết nối DB production và không chạy migration. Các test email dùng cấu hình test/mocks; test có tên/profile `prod` vẫn ghi đè datasource sang H2.

Lệnh tái lập trong `backend/`, với `JAVA_HOME` trỏ tới JDK 17:

```powershell
mvn -o "-Dmaven.repo.local=$env:TEMP\CoffeeShopApp-maven-repository" clean test
```

Maven chạy trực tiếp từ bản đã có tại máy; JDK 17 được tải vào thư mục tạm, không đổi Java/PATH hệ thống. Dependency thiếu được tải trước lần chạy cuối; `-o` dùng cache đã chuẩn bị. Báo cáo sinh ra ở `backend/target/surefire-reports/`, log tại `backend/target/shipping-full-test.log` (đều là artifact local bị Git ignore). `git diff --check` không phát hiện lỗi whitespace.

| Nhóm kiểm thử | Bằng chứng |
|---|---|
| DELIVERY dưới/bằng/trên ngưỡng; PICKUP, DINE_IN | Preview và create cho cùng phí/tổng; mặc định không tạo bản ghi config |
| Cấu hình hiệu lực | Phí 0, ngưỡng 0, cả hai 0; null fallback; env cũ không ghi đè |
| Cấu hình âm và phân quyền | PUT 400 không ghi đè dữ liệu đã lưu; dữ liệu âm tồn tại trả 409; GET/PUT 401/403 cho anonymous/USER, ADMIN được phép |
| Hiệu lực ngay và lịch sử | PUT rồi preview/create trong request mới thấy phí mới; GET đơn cũ và idempotent replay giữ phí/tổng cũ |
| Xác nhận báo giá | Phí đổi, ngưỡng đổi, chỉ tổng đổi, phí đổi nhưng tổng không đổi, giá đổi tiếp sau 409, thiếu/một header, header âm/sai định dạng |
| Rollback và retry | Không thêm đơn/history hoặc chiếm bàn khi thiếu xác nhận; không dùng voucher/đổi Hạt Mộc khi báo giá đổi; xác nhận lại cùng key thành công |
| Reorder và hồi quy | Reorder cần giá mới; các test size/topping/voucher/loyalty hiện có vẫn đạt |

Tổng cộng **19 file Backend** thay đổi (13 sửa, 5 mới, 1 xóa), gồm:

- Cấu hình: `AppConfig`, `AppConfigController`, `AppConfigService` mới, `application.properties`; bỏ `OrderPricingProperties`.
- Checkout: `OrderService`, `OrderController`, `GlobalExceptionHandler`, `OrderQuoteException` và `OrderQuoteErrorResponse` mới.
- Test: `ShippingConfigIntegrationTest` mới; cập nhật `OrderCheckoutIntegrationTest`, `Stage4IntegrationTest`, `Stage5LoyaltyIntegrationTest`, `Stage6VoucherIntegrationTest` để gửi giá xác nhận và kiểm tra voucher rollback.
- Tài liệu: file này, `MOC_MIEN_API_CLIENT.md`, `MOC_MIEN_API_ADMIN.md`, `MOC_MIEN_CLIENT_ADMIN_HANDOVER.md`.
