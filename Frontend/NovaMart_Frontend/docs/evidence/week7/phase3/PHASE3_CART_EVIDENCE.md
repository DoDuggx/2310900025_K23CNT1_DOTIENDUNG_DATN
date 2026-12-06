# Giai đoạn 3 — Thêm giỏ từ Nova và xác nhận MySQL

Browser dùng Spring Boot thật và schema riêng `novamart_phase3_ui` trên MySQL 8.0.43. CUSTOMER bấm đúng nút trong thẻ chat. Store gửi `POST /api/v1/cart/items` với `{productId, quantity: 1}`. Backend đọc giá từ MySQL. JWT và mật khẩu được giữ ngoài minh chứng.

| Điểm kiểm tra | `APL-MBP14-M4P` | `LOG-MXM3S` |
|---|---:|---:|
| Giỏ của CUSTOMER QA trước khi thêm | — | — |
| Sau khi thêm MacBook từ thẻ | 1 × 49.990.000 đ | — |
| Sau 7 lần bấm nhanh trong khi một POST chờ phản hồi | 2 × 49.990.000 đ | — |
| Sau khi thêm chuột từ thẻ phụ kiện | 2 × 49.990.000 đ | 1 × 2.490.000 đ |
| Sau khi Backend từ chối các lần thêm do hết hàng và ngừng bán | 2 × 49.990.000 đ | 1 × 2.490.000 đ |
| Ca giá thay đổi sau khi tư vấn | 3 × 49.991.000 đ | 1 × 2.490.000 đ |

Giá thử trên SKU MacBook sau đó được trả về 49.990.000 đ trong schema QA. Ca lỗi mạng và lỗi phiên giữ nguyên số lượng. Kiểm tra JWT ADMIN trả HTTP 403 và giỏ của tài khoản ADMIN vẫn rỗng.

```sql
SELECT p.sku, ci.quantity, p.price
FROM cart_items ci
JOIN carts c ON c.id = ci.cart_id
JOIN users u ON u.id = c.user_id
JOIN products p ON p.id = ci.product_id
WHERE u.email = :qa_customer_email
ORDER BY p.sku;
```

Truy vấn truy vết đúng dòng và số lượng đã ghi trong `cart_items`. Giá đi kèm lấy từ `products` ở thời điểm đọc. Các bảng nghiệp vụ, catalog và Flyway trong schema chính `novamart_db` được đối chiếu bằng `CHECKSUM TABLE` trước và sau quá trình QA. Toàn bộ 11 checksum trùng nhau.

Widget xác nhận thêm *(hồ sơ cục bộ)* · Hai dòng trong giỏ *(hồ sơ cục bộ)* · Các snapshot SQL có cấu trúc *(hồ sơ cục bộ)*.
