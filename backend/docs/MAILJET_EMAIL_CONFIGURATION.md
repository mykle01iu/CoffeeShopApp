# Cấu hình Mailjet Transactional Email

Backend hỗ trợ Mailjet Send API v3.1 qua `https://api.mailjet.com/v3.1/send`.

## Railway variables

| Variable | Bắt buộc | Mặc định | Ghi chú |
|---|---:|---|---|
| `MAILJET_ENABLED` | Có để bật | `false` | Đặt `true` để chọn Mailjet |
| `MAILJET_API_KEY` | Có | trống | Mailjet API Key |
| `MAILJET_SECRET_KEY` | Có | trống | Mailjet Secret Key |
| `MAILJET_SENDER_EMAIL` | Có | trống | Sender email đã Active trên Mailjet |
| `MAILJET_SENDER_NAME` | Không | `Mộc Miên Coffee` | Tên người gửi |
| `MAILJET_TIMEOUT_SECONDS` | Không | `10` | Timeout request |
| `MAILJET_API_URL` | Không | `https://api.mailjet.com/v3.1/send` | Chủ yếu dành cho test/custom gateway |

OTP expiry/resend variables hiện có:

- `OTP_EXPIRATION_MINUTES=5`
- `OTP_RESEND_COOLDOWN_SECONDS=60`

Không commit hoặc log API key/secret. Railway Variables là nơi lưu các secret.

## Provider selection

- Khi `MAILJET_ENABLED=true` và đủ API key, secret key, sender email: Mailjet được chọn.
- Khi Mailjet bật nhưng cấu hình chưa đầy đủ: không fallback sang Brevo/SMTP để tránh gửi nhầm/không rõ trạng thái.
- Khi Mailjet tắt: Brevo có thể được chọn nếu `BREVO_ENABLED=true` và cấu hình đủ.
- Khi Mailjet và Brevo đều tắt: SMTP được chọn nếu `SMTP_ENABLED=true` và cấu hình hợp lệ.
- Mock chỉ có ở profile không-prod.
- Profile `prod` không sử dụng MockEmailSender.

Backend không retry sang provider khác sau khi request provider hiện tại lỗi hoặc không xác định,
để tránh duplicate OTP.

## Xác nhận delivery

HTTP 2xx không đủ để coi gửi thành công. Mailjet response phải có `Messages` và mọi message
phải có `Status=success`. `401/403`, `429`, `5xx`, timeout, connection failure và response
message-level failure đều được trả thành lỗi delivery.

Automated tests dùng HTTP mock/local server. Không gửi email thật trong test.
