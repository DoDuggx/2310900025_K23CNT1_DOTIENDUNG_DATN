# Data Dictionary NovaMart V7

Đối chiếu trực tiếp information_schema của novamart_db trên MySQL 8.0.43. File này chỉ chứa lược đồ và metadata.

| Bảng | Số cột | PK | FK | UNIQUE | CHECK |
|---|---:|---:|---:|---:|---:|
| ai_consultations | 6 | 1 | 1 | 0 | 0 |
| cart_items | 4 | 1 | 2 | 1 | 1 |
| carts | 3 | 1 | 1 | 1 | 0 |
| categories | 4 | 1 | 0 | 1 | 0 |
| flyway_schema_history | 10 | 1 | 0 | 0 | 0 |
| order_items | 7 | 1 | 2 | 1 | 1 |
| orders | 18 | 1 | 1 | 2 | 4 |
| payments | 9 | 1 | 1 | 2 | 2 |
| product_compatibility | 7 | 1 | 2 | 0 | 5 |
| products | 18 | 1 | 1 | 2 | 5 |
| users | 7 | 1 | 0 | 1 | 2 |

Nghiệp vụ gồm **10 bảng, 83 cột, 10 PK, 11 FK, 11 UNIQUE, 20 CHECK**. Tính cả bảng kỹ thuật Flyway có **11 bảng, 93 cột, 11 PK, 11 FK, 11 UNIQUE, 20 CHECK**. UNIQUE đếm theo ràng buộc, gồm ràng buộc nhiều cột và không tính PK lần hai.

## ai_consultations

Bảng lưu tư vấn dự phòng. Luồng chat hiện tại dùng ngữ cảnh do client gửi.

| Cột | Kiểu MySQL | Cho phép NULL | Mặc định | Thuộc tính | Collation |
|---|---|---|---|---|---|
| id | bigint | NO | — | auto_increment | — |
| user_id | bigint | YES | — | — | — |
| question | text | NO | — | — | utf8mb4_0900_ai_ci |
| reply | text | NO | — | — | utf8mb4_0900_ai_ci |
| provider | varchar(32) | NO | — | — | utf8mb4_0900_ai_ci |
| created_at | timestamp(6) | NO | CURRENT_TIMESTAMP(6) | DEFAULT_GENERATED | — |

- FK `fk_ai_consultations_user` (user_id) → `users` (id), ON DELETE SET NULL, ON UPDATE NO ACTION.
- PRIMARY KEY `PRIMARY` (id).

## cart_items

Dòng sản phẩm và số lượng trong giỏ.

| Cột | Kiểu MySQL | Cho phép NULL | Mặc định | Thuộc tính | Collation |
|---|---|---|---|---|---|
| id | bigint | NO | — | auto_increment | — |
| cart_id | bigint | NO | — | — | — |
| product_id | bigint | NO | — | — | — |
| quantity | int | NO | — | — | — |

- CHECK `ck_cart_items_quantity` ``(`quantity` > 0)``.
- FK `fk_cart_items_cart` (cart_id) → `carts` (id), ON DELETE CASCADE, ON UPDATE NO ACTION.
- FK `fk_cart_items_product` (product_id) → `products` (id), ON DELETE NO ACTION, ON UPDATE NO ACTION.
- PRIMARY KEY `PRIMARY` (id).
- UNIQUE `uq_cart_items_product` (cart_id, product_id).

## carts

Giỏ theo tài khoản.

| Cột | Kiểu MySQL | Cho phép NULL | Mặc định | Thuộc tính | Collation |
|---|---|---|---|---|---|
| id | bigint | NO | — | auto_increment | — |
| user_id | bigint | NO | — | — | — |
| updated_at | timestamp(6) | NO | CURRENT_TIMESTAMP(6) | DEFAULT_GENERATED on update CURRENT_TIMESTAMP(6) | — |

- FK `fk_carts_user` (user_id) → `users` (id), ON DELETE CASCADE, ON UPDATE NO ACTION.
- PRIMARY KEY `PRIMARY` (id).
- UNIQUE `uq_carts_user` (user_id).

## categories

Danh mục catalog.

