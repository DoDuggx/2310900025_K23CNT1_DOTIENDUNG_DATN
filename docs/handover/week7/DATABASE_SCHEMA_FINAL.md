# Lược đồ MySQL NovaMart đã xác minh

Ảnh chụp cấu trúc ngày 06/12/2026 trên MySQL 8.0.43, schema `novamart_db`, cổng 3306. Nguồn dùng `SHOW CREATE TABLE` và `INFORMATION_SCHEMA`. Có **10 bảng nghiệp vụ, 82 trường, 11 FK và 20 CHECK được thực thi**, cùng bảng metadata `flyway_schema_history`. Toàn bộ bảng dùng InnoDB và mặc định `utf8mb4_0900_ai_ci`. Chuỗi `varchar` / `char` tính theo ký tự. Với `tinyint(1)`, số 1 là dạng hiển thị kiểu Boolean, còn lưu trữ dùng 1 byte. `—` ở cột mặc định nghĩa là cột NOT NULL không khai báo mặc định.

Khóa và chỉ mục ghép áp dụng trên toàn bộ cặp hoặc bộ cột theo thứ tự liệt kê. MySQL cho phép nhiều giá trị NULL trong UNIQUE, áp dụng với `orders.idempotency_key`, `orders.user_id` và `payments.transaction_ref` khi các cột tương ứng rỗng.

[DDL chỉ có cấu trúc](NOVAMART_SCHEMA_ONLY.sql) · [Quan hệ và cardinality](DATABASE_RELATIONSHIPS.md) · [Cài đặt qua Flyway](SYSTEM_ENVIRONMENT_FINAL.md).

## `users`

Tài khoản, thông tin xác thực và quyền truy cập.

| Trường | Kiểu MySQL | Độ dài / độ chính xác | Null | Mặc định | Khóa | Ý nghĩa |
|---|---|---|---|---|---|---|
| `id` | `bigint` | 8 byte | NOT NULL | — | PK | Định danh tài khoản. `AUTO_INCREMENT` |
| `full_name` | `varchar(160)` | 160 ký tự | NOT NULL | — | — | Họ và tên |
| `email` | `varchar(254)` | 254 ký tự | NOT NULL | — | UQ `uq_users_email` | Email đăng nhập duy nhất |
| `password_hash` | `varchar(255)` | 255 ký tự | NOT NULL | — | — | Chuỗi băm BCrypt dùng xác thực |
| `role` | `varchar(16)` | 16 ký tự | NOT NULL | `CUSTOMER` | — | Vai trò CUSTOMER hoặc ADMIN |
| `enabled` | `tinyint(1)` | 1 byte | NOT NULL | `1` | — | Cờ tài khoản được phép đăng nhập |
| `created_at` | `timestamp(6)` | 6 chữ số phần giây | NOT NULL | `CURRENT_TIMESTAMP(6)` | — | Thời điểm tạo tài khoản |

Chỉ mục theo thứ tự cột. `PRIMARY(id)` (PK), `uq_users_email(email)` (UNIQUE).

CHECK đang được thực thi.

- `ck_users_role` kiểm tra ``(`role` in ('CUSTOMER','ADMIN'))``.
- `ck_users_role_canonical` kiểm tra ``((`role` collate utf8mb4_0900_as_cs) in ('CUSTOMER','ADMIN'))``.

## `categories`

Danh mục catalog và thứ tự hiển thị.

| Trường | Kiểu MySQL | Độ dài / độ chính xác | Null | Mặc định | Khóa | Ý nghĩa |
|---|---|---|---|---|---|---|
| `id` | `varchar(64)` | 64 ký tự | NOT NULL | — | PK | Mã danh mục dùng trong catalog |
| `name` | `varchar(120)` | 120 ký tự | NOT NULL | — | UQ `uq_categories_name` | Tên hiển thị duy nhất |
| `sort_order` | `int` | 4 byte | NOT NULL | `0` | — | Thứ tự hiển thị |
| `image` | `varchar(2048)` | 2048 ký tự | NULL | `NULL` | — | URL ảnh danh mục |

Chỉ mục theo thứ tự cột. `PRIMARY(id)` (PK), `uq_categories_name(name)` (UNIQUE).

Các ràng buộc của bảng gồm khóa và kiểu dữ liệu như trên.

## `products`

SKU, giá, tồn kho, ảnh và thông số catalog.

