# Minh chứng MySQL

## CSDL chính

MySQL 8.0.43 tại cổng 3306, schema `novamart_db`. Chụp số liệu trước lần khởi động kiểm thử và sau khi khởi động bản cuối. Phép so sánh toàn bộ kết quả truy vấn trước/sau trùng tuyệt đối. Có 47 dòng sản phẩm, trong đó 16 đang bán và 15 đang bán có tồn dương. Có 12 danh mục, 7 quan hệ tương thích, 22 tài khoản, 14 đơn hàng, 17 bản ghi thanh toán, 0 lượt lưu tại `ai_consultations`, và 2 tài khoản demo đã bật sẵn. Các API catalog chính trả 16 sản phẩm đang bán và 12 danh mục.

| Bảng | CHECKSUM trước | CHECKSUM sau |
|---|---:|---:|
| `users` | 1945447865 | 1945447865 |
| `orders` | 3650832688 | 3650832688 |
| `order_items` | 2020111977 | 2020111977 |
| `payments` | 2621141196 | 2621141196 |
| `carts` | 2244745262 | 2244745262 |
| `cart_items` | 0 | 0 |
| `categories` | 4178975285 | 4178975285 |
| `products` | 1074750363 | 1074750363 |
| `ai_consultations` | 0 | 0 |
| `product_compatibility` | 2422880844 | 2422880844 |
| `flyway_schema_history` | 2799190161 | 2799190161 |

| Flyway | Checksum migration trước/sau | Thành công trước/sau |
|---|---:|---|
| V1 | 1781322125 | Có |
| V2 | 477299312 | Có |
| V3 | -612120233 | Có |
| V4 | -1973118998 | Có |
| V5 | -1681989723 | Có |

Flyway xác thực năm migration trên ứng dụng khởi động và trong `mvnw.cmd verify`. MySQL chính chỉ dùng cho đọc catalog, truy vấn kiểm chứng và chatbot tư vấn. Mọi ca ghi dùng tiến trình MySQL cô lập cổng 54690 trên ổ D với `novamart_test` cho Maven và `novamart_phase4_ui` cho browser/API. Các số liệu nghiệp vụ sau đây thuộc schema thử nghiệm.

## Đối chiếu thao tác QA

| Thao tác | Kết quả đối chiếu |
|---|---|
| Thêm từ Nova Assistant | `cart_items` ghi APL-MBP14-M4P × 1. Với bảy lần bấm nhanh khi API đang chờ, một POST thật nâng số lượng lên 2. Thêm phụ kiện ghi LOG-MXM3S × 1, giá 2.490.000 đ. |
| Sửa/xóa giỏ | API PUT và DELETE trả 200. SQL kiểm số lượng Logitech chuyển 1 → 2 → không còn dòng. JWT ADMIN nhận 403 và SQL cho thấy giỏ ADMIN không có dòng. |
| Nghiệp vụ checkout | Đơn QA ID 3 của phiên Chrome có `orders.status=PENDING`, `payment_method=SIMULATED`, tổng 2.241.000 đ sau NOVA10. |
| Mô phỏng thất bại và thử lại | Lượt đầu ghi `FAILED` 2.241.000 đ. Lượt sau ghi thêm `PAID` 2.241.000 đ. Trạng thái nghiệp vụ của đơn vẫn `PENDING`, còn `paymentStatus` qua API lấy trạng thái thanh toán gần nhất. |
| Số tiền và quyền sở hữu | Ca API gửi `totalAmount=1`, SQL xác nhận `payments.amount=orders.total_amount=2241000`. Token của CUSTOMER khác nhận 404 ở cả mở giao dịch và mô phỏng kết quả. |
| Chống thanh toán trùng | Sau khi PAID, gọi mở lại và gửi SUCCESS lần hai. SQL xác nhận chỉ có một dòng thanh toán trong ca API riêng. |
| Thay đổi trạng thái đơn và tồn | `CommerceMySqlIntegrationTest` kiểm tra cùng khóa idempotency, hai khách mua đồng thời, hủy/hoàn tồn một lần và luồng trạng thái ADMIN. |

Chứng cứ giá/tồn trên hệ thống chính trong Chrome gồm MacBook ID 1 giá 49.990.000 đ, tồn 12, RAM 24GB Unified Memory. Chrome so sánh giá từ MySQL của MacBook ID 1, ASUS ID 2 và biến thể ASUS ID 14. Các mẫu tương thích MacBook/iPhone và cảnh báo `incompatible` hiển thị từ bảy cặp đã xác minh. [Minh chứng browser](FINAL_BROWSER_EVIDENCE.md) · [Kiểm thử mua hàng](FINAL_SHOP_TEST_CASES.md) · [Kiểm thử thanh toán](FINAL_PAYMENT_TEST_CASES.md).