| Cột | Kiểu MySQL | Cho phép NULL | Mặc định | Thuộc tính | Collation |
|---|---|---|---|---|---|
| id | varchar(64) | NO | — | — | utf8mb4_0900_ai_ci |
| name | varchar(120) | NO | — | — | utf8mb4_0900_ai_ci |
| sort_order | int | NO | 0 | — | — |
| image | varchar(2048) | YES | — | — | utf8mb4_0900_ai_ci |

- PRIMARY KEY `PRIMARY` (id).
- UNIQUE `uq_categories_name` (name).

## flyway_schema_history

Sổ migration kỹ thuật.

| Cột | Kiểu MySQL | Cho phép NULL | Mặc định | Thuộc tính | Collation |
|---|---|---|---|---|---|
| installed_rank | int | NO | — | — | — |
| version | varchar(50) | YES | — | — | utf8mb4_0900_ai_ci |
| description | varchar(200) | NO | — | — | utf8mb4_0900_ai_ci |
| type | varchar(20) | NO | — | — | utf8mb4_0900_ai_ci |
| script | varchar(1000) | NO | — | — | utf8mb4_0900_ai_ci |
| checksum | int | YES | — | — | — |
| installed_by | varchar(100) | NO | — | — | utf8mb4_0900_ai_ci |
| installed_on | timestamp | NO | CURRENT_TIMESTAMP | DEFAULT_GENERATED | — |
| execution_time | int | NO | — | — | — |
| success | tinyint(1) | NO | — | — | — |

- PRIMARY KEY `PRIMARY` (installed_rank).

## order_items

Dòng đơn giữ thông tin sản phẩm và đơn giá tại lúc mua.

| Cột | Kiểu MySQL | Cho phép NULL | Mặc định | Thuộc tính | Collation |
|---|---|---|---|---|---|
| id | bigint | NO | — | auto_increment | — |
| order_id | bigint | NO | — | — | — |
| product_id | bigint | NO | — | — | — |
| product_name | varchar(200) | NO | — | — | utf8mb4_0900_ai_ci |
| product_sku | varchar(64) | NO | — | — | utf8mb4_0900_ai_ci |
| unit_price | bigint | NO | — | — | — |
| quantity | int | NO | — | — | — |

- CHECK `ck_order_items_quantity` ``((`quantity` > 0) and (`unit_price` >= 0))``.
- FK `fk_order_items_order` (order_id) → `orders` (id), ON DELETE NO ACTION, ON UPDATE NO ACTION.
- FK `fk_order_items_product` (product_id) → `products` (id), ON DELETE NO ACTION, ON UPDATE NO ACTION.
- PRIMARY KEY `PRIMARY` (id).
- UNIQUE `uq_order_items_product` (order_id, product_id).

## orders

Đơn hàng, người nhận, tổng tiền, phương thức và idempotency.

| Cột | Kiểu MySQL | Cho phép NULL | Mặc định | Thuộc tính | Collation |
|---|---|---|---|---|---|
| id | bigint | NO | — | auto_increment | — |
| user_id | bigint | YES | — | — | — |
| order_code | varchar(40) | NO | — | — | utf8mb4_0900_ai_ci |
| recipient_name | varchar(160) | NO | — | — | utf8mb4_0900_ai_ci |
| recipient_phone | varchar(24) | NO | — | — | utf8mb4_0900_ai_ci |
| recipient_email | varchar(254) | NO | — | — | utf8mb4_0900_ai_ci |
| shipping_address | varchar(500) | NO | — | — | utf8mb4_0900_ai_ci |
| note | varchar(1000) | YES | — | — | utf8mb4_0900_ai_ci |
| voucher_code | varchar(64) | YES | — | — | utf8mb4_0900_ai_ci |
| subtotal | bigint | NO | — | — | — |
| discount_amount | bigint | NO | 0 | — | — |
| shipping_fee | bigint | NO | 0 | — | — |
| total_amount | bigint | NO | — | — | — |
| payment_method | varchar(20) | NO | — | — | utf8mb4_0900_ai_ci |
| status | varchar(20) | NO | PENDING | — | utf8mb4_0900_ai_ci |
| created_at | timestamp(6) | NO | CURRENT_TIMESTAMP(6) | DEFAULT_GENERATED | — |
| idempotency_key | varchar(128) | YES | — | — | ascii_bin |
| request_hash | char(64) | YES | — | — | ascii_bin |