| Trường | Kiểu MySQL | Độ dài / độ chính xác | Null | Mặc định | Khóa | Ý nghĩa |
|---|---|---|---|---|---|---|
| `id` | `bigint` | 8 byte | NOT NULL | — | PK | Định danh sản phẩm. `AUTO_INCREMENT` |
| `category_id` | `varchar(64)` | 64 ký tự | NOT NULL | — | FK → `categories.id` | Danh mục của sản phẩm |
| `slug` | `varchar(160)` | 160 ký tự | NOT NULL | — | UQ `uq_products_slug` | Định danh đường dẫn chi tiết |
| `name` | `varchar(200)` | 200 ký tự | NOT NULL | — | — | Tên thương mại |
| `sku` | `varchar(64)` | 64 ký tự | NOT NULL | — | UQ `uq_products_sku` | Mã hàng duy nhất, phân biệt biến thể |
| `brand` | `varchar(100)` | 100 ký tự | NOT NULL | — | — | Tên thương hiệu lưu trực tiếp |
| `price` | `bigint` | 8 byte | NOT NULL | — | — | Giá hiện hành theo VND |
| `old_price` | `bigint` | 8 byte | NULL | `NULL` | — | Giá cũ cao hơn giá hiện hành, nếu có |
| `stock_qty` | `int` | 4 byte | NOT NULL | `0` | — | Số lượng tồn kho |
| `description` | `text` | Tối đa 65.535 byte | NULL | `NULL` | — | Mô tả sản phẩm |
| `image` | `varchar(2048)` | 2048 ký tự | NULL | `NULL` | — | URL ảnh chính |
| `gallery` | `json` | Biến thiên | NOT NULL | — | — | Mảng JSON ảnh bổ sung |
| `specs` | `json` | Biến thiên | NOT NULL | — | — | Đối tượng JSON thông số |
| `rating` | `decimal(3,2)` | 3 chữ số, 2 sau dấu thập phân | NOT NULL | `0.00` | — | Điểm đánh giá tổng hợp |
| `review_count` | `int` | 4 byte | NOT NULL | `0` | — | Số lượt đánh giá tổng hợp |
| `badge` | `varchar(80)` | 80 ký tự | NULL | `NULL` | — | Nhãn hiển thị tùy chọn |
| `active` | `tinyint(1)` | 1 byte | NOT NULL | `1` | — | Cờ đang bán |
| `created_at` | `timestamp(6)` | 6 chữ số phần giây | NOT NULL | `CURRENT_TIMESTAMP(6)` | — | Thời điểm tạo sản phẩm |

Chỉ mục theo thứ tự cột. `ix_products_brand_active(brand, active)`, `ix_products_category_active(category_id, active)`, `ix_products_price_active(price, active)`, `PRIMARY(id)` (PK), `uq_products_sku(sku)` (UNIQUE), `uq_products_slug(slug)` (UNIQUE).

CHECK đang được thực thi.

- `ck_products_gallery` kiểm tra ``(json_type(`gallery`) = 'ARRAY')``.
- `ck_products_price` kiểm tra ``((`price` between 0 and 9007199254740991) and ((`old_price` is null) or ((`old_price` > `price`) and (`old_price` <= 9007199254740991))))``.
- `ck_products_rating` kiểm tra ``((`rating` between 0 and 5) and (`review_count` >= 0))``.
- `ck_products_specs` kiểm tra ``(json_type(`specs`) = 'OBJECT')``.
- `ck_products_stock` kiểm tra ``(`stock_qty` >= 0)``.

## `carts`

Giỏ hàng được lưu theo tài khoản.

| Trường | Kiểu MySQL | Độ dài / độ chính xác | Null | Mặc định | Khóa | Ý nghĩa |
|---|---|---|---|---|---|---|
| `id` | `bigint` | 8 byte | NOT NULL | — | PK | Định danh giỏ. `AUTO_INCREMENT` |
| `user_id` | `bigint` | 8 byte | NOT NULL | — | UQ `uq_carts_user`, FK → `users.id` | Tài khoản sở hữu, tối đa một giỏ |
| `updated_at` | `timestamp(6)` | 6 chữ số phần giây | NOT NULL | `CURRENT_TIMESTAMP(6)` | — | Thời điểm cập nhật dòng giỏ. `ON UPDATE CURRENT_TIMESTAMP(6)` |

Chỉ mục theo thứ tự cột. `PRIMARY(id)` (PK), `uq_carts_user(user_id)` (UNIQUE).

Các ràng buộc của bảng gồm khóa và kiểu dữ liệu như trên.

## `cart_items`

Sản phẩm và số lượng trong mỗi giỏ.

