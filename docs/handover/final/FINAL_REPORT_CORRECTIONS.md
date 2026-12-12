# Đối chiếu báo cáo và slide với NovaMart V7

Bản đọc ngày 12/12/2026 của Word đã nộp và PowerPoint bảo vệ ghi nhận COD, SePay Test Mode và webhook. Các mục dưới đây giúp giải thích hoặc cập nhật bản lưu nếu giảng viên yêu cầu. Tệp Word, PDF, PL03, PL04 và PowerPoint gốc giữ nguyên.

| Vị trí đã đối chiếu | Cập nhật hoặc diễn giải |
|---|---|
| Word Hình 2.3, 2.6, 2.9 và Bảng 2.5 | Hình 2.6 dùng `POST /payments`, tạo phiên tại cổng và callback tổng quát. Đoạn giải thích sau hình đã phân biệt bản triển khai. Dùng sơ đồ V7 với `POST /api/v1/orders`, mã NOVA, VietQR, webhook HMAC qua CLI và đọc trạng thái. Checkout có COD và SePay Test Mode. |
| Word Hình 2.4, 2.7 | Hình 2.7 ghi `POST /ai/advice`. Endpoint thực là `POST /api/v1/ai/chat`. Bổ sung ngữ cảnh do frontend gửi, sàng lọc intent, xác minh kết quả theo MySQL và thao tác thêm vào giỏ do khách chủ động. |
| Word Hình 3.8 | Đây là sơ đồ lớp miền giản lược. Cột kiểu Decimal cho tiền cần đổi thành số nguyên VND khi mô tả triển khai. Bổ sung `SePayService`, lượt thanh toán và ID giao dịch SePay nullable, phân biệt trạng thái đơn và trạng thái lượt thanh toán. |
| Word Hình 3.9 và Bảng 3.11 | ERD đang ghi V1–V5. Số bảng nghiệp vụ 10 và 11 FK vẫn đúng. V7 có 83 cột nghiệp vụ, CHECK phương thức có `SEPAY_TEST`, một cột mới trong `payments` và UNIQUE của ID giao dịch SePay. `flyway_schema_history` là bảng kỹ thuật. |
| Word Bảng 4.5 và các ảnh thanh toán | Dùng đối chiếu đơn chính 16 kèm đơn QA 3 do sinh viên trực tiếp thử. Trình bày cập nhật `PAID` từ webhook thật Test Mode. “Chờ xác nhận” là trạng thái xử lý đơn sau khi trả tiền. |
| PowerPoint slide 3, 5, 6, 9 và 11 | Slide đã nêu COD, SePay Test Mode và Flyway V7. Nếu thay ERD nền ở slide 6, dùng bản V7. Giữ ghi chú hai trạng thái riêng ở slide nghiệm thu thanh toán. |

[ERD V7](ERD_V7.md) · [UML V7](UML_V7.md) · [Sơ đồ tuần tự hiện hành](ARCHITECTURE_V7.md) · [Kết quả nghiệm thu](FINAL_ACCEPTANCE.md)
