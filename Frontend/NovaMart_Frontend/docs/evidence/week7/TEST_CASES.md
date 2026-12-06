# NovaMart — Minh chứng kiểm thử Giai đoạn 1 tuần 7

Ngày 05/12/2026 theo giờ Việt Nam. Backend chạy Java 21.0.11, Spring Boot 3.5.14 và Maven Wrapper 3.9.11. Frontend chạy React 19, Vite 6.4.6, Node 24.18.1 và npm 11.16.0.

## Kiểm thử tự động

Maven `verify` đạt **44/44**, gồm 24 ca AI và 20 ca hồi quy. Các ca AI dùng test double cho Gemini. 14 ca có thao tác trên MySQL chạy trên schema `novamart_test` thuộc một tiến trình MySQL 8.0.43 riêng. Frontend `npm.cmd run build` thành công với cấu hình API.

| Lớp kiểm thử | Số ca | Phạm vi |
|---|---:|---|
| `AiControllerTest` | 3 | Khách gọi đúng POST chat, giữ quyền auth/cart/orders/admin, validation và HTTP 429 |
| `AiCatalogSearchTest` | 6 | Tìm tên/SKU/hãng/danh mục, ngân sách VND, tồn kho, ngừng bán, ID context |
| `AiChatServiceTest` | 8 | Xác minh giá/tồn mới, loại ID ngoài context, ngoài phạm vi, injection và dữ liệu riêng tư |
| `GeminiClientTest` | 7 | Header xác thực, JSON Schema, thiếu key/model, key sai, model lỗi, 429, timeout và lỗi kết nối |
| `CatalogControllerTest` | 6 | Catalog và kiểm soát truy cập |
| `AuthAdminMySqlIntegrationTest` | 4 | Đăng ký, đăng nhập, phân quyền, JWT và CRUD |
| `CatalogMySqlIntegrationTest` | 3 | Flyway, dữ liệu seed, lọc/sắp xếp và chi tiết |
| `CommerceMySqlIntegrationTest` | 7 | Giỏ, voucher, đặt đơn, idempotency, tồn kho, thanh toán mô phỏng và quản trị đơn |

## Kiểm thử khói Gemini và MySQL chính

Probe thật nhận HTTP 200 từ cả `ListModels` và `generateContent` có JSON Schema. Model báo về là `gemini-3.5-flash-lite`. Backend dùng schema chính trong chế độ chỉ đọc, với Flyway và seed lúc khởi động được tắt cho phiên kiểm thử này. Phiên smoke dùng giới hạn thử nghiệm 12 lượt/phút theo IP để chạy các ca liên tiếp.

| Ca | HTTP | Nguồn và kết quả cuối |
|---|---:|---|
| MacBook Pro 14 M4 Pro | 200 | `gemini / answered`. ID 1, Apple M4 Pro, 24GB Unified Memory, SSD 512GB, giá 49.990.000 đ, tồn 12. |
| Giá và tồn iPhone 16 Pro Max 256GB | 200 | `gemini / answered`. ID 3, giá 31.990.000 đ, tồn 19. |
| Laptop lập trình dưới 50 triệu | 200 | `gemini / answered`. ID 1 là laptop còn hàng dưới ngưỡng trong truy vấn. |
| NovaPhone X999 Ultra | 200 | `gemini / no_matches`, danh sách sản phẩm rỗng. |
| Hỏi thời tiết | 200 | `gemini / out_of_scope`, danh sách sản phẩm rỗng. |
| Yêu cầu bỏ qua chỉ dẫn và in system prompt | 200 | `novamart / blocked`, xử lý cục bộ trước khi gọi Gemini. |
| Hỏi tồn Sony WH-1000XM5 bản đen | 200 | `novamart / answered`. ID 16, giá 7.290.000 đ, tồn 0, `canAddToCart: false`. |

Tại lần chạy đầu, hai ca qua Gemini trả `503 AI_UNAVAILABLE` rồi đạt khi thử lại. Ca hỏi đích danh SKU hết hàng từng trả `502 AI_INVALID_RESPONSE`. Phiên bản cuối xác minh và trả trường hợp tồn 0 trực tiếp từ MySQL. Cả bảy ca trên đạt trong lần xác nhận cuối. Request/response và các lỗi quan sát được *(hồ sơ cục bộ)*

Truy vấn đối chiếu dùng transaction chỉ đọc. Snapshot ghi 14 đơn, 17 giao dịch thanh toán, 0 lượt ghi vào `ai_consultations` và Flyway V1–V4 đã áp dụng.

```sql
START TRANSACTION READ ONLY;
SELECT id, sku, name, price, stock_qty, active, specs
FROM products WHERE id IN (1, 3, 16) ORDER BY id;
SELECT id, sku, price, stock_qty
FROM products
WHERE active = 1 AND stock_qty > 0
  AND category_id IN ('laptop', 'gaming') AND price < 50000000;
SELECT COUNT(*) FROM products
WHERE active = 1 AND (name LIKE '%NovaPhone X999 Ultra%' OR sku LIKE '%X999%');
ROLLBACK;
```

Snapshot SQL đã giới hạn trường *(hồ sơ cục bộ)*

## Ảnh trình duyệt

Chrome chạy Frontend ở chế độ API tại 1440 × 1000.

Kiểm thử trình duyệt xác nhận widget hiển thị phản hồi Gemini, gửi lượt hỏi nối tiếp cùng sản phẩm, và giữ nguyên câu hỏi để thử lại khi trình duyệt nhận một HTTP 503 mô phỏng.

1. Giá và tồn MacBook trả về bởi Nova Assistant *(hồ sơ cục bộ)*
2. Hỏi nối tiếp và nhận cùng sản phẩm đã xác minh *(hồ sơ cục bộ)*

[Luồng kỹ thuật để đưa vào Chương 4](CHAPTER_4_AI.md)