| Trường | Kiểu MySQL | Độ dài / độ chính xác | Null | Mặc định | Khóa | Ý nghĩa |
|---|---|---|---|---|---|---|
| `id` | `bigint` | 8 byte | NOT NULL | — | PK | Định danh dòng giỏ. `AUTO_INCREMENT` |
| `cart_id` | `bigint` | 8 byte | NOT NULL | — | UQ `uq_cart_items_product`, FK → `carts.id` | Giỏ chứa dòng |
| `product_id` | `bigint` | 8 byte | NOT NULL | — | UQ `uq_cart_items_product`, FK → `products.id` | Sản phẩm được thêm |
| `quantity` | `int` | 4 byte | NOT NULL | — | — | Số lượng muốn mua, dương |

Chỉ mục theo thứ tự cột. `fk_cart_items_product(product_id)`, `PRIMARY(id)` (PK), `uq_cart_items_product(cart_id, product_id)` (UNIQUE).

CHECK đang được thực thi.

- `ck_cart_items_quantity` kiểm tra ``(`quantity` > 0)``.

## `orders`

Đơn hàng, người nhận, số tiền và chống gửi trùng.

| Trường | Kiểu MySQL | Độ dài / độ chính xác | Null | Mặc định | Khóa | Ý nghĩa |
|---|---|---|---|---|---|---|
| `id` | `bigint` | 8 byte | NOT NULL | — | PK | Định danh đơn. `AUTO_INCREMENT` |
| `user_id` | `bigint` | 8 byte | NULL | `NULL` | UQ `uq_orders_idempotency`, FK → `users.id` | Tài khoản đặt đơn, có thể rỗng khi tài khoản bị xóa |
| `order_code` | `varchar(40)` | 40 ký tự | NOT NULL | — | UQ `uq_orders_code` | Mã tra cứu duy nhất |
| `recipient_name` | `varchar(160)` | 160 ký tự | NOT NULL | — | — | Tên người nhận tại lúc đặt |
| `recipient_phone` | `varchar(24)` | 24 ký tự | NOT NULL | — | — | Số điện thoại người nhận |
| `recipient_email` | `varchar(254)` | 254 ký tự | NOT NULL | — | — | Email người nhận |
| `shipping_address` | `varchar(500)` | 500 ký tự | NOT NULL | — | — | Địa chỉ giao hàng |
| `note` | `varchar(1000)` | 1000 ký tự | NULL | `NULL` | — | Ghi chú giao hàng |
| `voucher_code` | `varchar(64)` | 64 ký tự | NULL | `NULL` | — | Mã voucher đã áp dụng nếu có, lưu trực tiếp |
| `subtotal` | `bigint` | 8 byte | NOT NULL | — | — | Tổng tiền hàng trước giảm |
| `discount_amount` | `bigint` | 8 byte | NOT NULL | `0` | — | Giá trị giảm theo VND |
| `shipping_fee` | `bigint` | 8 byte | NOT NULL | `0` | — | Phí giao hàng theo VND |
| `total_amount` | `bigint` | 8 byte | NOT NULL | — | — | Số tiền phải trả sau giảm và phí |
| `payment_method` | `varchar(20)` | 20 ký tự | NOT NULL | — | — | Phương thức thanh toán lưu trên đơn |
| `status` | `varchar(20)` | 20 ký tự | NOT NULL | `PENDING` | — | Trạng thái xử lý đơn |
| `created_at` | `timestamp(6)` | 6 chữ số phần giây | NOT NULL | `CURRENT_TIMESTAMP(6)` | — | Thời điểm tạo đơn |
| `idempotency_key` | `varchar(128)` | 128 ký tự | NULL | `NULL` | UQ `uq_orders_idempotency` | Khóa chống tạo trùng theo tài khoản, phân biệt hoa thường. `CHARACTER SET ascii COLLATE ascii_bin` |
| `request_hash` | `char(64)` | 64 ký tự | NULL | `NULL` | — | SHA-256 hex của payload chuẩn hóa dùng kiểm tra lặp. `CHARACTER SET ascii COLLATE ascii_bin` |

Chỉ mục theo thứ tự cột. `ix_orders_status_created(status, created_at, id)`, `ix_orders_user_created(user_id, created_at, id)`, `PRIMARY(id)` (PK), `uq_orders_code(order_code)` (UNIQUE), `uq_orders_idempotency(user_id, idempotency_key)` (UNIQUE).

CHECK đang được thực thi.

