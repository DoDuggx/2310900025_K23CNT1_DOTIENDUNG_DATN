# Hiệu đính kỹ thuật cho báo cáo tốt nghiệp

Nguồn ưu tiên là schema MySQL chính, migration V1–V5, mã local `vn.novamart` và hồ sơ nghiệm thu Giai đoạn 4. Tài liệu thiết kế Backend trên GitHub tại commit `833b174` là mốc đối chiếu cho các mô tả cũ. Bản Word hiện tại không nằm trong bộ nguồn được đọc, do đó các mục dưới đây là danh sách đối chiếu để sinh viên kiểm tra câu chữ trong báo cáo.

| Phần | Chi tiết cần chốt |
|---|---|
| Chương 3, phạm vi schema | 10 bảng nghiệp vụ và 1 bảng kỹ thuật Flyway. Trong 10 bảng có `product_compatibility` theo V5. Thiết kế GitHub cùng có 10 bảng nhưng có `vouchers`; bản local lưu `orders.voucher_code` và quy tắc ở `PricingService`. |
| Chương 3, cardinality | `users` có 0..1 giỏ vì `carts.user_id` UNIQUE. `orders.user_id` optional, FK xóa user đặt null. API đặt hàng hiện yêu cầu CUSTOMER. `product_compatibility` có hai FK phân vai về cùng bảng `products`, PK ghép và trạng thái/điều kiện/bằng chứng. |
| Chương 3, catalog | `products` có `brand`, `image`, `gallery` JSON mảng và `specs` JSON đối tượng. `slug` và `sku` UNIQUE. Các dòng lịch sử đơn lưu tên, SKU và giá tại lúc đặt. |
| Chương 3, đơn và thanh toán | Idempotency UNIQUE theo cặp `(user_id,idempotency_key)` và đi cùng `request_hash`. `orders.status` là trạng thái đơn. `payments.status` là trạng thái giao dịch, API suy ra `paymentStatus` từ lượt mới nhất hoặc mặc định. Route hiện có cho COD và `SIMULATED` trong dev. Liệt kê `BANK_TRANSFER` và `VNPAY` nếu mô tả miền CHECK của MySQL. |
| Chương 3, lịch sử AI | Bảng `ai_consultations` có `question`, `reply`, `provider`, `created_at`, FK user nullable. Luồng AI hiện tại không lưu lịch sử hội thoại vào đó. |
| Chương 4.1, môi trường | Package `vn.novamart`, Spring Boot 3.5.14, JDK 21, MySQL 8.0.43 và Flyway V1–V5. React 19, Vite 6.4.6, JWT và BCrypt. Backend thực tế xác thực lược đồ bằng Hibernate `validate`. |
| Chương 4.1, seed | V2 chạy với dev và có 12 danh mục, 16 SKU, 1 ADMIN cùng 11 CUSTOMER mẫu ban đầu tắt. Phân biệt số seed với snapshot 47 dòng sản phẩm, 16 đang bán, 15 đang bán còn hàng, 22 tài khoản và 7 cặp tương thích. |
| Chương 4.2, giao diện và giỏ | CUSTOMER đã đăng nhập đồng bộ giỏ MySQL. Widget dựng thẻ, bảng so sánh, điều kiện và nguồn phụ kiện. Thêm giỏ kích hoạt theo thao tác của khách, Backend kiểm quyền và tồn kho. |
| Chương 4.2, AI | `POST /api/v1/ai/chat`, Gemini `gemini-3.5-flash-lite` chọn ID/tiêu chí theo schema. Spring Boot tìm ứng viên, xác minh dữ liệu, dựng kết quả. Các ca chuyển thiết bị, chọn đúng SKU và hỏi RAM đã được hồi quy. |
| Chương 4.3, kết quả | 84 ca nghiệp vụ gồm 10 AUTH, 18 SHOP, 8 PAY, 48 AI. Maven 72/72 là một phép đếm riêng. Phân biệt lời gọi Gemini thật, test double và các lần lỗi trước sửa. 28 ảnh từ Chrome Giai đoạn 4. |
| Kết luận và PL04 | Ghi đúng phạm vi thanh toán mô phỏng, giới hạn grounded catalog, số cặp có chứng cứ và phạm vi kiểm thử prompt injection. Backend trên GitHub hiện là mốc khác với bản local nghiệm thu. |

Nếu báo cáo đang dùng các con số 10 danh mục, 14 sản phẩm, 11 tài khoản hoặc 2 voucher lấy từ thiết kế GitHub, cập nhật các số liệu ở bảng trên và ghi rõ loại chỉ số. Nếu ERD đang thể hiện bảng `vouchers` hoặc các bảng hãng, ảnh, thông số riêng, dùng danh sách vật lý và cardinality thực tế trong bộ bàn giao.

[Lược đồ đầy đủ](DATABASE_SCHEMA_FINAL.md) · [Mô tả các quan hệ](DATABASE_RELATIONSHIPS.md) · [Trạng thái và số liệu](FINAL_PROJECT_STATUS.md) · [Thiết kế GitHub cũ](https://github.com/DoDuggx/2310900025_K23CNT1_DOTIENDUNG_DATN/blob/833b174d6fec9242377d612e0b742e6c11756945/Backend/NovaMart_Backend/docs/DATABASE_SCHEMA.md).
