# Mộc Miên known limitations

- No production MySQL/Railway migrations or production validation performed.
- V1-V14 require disposable MySQL 8 validation.
- Firebase/FCM remains disabled.
- Real SMTP/SMS providers require credentials/provider integration.
- Refund is manual full-refund confirmation; no bank transfer or partial refund.
- Refund lifecycle and loyalty/voucher policy need further end-to-end validation.
- Stage 1-10 report APIs are partial; some date/store/product aggregates need reviewed SQL/indexing.
- OpenAPI/Postman output was not generated.
- Stage 8/9 incomplete security and trigger acceptance tests remain.