- `ck_orders_amount` kiểm tra ``((`subtotal` >= 0) and (`discount_amount` between 0 and `subtotal`) and (`shipping_fee` >= 0) and (`total_amount` = ((`subtotal` - `discount_amount`) + `shipping_fee`)))``.
- `ck_orders_idempotency_pair` kiểm tra ``((`idempotency_key` is null) = (`request_hash` is null))``.
- `ck_orders_method` kiểm tra ``(`payment_method` in ('COD','BANK_TRANSFER','VNPAY','SIMULATED'))``.
- `ck_orders_status` kiểm tra ``(`status` in ('PENDING','CONFIRMED','SHIPPING','COMPLETED','CANCELLED'))``.

## `order_items`

Các dòng hàng và thông tin sản phẩm chụp tại thời điểm đặt.

| Trường | Kiểu MySQL | Độ dài / độ chính xác | Null | Mặc định | Khóa | Ý nghĩa |
|---|---|---|---|---|---|---|
| `id` | `bigint` | 8 byte | NOT NULL | — | PK | Định danh dòng đơn. `AUTO_INCREMENT` |
| `order_id` | `bigint` | 8 byte | NOT NULL | — | UQ `uq_order_items_product`, FK → `orders.id` | Đơn chứa dòng |
| `product_id` | `bigint` | 8 byte | NOT NULL | — | UQ `uq_order_items_product`, FK → `products.id` | Tham chiếu SKU qua ID sản phẩm |
| `product_name` | `varchar(200)` | 200 ký tự | NOT NULL | — | — | Tên sản phẩm ghi tại lúc đặt |
| `product_sku` | `varchar(64)` | 64 ký tự | NOT NULL | — | — | SKU ghi tại lúc đặt |
| `unit_price` | `bigint` | 8 byte | NOT NULL | — | — | Đơn giá tại lúc đặt theo VND |
| `quantity` | `int` | 4 byte | NOT NULL | — | — | Số lượng đã đặt |

Chỉ mục theo thứ tự cột. `fk_order_items_product(product_id)`, `PRIMARY(id)` (PK), `uq_order_items_product(order_id, product_id)` (UNIQUE).

CHECK đang được thực thi.

- `ck_order_items_quantity` kiểm tra ``((`quantity` > 0) and (`unit_price` >= 0))``.

## `payments`

Các lượt ghi nhận thanh toán gắn với đơn.

| Trường | Kiểu MySQL | Độ dài / độ chính xác | Null | Mặc định | Khóa | Ý nghĩa |
|---|---|---|---|---|---|---|
| `id` | `bigint` | 8 byte | NOT NULL | — | PK | Định danh lượt thanh toán. `AUTO_INCREMENT` |
| `order_id` | `bigint` | 8 byte | NOT NULL | — | FK → `orders.id` | Đơn liên quan |
| `provider` | `varchar(32)` | 32 ký tự | NOT NULL | — | UQ `uq_payments_provider_ref` | Mã cơ chế thanh toán |
| `transaction_ref` | `varchar(100)` | 100 ký tự | NULL | `NULL` | UQ `uq_payments_provider_ref` | Mã tham chiếu giao dịch trong phạm vi provider |
| `amount` | `bigint` | 8 byte | NOT NULL | — | — | Số tiền một lượt thanh toán theo VND |
| `status` | `varchar(20)` | 20 ký tự | NOT NULL | `PENDING` | — | Trạng thái lượt thanh toán |
| `paid_at` | `timestamp(6)` | 6 chữ số phần giây | NULL | `NULL` | — | Thời điểm đánh dấu đã thanh toán, nếu có |
| `created_at` | `timestamp(6)` | 6 chữ số phần giây | NOT NULL | `CURRENT_TIMESTAMP(6)` | — | Thời điểm tạo lượt |

Chỉ mục theo thứ tự cột. `ix_payments_order_attempt(order_id, id)`, `PRIMARY(id)` (PK), `uq_payments_provider_ref(provider, transaction_ref)` (UNIQUE).

CHECK đang được thực thi.

- `ck_payments_amount` kiểm tra ``(`amount` >= 0)``.
- `ck_payments_status` kiểm tra ``(`status` in ('PENDING','PAID','FAILED','EXPIRED','REFUNDED'))``.

## `ai_consultations`

Cấu trúc dành cho ghi lịch sử tư vấn. Endpoint AI local hiện trả kết quả trực tiếp và không ghi vào bảng.