- CHECK `ck_orders_amount` ``((`subtotal` >= 0) and (`discount_amount` between 0 and `subtotal`) and (`shipping_fee` >= 0) and (`total_amount` = ((`subtotal` - `discount_amount`) + `shipping_fee`)))``.
- CHECK `ck_orders_idempotency_pair` ``((`idempotency_key` is null) = (`request_hash` is null))``.
- CHECK `ck_orders_method` ``(`payment_method` in (_utf8mb4\'COD\',_utf8mb4\'BANK_TRANSFER\',_utf8mb4\'VNPAY\',_utf8mb4\'SIMULATED\',_utf8mb4\'SEPAY_TEST\'))``.
- CHECK `ck_orders_status` ``(`status` in (_utf8mb4\'PENDING\',_utf8mb4\'CONFIRMED\',_utf8mb4\'SHIPPING\',_utf8mb4\'COMPLETED\',_utf8mb4\'CANCELLED\'))``.
- FK `fk_orders_user` (user_id) → `users` (id), ON DELETE SET NULL, ON UPDATE NO ACTION.
- PRIMARY KEY `PRIMARY` (id).
- UNIQUE `uq_orders_code` (order_code).
- UNIQUE `uq_orders_idempotency` (user_id, idempotency_key).

## payments

Các lượt thanh toán và ID giao dịch SePay.

| Cột | Kiểu MySQL | Cho phép NULL | Mặc định | Thuộc tính | Collation |
|---|---|---|---|---|---|
| id | bigint | NO | — | auto_increment | — |
| order_id | bigint | NO | — | — | — |
| provider | varchar(32) | NO | — | — | utf8mb4_0900_ai_ci |
| transaction_ref | varchar(100) | YES | — | — | utf8mb4_0900_ai_ci |
| amount | bigint | NO | — | — | — |
| status | varchar(20) | NO | PENDING | — | utf8mb4_0900_ai_ci |
| paid_at | timestamp(6) | YES | — | — | — |
| created_at | timestamp(6) | NO | CURRENT_TIMESTAMP(6) | DEFAULT_GENERATED | — |
| sepay_transaction_id | bigint | YES | — | — | — |

- CHECK `ck_payments_amount` ``(`amount` >= 0)``.
- CHECK `ck_payments_status` ``(`status` in (_utf8mb4\'PENDING\',_utf8mb4\'PAID\',_utf8mb4\'FAILED\',_utf8mb4\'EXPIRED\',_utf8mb4\'REFUNDED\'))``.
- FK `fk_payments_order` (order_id) → `orders` (id), ON DELETE NO ACTION, ON UPDATE NO ACTION.
- PRIMARY KEY `PRIMARY` (id).
- UNIQUE `uq_payments_provider_ref` (provider, transaction_ref).
- UNIQUE `uq_payments_sepay_transaction` (sepay_transaction_id).

## product_compatibility

Các cặp thiết bị/phụ kiện và nguồn chứng cứ.

| Cột | Kiểu MySQL | Cho phép NULL | Mặc định | Thuộc tính | Collation |
|---|---|---|---|---|---|
| device_product_id | bigint | NO | — | — | — |
| accessory_product_id | bigint | NO | — | — | — |
| accessory_kind | varchar(24) | NO | — | — | utf8mb4_0900_ai_ci |
| compatibility_status | varchar(16) | NO | — | — | utf8mb4_0900_ai_ci |
| reason | varchar(500) | NO | — | — | utf8mb4_0900_ai_ci |
| conditions | json | NO | — | — | — |
| evidence | json | NO | — | — | — |

- CHECK `ck_pc_conditions` ``((json_type(`conditions`) = _utf8mb4\'ARRAY\') and ((`compatibility_status` <> _utf8mb4\'conditional\') or (json_length(`conditions`) > 0)))``.
- CHECK `ck_pc_distinct_products` ``(`device_product_id` <> `accessory_product_id`)``.
- CHECK `ck_pc_evidence` ``((json_type(`evidence`) = _utf8mb4\'ARRAY\') and ((`compatibility_status` = _utf8mb4\'unknown\') or (json_length(`evidence`) > 0)))``.
- CHECK `ck_pc_kind` ``(`accessory_kind` in (_utf8mb4\'mouse\',_utf8mb4\'keyboard\',_utf8mb4\'monitor\',_utf8mb4\'headphones\',_utf8mb4\'watch\',_utf8mb4\'power\'))``.
- CHECK `ck_pc_status` ``(`compatibility_status` in (_utf8mb4\'compatible\',_utf8mb4\'conditional\',_utf8mb4\'incompatible\',_utf8mb4\'unknown\'))``.
- FK `fk_pc_accessory` (accessory_product_id) → `products` (id), ON DELETE CASCADE, ON UPDATE NO ACTION.
- FK `fk_pc_device` (device_product_id) → `products` (id), ON DELETE CASCADE, ON UPDATE NO ACTION.
- PRIMARY KEY `PRIMARY` (device_product_id, accessory_product_id).

## products

Catalog, tồn kho, giá và thông số.

| Cột | Kiểu MySQL | Cho phép NULL | Mặc định | Thuộc tính | Collation |
|---|---|---|---|---|---|
| id | bigint | NO | — | auto_increment | — |
| category_id | varchar(64) | NO | — | — | utf8mb4_0900_ai_ci |
| slug | varchar(160) | NO | — | — | utf8mb4_0900_ai_ci |
| name | varchar(200) | NO | — | — | utf8mb4_0900_ai_ci |
| sku | varchar(64) | NO | — | — | utf8mb4_0900_ai_ci |
| brand | varchar(100) | NO | — | — | utf8mb4_0900_ai_ci |
| price | bigint | NO | — | — | — |
| old_price | bigint | YES | — | — | — |
| stock_qty | int | NO | 0 | — | — |
| description | text | YES | — | — | utf8mb4_0900_ai_ci |
| image | varchar(2048) | YES | — | — | utf8mb4_0900_ai_ci |
| gallery | json | NO | — | — | — |
| specs | json | NO | — | — | — |
| rating | decimal(3,2) | NO | 0.00 | — | — |
| review_count | int | NO | 0 | — | — |
| badge | varchar(80) | YES | — | — | utf8mb4_0900_ai_ci |
| active | tinyint(1) | NO | 1 | — | — |
| created_at | timestamp(6) | NO | CURRENT_TIMESTAMP(6) | DEFAULT_GENERATED | — |

- CHECK `ck_products_gallery` ``(json_type(`gallery`) = _utf8mb4\'ARRAY\')``.
- CHECK `ck_products_price` ``((`price` between 0 and 9007199254740991) and ((`old_price` is null) or ((`old_price` > `price`) and (`old_price` <= 9007199254740991))))``.
- CHECK `ck_products_rating` ``((`rating` between 0 and 5) and (`review_count` >= 0))``.
- CHECK `ck_products_specs` ``(json_type(`specs`) = _utf8mb4\'OBJECT\')``.
- CHECK `ck_products_stock` ``(`stock_qty` >= 0)``.
- FK `fk_products_category` (category_id) → `categories` (id), ON DELETE NO ACTION, ON UPDATE NO ACTION.
- PRIMARY KEY `PRIMARY` (id).
- UNIQUE `uq_products_sku` (sku).
- UNIQUE `uq_products_slug` (slug).

## users

Tài khoản, vai trò, trạng thái và BCrypt.

| Cột | Kiểu MySQL | Cho phép NULL | Mặc định | Thuộc tính | Collation |
|---|---|---|---|---|---|
| id | bigint | NO | — | auto_increment | — |
| full_name | varchar(160) | NO | — | — | utf8mb4_0900_ai_ci |
| email | varchar(254) | NO | — | — | utf8mb4_0900_ai_ci |
| password_hash | varchar(255) | NO | — | — | utf8mb4_0900_ai_ci |
| role | varchar(16) | NO | CUSTOMER | — | utf8mb4_0900_ai_ci |
| enabled | tinyint(1) | NO | 1 | — | — |
| created_at | timestamp(6) | NO | CURRENT_TIMESTAMP(6) | DEFAULT_GENERATED | — |

- CHECK `ck_users_role` ``(`role` in (_utf8mb4\'CUSTOMER\',_utf8mb4\'ADMIN\'))``.
- CHECK `ck_users_role_canonical` ``((`role` collate utf8mb4_0900_as_cs) in (_utf8mb4\'CUSTOMER\',_utf8mb4\'ADMIN\'))``.
- PRIMARY KEY `PRIMARY` (id).
- UNIQUE `uq_users_email` (email).
