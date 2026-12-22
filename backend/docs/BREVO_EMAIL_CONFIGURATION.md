# Cấu hình Brevo Transactional Email

Backend sử dụng Brevo REST API cho OTP khi `BREVO_ENABLED=true`. Khi cấu hình hợp lệ,
Brevo được ưu tiên; SMTP không được chọn đồng thời.

## Railway variables

| Variable | Bắt buộc | Mặc định | Ghi chú |
|---|---:|---|---|
| `BREVO_ENABLED` | Có với chế độ Brevo | `false` | Đặt `true` để bật |
| `BREVO_API_KEY` | Có | trống | API key Brevo, lưu trong Railway Variables |
| `BREVO_SENDER_EMAIL` | Có | trống | Email người gửi đã được xác minh trên Brevo |
| `BREVO_SENDER_NAME` | Không | `Mộc Miên Coffee` | Tên người gửi |
| `BREVO_TIMEOUT_SECONDS` | Không | `10` | Timeout gọi Brevo |
| `BREVO_API_URL` | Không | `https://api.brevo.com/v3/smtp/email` | Chỉ nên thay trong test/custom gateway |
| `OTP_EXPIRATION_MINUTES` | Không | `5` | Phải khớp với thời hạn OTP trong backend |
| `OTP_RESEND_COOLDOWN_SECONDS` | Không | `60` | Chống gửi lại OTP quá nhanh |

Các biến SMTP hiện có (`SMTP_ENABLED`, `SMTP_HOST`, ...) vẫn được giữ để tương thích.
Nếu Brevo bật nhưng thiếu API key hoặc sender email, Backend không fallback sang SMTP;
sender sẽ ở trạng thái unavailable thay vì gửi giả thành công.

## Chế độ sender

- Brevo bật + cấu hình đủ: Brevo.
- Brevo không bật + SMTP bật/cấu hình hợp lệ: SMTP.
- Không sender thật: trong profile không-prod có thể dùng mock nếu `EMAIL_SENDER=mock`;
- Profile `prod` không bao giờ dùng mock.
- Không cấu hình sender thật hoặc cấu hình không hợp lệ: DisabledEmailSender.

## Kiểm tra production

1. Cấu hình Railway variables, không commit secret.
2. Redeploy hoặc restart Backend.
3. Kiểm tra log startup và gọi luồng OTP thật với tài khoản kiểm thử được phép.
4. Không kiểm tra bằng production API key trong automated test.

Brevo `401/403` không được coi là gửi thành công. `429`, timeout và `5xx` cũng được trả
thành lỗi delivery thay vì success. Automated tests dùng HTTP mock/local server và không
gửi email thật.
