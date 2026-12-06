# Giai đoạn 2 — Minh chứng MySQL và Flyway

Ngày 05/12/2026 theo giờ Việt Nam. Database local `novamart_db` dùng MySQL 8.0.43. Trước khi áp dụng V5, bản sao lưu ngoài Git root có 137 file nguồn đã so SHA-256 cùng dump của `categories`, `products` và `flyway_schema_history`. SHA-256 của `catalog-prephase2.sql` là `26E6672FAAA5F915EBE6EA266D9B1B52161B64EC8DC993A3F5F719F8D7F0F43C`.

## Kiểm chứng khôi phục và áp dụng

1. Khôi phục dump catalog vào `novamart_restore_phase2` trên một tiến trình MySQL 8.0.43 riêng. `CHECKSUM TABLE` của cả ba bảng khớp kết quả chụp trước thay đổi. Chi tiết ở `RESTORE_VERIFY.txt` trong bản sao lưu.
2. Chạy Flyway trên schema sạch `novamart_test`. Bài `DB-01` xác nhận đúng V5, hai khóa ngoại về `products`, bảy quan hệ, metadata nguồn và thông số cũ lẫn khóa JSON mới.
3. Áp dụng riêng V5 vào `novamart_db` với profile kiểm tra không bật bộ khởi tạo tài khoản demo. Flyway xác nhận database trước đó ở V4 và áp dụng thành công một migration. Checksum V5 là `-1681989723`.
4. Đối chiếu trước và sau V5. Bản ghi lịch sử V1–V4 giống nhau. `CHECKSUM TABLE` giữ nguyên cho `users`, `orders`, `payments`, `order_items`, `carts`, `cart_items` và `ai_consultations`. Có 47 sản phẩm, 12 danh mục, 22 tài khoản, 14 đơn, 17 giao dịch thanh toán và 0 lượt ghi lịch sử AI. ID, SKU, tên, danh mục, giá và tồn của 16 sản phẩm active giữ nguyên.

| SKU | Khóa JSON được thêm |
|---|---|
| `APL-MBP14-M4P` | Bluetooth, Cổng kết nối, Hệ điều hành |
| `APL-IP16PM-256` | Bluetooth, Cổng kết nối, Hệ điều hành |
| `DEL-U2723QE` | Tần số quét |
| `KEY-Q1MAX` | Bluetooth |

## Truy vấn kiểm chứng

```sql
START TRANSACTION READ ONLY;
SELECT version, checksum, success
FROM flyway_schema_history
ORDER BY installed_rank;

SELECT d.sku AS device_sku, a.sku AS accessory_sku,
       c.compatibility_status, c.conditions, JSON_LENGTH(c.evidence) AS sources
FROM product_compatibility c
JOIN products d ON d.id = c.device_product_id
JOIN products a ON a.id = c.accessory_product_id
ORDER BY d.id, a.id;

SELECT id, sku, price, stock_qty, active, specs
FROM products
WHERE id IN (1, 2, 3, 4, 5, 6, 7, 8, 9, 10)
ORDER BY id;

CHECKSUM TABLE users, orders, payments, order_items, carts, cart_items, ai_consultations;
ROLLBACK;
```

Phiên smoke Gemini đọc schema chính qua kết nối chỉ đọc, với Flyway tắt cho riêng phiên kiểm thử. Dữ kiện đối chiếu trong minh chứng API chỉ gồm catalog và nguồn công khai.
