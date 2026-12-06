# Minh chứng MySQL – Giai đoạn 3

Truy vấn chỉ đọc trên MySQL80 `8.0.43`, schema `novamart_db`, cổng `3306`, ngày 29/11/2026. Hai đơn dưới đây được tạo trong phiên Chrome dùng để chụp ảnh 07–14. Các cột người nhận, tài khoản, mã chống gửi trùng và mã giao dịch nội bộ được bỏ khỏi kết quả.

```sql
SELECT version, success
FROM flyway_schema_history
WHERE version IS NOT NULL
ORDER BY installed_rank;

SELECT id, order_code, status, payment_method, subtotal,
       discount_amount, shipping_fee, total_amount
FROM orders
WHERE id IN (4, 5)
ORDER BY id;

SELECT order_id, provider, status, amount
FROM payments
WHERE order_id IN (4, 5)
ORDER BY order_id, id;

SELECT i.order_id, i.product_sku, i.quantity, p.stock_qty
FROM order_items i
JOIN products p ON p.id = i.product_id
WHERE i.order_id IN (4, 5)
ORDER BY i.order_id, i.id;
```

Flyway trả `success = 1` cho cả bốn phiên bản `1`, `2`, `3`, `4`.

| ID đơn | Mã đơn minh chứng | Trạng thái đơn | Phương thức | Tiền hàng | Giảm giá | Phí giao | Tổng tiền |
|---|---|---|---|---:|---:|---:|---:|
| 4 | `NM-C26E158FC22F485F9D2414798015A66F` | CONFIRMED | COD | 2.490.000 | 249.000 | 0 | 2.241.000 |
| 5 | `NM-15198284363E424BA1EFB62A13796572` | PENDING | SIMULATED | 2.990.000 | 149.500 | 0 | 2.840.500 |

| ID đơn | Nhà cung cấp | Trạng thái giao dịch | Số tiền |
|---|---|---|---:|
| 4 | COD | PENDING | 2.241.000 |
| 5 | SIMULATED | FAILED | 2.840.500 |
| 5 | SIMULATED | PAID | 2.840.500 |

| ID đơn | SKU | Số lượng đã đặt | Tồn kho tại thời điểm truy vấn |
|---|---|---:|---:|
| 4 | LOG-MXM3S | 1 | 30 |
| 5 | ANK-PRIME-27650 | 1 | 25 |

Đơn 5 có hai lượt mô phỏng và một dòng hàng số lượng 1. Kiểm thử tự động xác nhận thử lại thanh toán không trừ tồn lần nữa, và hủy đơn khôi phục tồn đúng một lần.