| Trường | Kiểu MySQL | Độ dài / độ chính xác | Null | Mặc định | Khóa | Ý nghĩa |
|---|---|---|---|---|---|---|
| `id` | `bigint` | 8 byte | NOT NULL | — | PK | Định danh lượt tư vấn dự kiến. `AUTO_INCREMENT` |
| `user_id` | `bigint` | 8 byte | NULL | `NULL` | FK → `users.id` | Tài khoản nếu được gắn với lượt tư vấn |
| `question` | `text` | Tối đa 65.535 byte | NOT NULL | — | — | Câu hỏi |
| `reply` | `text` | Tối đa 65.535 byte | NOT NULL | — | — | Nội dung trả lời |
| `provider` | `varchar(32)` | 32 ký tự | NOT NULL | — | — | Nguồn xử lý |
| `created_at` | `timestamp(6)` | 6 chữ số phần giây | NOT NULL | `CURRENT_TIMESTAMP(6)` | — | Thời điểm tạo dòng nếu có bộ ghi |

Chỉ mục theo thứ tự cột. `fk_ai_consultations_user(user_id)`, `PRIMARY(id)` (PK).

Các ràng buộc của bảng gồm khóa và kiểu dữ liệu như trên.

## `product_compatibility`

Cặp thiết bị và phụ kiện có trạng thái, điều kiện và nguồn kiểm chứng. Tạo ở V5.

| Trường | Kiểu MySQL | Độ dài / độ chính xác | Null | Mặc định | Khóa | Ý nghĩa |
|---|---|---|---|---|---|---|
| `device_product_id` | `bigint` | 8 byte | NOT NULL | — | PK, FK → `products.id` | ID sản phẩm ở vai trò thiết bị đích |
| `accessory_product_id` | `bigint` | 8 byte | NOT NULL | — | PK, FK → `products.id` | ID sản phẩm ở vai trò phụ kiện |
| `accessory_kind` | `varchar(24)` | 24 ký tự | NOT NULL | — | — | Nhóm phụ kiện áp dụng trong luật truy vấn |
| `compatibility_status` | `varchar(16)` | 16 ký tự | NOT NULL | — | — | Kết quả xác minh của đúng cặp |
| `reason` | `varchar(500)` | 500 ký tự | NOT NULL | — | — | Giải thích nghiệp vụ của quan hệ |
| `conditions` | `json` | Biến thiên | NOT NULL | — | — | Mảng JSON điều kiện sử dụng |
| `evidence` | `json` | Biến thiên | NOT NULL | — | — | Mảng JSON nguồn kỹ thuật có hãng, model, URL và ngày đối chiếu |

Chỉ mục theo thứ tự cột. `fk_pc_accessory(accessory_product_id)`, `PRIMARY(device_product_id, accessory_product_id)` (PK).

CHECK đang được thực thi.

- `ck_pc_conditions` kiểm tra ``((json_type(`conditions`) = 'ARRAY') and ((`compatibility_status` <> 'conditional') or (json_length(`conditions`) > 0)))``.
- `ck_pc_distinct_products` kiểm tra ``(`device_product_id` <> `accessory_product_id`)``.
- `ck_pc_evidence` kiểm tra ``((json_type(`evidence`) = 'ARRAY') and ((`compatibility_status` = 'unknown') or (json_length(`evidence`) > 0)))``.
- `ck_pc_kind` kiểm tra ``(`accessory_kind` in ('mouse','keyboard','monitor','headphones','watch','power'))``.
- `ck_pc_status` kiểm tra ``(`compatibility_status` in ('compatible','conditional','incompatible','unknown'))``.

## Đối chiếu Flyway

| Phiên bản | Nội dung | Checksum Flyway trong MySQL |
|---|---|---:|
| V1 | Tạo chín bảng trước phần tương thích | 1781322125 |
| V2 | Seed dev gồm catalog và tài khoản mẫu | 477299312 |
| V3 | Bổ sung kiểm tra vai trò phân biệt hoa thường | -612120233 |
| V4 | Bổ sung idempotency, `SIMULATED` và chỉ mục đơn/thanh toán | -1973118998 |
| V5 | Thêm bảng tương thích, mở rộng thông số và nạp quan hệ theo SKU | -1681989723 |

Cả năm bản ghi thành công. V2 ở `db/dev` và được nạp trong profile `dev`. Bản DDL xuất giữ khóa, mặc định, charset, chỉ mục và CHECK; bỏ giá trị bộ đếm tự tăng tại thời điểm chụp. Các tệp Flyway đính kèm là bản sao nguyên byte theo thư mục gốc.
