# Kiến trúc và các luồng NovaMart

```mermaid
flowchart LR
    U["CUSTOMER và ADMIN"] --> F["React + Vite · 5173"]
    F -->|REST và JWT| B["Spring Boot · 8080"]
    B -->|JDBC / JPA| M["MySQL 8 · 3306 · Flyway V7"]
    B -->|"Cấu trúc JSON và ứng viên catalog"| G["Gemini API"]
    S["SePay Test Mode"] -->|Sự kiện Sandbox| C["SePay CLI"]
    C -->|"Webhook ký HMAC qua loopback"| B
```

Backend giữ khóa Gemini, DB, JWT và Webhook Secret trong cấu hình cục bộ. Frontend hiển thị dữ liệu API thật với `VITE_DEMO_MODE=false`. Nhánh demo dữ liệu catalog là trạng thái phát triển và không tham gia nghiệm thu này.

## SePay VietQR Test Mode

```mermaid
sequenceDiagram
    participant F as React CUSTOMER
    participant B as Spring Boot
    participant D as MySQL V7
    participant S as SePay Sandbox
    participant C as SePay CLI
    F->>B: POST /api/v1/orders (SEPAY_TEST)
    B->>D: Khóa và tính lại giỏ hàng, lưu đơn và lượt PENDING
    F->>B: GET /api/v1/orders/{id}/sepay
    B-->>F: Mã NOVA 6 chữ số, thông tin Test Mode và số tiền
    Note over F,S: Dùng mô phỏng tiền vào trên SePay Sandbox
    S->>C: Giao sự kiện tiền vào
    C->>B: POST /api/v1/payments/sepay/webhook
    B->>B: HMAC-SHA256 trên timestamp và byte gốc, kiểm tra dữ liệu
    B->>D: Khóa đơn, đối chiếu lượt, ghi PAID và ID giao dịch một lần
    B-->>C: HTTP 200 khi xử lý hợp lệ
    F->>B: Đọc trạng thái theo chu kỳ
    B-->>F: Trạng thái đã thanh toán
```

Backend đối chiếu tài khoản thử nghiệm, ngân hàng, chiều tiền vào, mã lượt hiện hành, số tiền và hạn chờ. Webhook trùng khớp giữ nguyên trạng thái và thời điểm xác nhận. Lượt mới ở cùng đơn được cấp mã khi lượt chờ hết hạn. UI có đúng COD và SePay Test Mode. [Xác thực SePay](https://developer.sepay.vn/vi/sepay-webhooks/xac-thuc) · [SePay CLI Sandbox](https://developer.sepay.vn/vi/agents/cli/webhook-listen)

## Gemini AI Shopping Assistant

```mermaid
sequenceDiagram
    participant F as Widget Nova Assistant
    participant B as AiChatController và dịch vụ AI
    participant M as Catalog MySQL
    participant G as Gemini API
    F->>B: POST /api/v1/ai/chat với câu hỏi và ngữ cảnh giới hạn
    B->>B: Kiểm tra phạm vi, yêu cầu lộ bí mật, intent và hạn mức
    B->>M: Tìm SKU, ứng viên, giá, tồn kho và quan hệ phụ kiện
    alt Cần model và có ứng viên hoặc yêu cầu phân loại phù hợp
        B->>G: Câu hỏi và dữ kiện đã chọn, JSON schema
        G-->>B: Kết quả phân loại hoặc ưu tiên ứng viên
        B->>B: Xác minh mã, tương thích và dữ kiện trước khi dựng phản hồi
    else Quy tắc cục bộ xác định được kết quả
        B->>B: Trả trạng thái chờ làm rõ, không có mẫu phù hợp hoặc chặn
    end
    B-->>F: Câu trả lời, thẻ sản phẩm, bảng so sánh và ngữ cảnh
    F->>B: POST /api/v1/cart/items khi CUSTOMER bấm thêm
```

Dữ liệu giá, tồn kho và thông số hiển thị lấy từ catalog. Cặp phụ kiện có nguồn và điều kiện tương thích trong `product_compatibility`. `ai_consultations` tồn tại trong lược đồ. Widget gửi ngữ cảnh ngắn cho các lượt tiếp theo.
