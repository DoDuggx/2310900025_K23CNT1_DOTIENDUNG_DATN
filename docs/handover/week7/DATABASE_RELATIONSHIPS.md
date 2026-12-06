# Quan hệ và cardinality của MySQL NovaMart

MySQL 8.0.43 xác nhận **11 khóa ngoại vật lý**. Bảng sau cho biết số con trên mỗi cha và số cha trên mỗi con. Mọi FK dùng `ON UPDATE NO ACTION`. Với InnoDB, `NO ACTION` được kiểm tra ngay khi ghi, tương đương `RESTRICT`.

| FK | Cột con → cột cha | Con trên mỗi cha | Cha trên mỗi con | ON DELETE | Ý nghĩa |
|---|---|---|---|---|---|
| `fk_products_category` | `products.category_id` → `categories.id` | 0..N | 1 | NO ACTION | Danh mục phân loại sản phẩm |
| `fk_carts_user` | `carts.user_id` → `users.id` | 0..1 | 1 | CASCADE | UNIQUE `user_id` bảo đảm tối đa một giỏ trên mỗi tài khoản |
| `fk_cart_items_cart` | `cart_items.cart_id` → `carts.id` | 0..N | 1 | CASCADE | Xóa giỏ xóa các dòng trong giỏ |
| `fk_cart_items_product` | `cart_items.product_id` → `products.id` | 0..N | 1 | NO ACTION | Sản phẩm ghép vào giỏ |
| `fk_orders_user` | `orders.user_id` → `users.id` | 0..N | 0..1 | SET NULL | Giữ bản ghi đơn khi tài khoản bị xóa |
| `fk_order_items_order` | `order_items.order_id` → `orders.id` | 0..N | 1 | NO ACTION | Chi tiết đơn. Backend yêu cầu ít nhất một dòng khi tạo. |
| `fk_order_items_product` | `order_items.product_id` → `products.id` | 0..N | 1 | NO ACTION | Giữ liên kết SKU trong lịch sử đơn |
| `fk_payments_order` | `payments.order_id` → `orders.id` | 0..N | 1 | NO ACTION | Đơn có thể có nhiều lượt thanh toán hoặc thử lại |
| `fk_ai_consultations_user` | `ai_consultations.user_id` → `users.id` | 0..N | 0..1 | SET NULL | Cấu trúc lưu lượt tư vấn nếu được dùng |
| `fk_pc_device` | `product_compatibility.device_product_id` → `products.id` | 0..N | 1 | CASCADE | Vai trò thiết bị được tư vấn |
| `fk_pc_accessory` | `product_compatibility.accessory_product_id` → `products.id` | 0..N | 1 | CASCADE | Vai trò phụ kiện có thể dùng với thiết bị |

## Ghi chú để cập nhật ERD

- Vẽ hai nhánh riêng từ `products` tới `product_compatibility`, gắn nhãn **thiết bị** và **phụ kiện**. Quan hệ tự tham chiếu N–N qua bảng nối có hướng theo cặp `(device_product_id, accessory_product_id)`. Cặp đảo chiều là một khóa khác. CHECK chặn thiết bị tự ghép với chính nó. PK ghép bảo đảm mỗi cặp có tối đa một dòng, với đúng một loại và một trạng thái hiện hành.
- `cart_items` nối N–N giữa giỏ và sản phẩm, `order_items` nối N–N giữa đơn và sản phẩm. Mỗi cặp được UNIQUE. `order_items` còn lưu tên, SKU và đơn giá lịch sử.
- `orders.user_id` nullable ở tầng vật lý để hỗ trợ `SET NULL`. API tạo đơn của bản hiện tại yêu cầu CUSTOMER có JWT. `orders.voucher_code` là thuộc tính văn bản, quy tắc voucher do `PricingService` áp dụng. Catalog lưu thương hiệu, ảnh và thông số tại `products`.
- Trạng thái thanh toán hiện tại được tính từ lượt mới nhất trong `payments`, với quy tắc mặc định của Backend khi chưa có giao dịch. `orders.status` là trạng thái đơn. ERD ghi `payments.status` ở bảng giao dịch.
- Ngừng bán sản phẩm trong quản trị đặt `active=false`. Ràng buộc CASCADE ở hai FK tương thích chỉ áp dụng khi hàng cha bị xóa vật lý và các FK khác cho phép.
- `ai_consultations` có trong schema với 0 bản ghi tại lúc đối chiếu. Kiến trúc AI hiện dùng ngữ cảnh do widget gửi và không ghi hội thoại vào bảng này.

[Lược đồ từng trường và CHECK](DATABASE_SCHEMA_FINAL.md) · [Thông tin sửa trong báo cáo](REPORT_CORRECTIONS.md).
