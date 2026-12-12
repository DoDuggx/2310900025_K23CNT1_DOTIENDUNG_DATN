# Kiến trúc SePay Test Mode

```mermaid
flowchart LR
    Team["Người thử nghiệm"] --> Store["React QA 5181"]
    Team --> SePay["SePay Test Mode · MB Bank giả lập"]
    Store -->|Đặt đơn và đọc trạng thái| Api["Spring Boot QA 8089"]
    Store -->|Ảnh QR từ mã và số tiền test| QR["Ảnh VietQR do SePay cung cấp"]
    SePay -->|SSE từ kết nối do CLI mở| CLI["SePay CLI · sandbox"]
    CLI -->|POST localhost · payload và chữ ký gốc| Api
    Api -->|Khóa đơn và cập nhật trong transaction| DB["MySQL QA 56519 · novamart_week8_sepay"]
```

```mermaid
sequenceDiagram
    participant U as CUSTOMER
    participant B as Backend QA
    participant M as MySQL QA
    participant C as SePay CLI
    U->>B: Tạo đơn SEPAY_TEST
    B->>M: Lưu đơn, giữ tồn kho, tạo mã NOVA duy nhất
    B-->>U: Trả thông tin chuyển khoản và hạn chờ
    C->>B: Forward webhook SePay Sandbox có chữ ký
    B->>B: Kiểm tra timestamp, HMAC và dữ liệu test
    B->>M: Khóa đơn, đối chiếu mã, số tiền, trạng thái và ID SePay
    M-->>B: Commit PAID đúng một lần
    B-->>C: HTTP 200, success true
    U->>B: Đọc trạng thái khi đang chờ
    B-->>U: Hiển thị đã thanh toán
```

- HMAC-SHA256 xác minh trên timestamp và byte gốc theo dạng `timestamp.raw_body`, so sánh constant-time. Kiểm tra timestamp trong ±5 phút, giới hạn body, từ chối trường JSON trùng. [Xác thực webhook](https://developer.sepay.vn/vi/sepay-webhooks/xac-thuc)
- Mã chuyển khoản tra đúng một lượt theo unique index `provider/transaction_ref`. Kiểm tra loại tiền vào, MB Bank, số tài khoản thử nghiệm, số tiền nguyên VND và lượt hiện hành. Unique index `payments.sepay_transaction_id` ngăn giao dịch dùng lại trên đơn khác. Phát lại đúng giao dịch hợp lệ trả thành công và giữ nguyên thời điểm ghi nhận.
- `V7__add_sepay_test_payment.sql` giữ ràng buộc phương thức cũ và bổ sung phương thức SePay, ID giao dịch duy nhất. Guard giới hạn áp dụng lên hai schema QA đã chỉ định trên loopback 56519. Dữ liệu V6 của VNPay nằm ở schema riêng.
- Webhook chỉ được forward về loopback. CLI dùng chính webhook Sandbox đã cấu hình và đi qua kết nối outbound. QR thử nghiệm dùng tài khoản giả lập đã xác minh. [SePay CLI listen](https://developer.sepay.vn/vi/agents/cli/webhook-listen) · [VietQR Test Mode](https://developer.sepay.vn/vi/tien-ich-khac/test-mode/mo-phong-tao-ma-vietqr)
