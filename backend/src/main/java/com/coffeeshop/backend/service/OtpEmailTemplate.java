package com.coffeeshop.backend.service;

public final class OtpEmailTemplate {
    private OtpEmailTemplate() {
    }

    public static String html(String heading, String description, String otp, int expirationMinutes) {
        return """
                <!doctype html>
                <html><body style="margin:0;background:#f5f1e8;font-family:Arial,sans-serif;color:#26352b">
                  <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" style="background:#f5f1e8;padding:32px 12px">
                    <tr><td align="center">
                      <table role="presentation" width="600" cellspacing="0" cellpadding="0" style="max-width:600px;background:#fffdf7;border-radius:16px;overflow:hidden;border:1px solid #dce5d3">
                        <tr><td style="background:#28543b;padding:24px;text-align:center;color:#fffdf7;font-size:22px;font-weight:bold">Mộc Miên Coffee</td></tr>
                        <tr><td style="padding:32px">
                          <h1 style="margin:0 0 12px;font-size:24px;color:#28543b">%s</h1>
                          <p style="line-height:1.6">%s</p>
                          <div style="margin:28px 0;padding:20px;background:#eef4e8;border:2px dashed #79a56b;border-radius:12px;text-align:center">
                            <div style="font-size:38px;font-weight:bold;letter-spacing:10px;color:#28543b">%s</div>
                          </div>
                          <p style="line-height:1.6">Mã OTP có hiệu lực trong <strong>%d phút</strong>. Không chia sẻ mã này với bất kỳ ai.</p>
                          <p style="color:#6b746c;font-size:13px">Nếu bạn không thực hiện yêu cầu này, vui lòng bỏ qua email.</p>
                        </td></tr>
                      </table>
                    </td></tr>
                  </table>
                </body></html>
                """.formatted(heading, description, otp, expirationMinutes);
    }
}
