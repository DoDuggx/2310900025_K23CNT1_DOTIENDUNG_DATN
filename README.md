# NovaMart

Website kinh doanh thiết bị công nghệ với catalog MySQL, quản lý giỏ và đơn hàng, Nova Assistant dùng Gemini. Bản bảo vệ Tuần 8 hỗ trợ COD và chuyển khoản qua SePay VietQR Test Mode.

## Khởi động

Trên máy bảo vệ, mở shortcut **NovaMart - SePay Test Mode**. Script kiểm tra và dùng lại dịch vụ NovaMart, giữ Frontend **5173**, Backend **8080**, MySQL80 **3306**, đồng thời chuyển tiếp webhook SePay Sandbox về Backend 8080.

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\Start-SePayDemo.ps1
```

Mở `http://localhost:5173/san-pham`. Dùng `-CheckOnly` để kiểm tra xác thực CLI và webhook sandbox, hoặc `-NoBrowser` để chạy trong terminal. Nếu cài trên máy khác, chuẩn bị MySQL V7, cấu hình Windows DPAPI, JDK 21, Node.js và SePay CLI theo tài liệu. [Cài đặt máy mới và tài khoản mẫu](docs/handover/final/DEPLOYMENT_V7.md) · [Kịch bản bảo vệ](docs/handover/final/DEFENSE_DEMO.md)

## Cấu trúc

| Thư mục | Thành phần |
|---|---|
| `Frontend/NovaMart_Frontend/` | React 19, Vite 6.4.6, React Router, Zustand |
| `Backend/NovaMart_Backend/` | Java 21, Spring Boot 3.5.14, JWT/BCrypt, MySQL 8.0, Flyway |
| `Backend/NovaMart_Backend/src/main/resources/db/` | V1, V3–V5, V7 và seed V2 của profile `dev` |
| `docs/handover/final/` | Tài liệu V7, SQL, tập hợp kết quả nghiệm thu |
| `Frontend/NovaMart_Frontend/docs/evidence/` | Minh chứng nghiệm thu theo giai đoạn |
| `Start-SePayDemo.ps1` | Launcher Windows dành cho bản bảo vệ |

CUSTOMER duyệt sản phẩm, dùng giỏ, đặt đơn và theo dõi trạng thái. ADMIN quản lý catalog, tồn kho và xử lý đơn hàng. Nova Assistant dùng ngữ cảnh hội thoại, xác minh giá, tồn kho, thông số và tương thích từ MySQL. SePay Test Mode chỉ cập nhật `PAID` sau khi Backend xác minh webhook.

## Bàn giao V7

- [Lược đồ V7](docs/handover/final/SCHEMA_V7.sql), [seed an toàn](docs/handover/final/SEED_SAFE.sql), [Data Dictionary](docs/handover/final/DATA_DICTIONARY_V7.md) và [ERD](docs/handover/final/ERD_V7.md).
- [Kiến trúc và luồng thanh toán](docs/handover/final/ARCHITECTURE_V7.md), [UML](docs/handover/final/UML_V7.md), [29 endpoint REST](docs/handover/final/API_INVENTORY_V7.md) và [hợp đồng API](Frontend/NovaMart_Frontend/docs/API_CONTRACT.md).
- [Nghiệm thu và giới hạn](docs/handover/final/FINAL_ACCEPTANCE.md), [đối chiếu báo cáo và slide](docs/handover/final/FINAL_REPORT_CORRECTIONS.md), [checkpoint](docs/handover/final/PROMPT11_CHECKPOINT.md) và [phương án GitHub](docs/handover/final/GITHUB_PREP.md).
- [Chuyển đổi và rollback](docs/handover/week8/SEPAY_CUTOVER.md). Demo dùng SePay Test Mode. Tính khả dụng của Gemini phụ thuộc model, kết nối và quota.
