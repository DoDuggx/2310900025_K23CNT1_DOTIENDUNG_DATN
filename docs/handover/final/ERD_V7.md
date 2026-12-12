# ERD NovaMart V7

```mermaid
erDiagram
    users |o--o{ orders : dat
    users ||--o| carts : co
    users |o--o{ ai_consultations : thamchieu
    categories ||--o{ products : phanloai
    carts ||--o{ cart_items : gom
    products ||--o{ cart_items : duocchon
    orders ||--o{ order_items : gom
    products ||--o{ order_items : thamchieu
    orders ||--o{ payments : thanhtoan
    products ||--o{ product_compatibility : thietbi
    products ||--o{ product_compatibility : phukien
    orders {
        bigint id PK
        bigint user_id FK
        varchar payment_method
        bigint total_amount
        varchar status
    }
    payments {
        bigint id PK
        bigint order_id FK
        varchar provider
        varchar transaction_ref
        bigint amount
        varchar status
        bigint sepay_transaction_id UK
    }
    product_compatibility {
        bigint device_product_id PK,FK
        bigint accessory_product_id PK,FK
        varchar compatibility_status
        json evidence
    }
```

**V7** mở rộng CHECK `ck_orders_method` để nhận `SEPAY_TEST` và giữ các giá trị lịch sử trong dữ liệu. API tạo đơn mới chỉ nhận `COD` và `SEPAY_TEST`. Bảng `payments` thêm `sepay_transaction_id BIGINT NULL` với UNIQUE `uq_payments_sepay_transaction`. Mã thanh toán thuộc khóa ghép UNIQUE `(provider, transaction_ref)`. Kiểu dữ liệu, cột nullable và tên ràng buộc được ghi đầy đủ trong [Data Dictionary](DATA_DICTIONARY_V7.md).

Có **10 bảng nghiệp vụ**, **83 cột**, **10 PK, 11 FK, 11 UNIQUE và 20 CHECK**. `flyway_schema_history` là bảng kỹ thuật riêng có 10 cột và một PK. V7 giữ nguyên quan hệ của ERD nền V5. Với `orders.user_id` và `ai_consultations.user_id`, khóa ngoại nullable hỗ trợ `ON DELETE SET NULL`. Đơn hợp lệ do API tạo có ít nhất một dòng hàng.
