# Danh mục API NovaMart V7

**29 endpoint REST** theo cặp HTTP method và đường dẫn trong các controller. Mọi đường dẫn dưới đây có tiền tố `/api/v1`. CUSTOMER, ADMIN và phiên đăng nhập dùng JWT Bearer. Endpoint webhook xác thực HMAC trên nội dung JSON gốc. [Hợp đồng và DTO](../../../Frontend/NovaMart_Frontend/docs/API_CONTRACT.md)

| Nhóm | Số API |
|---|---:|
| Catalog | 4 |
| Xác thực | 3 |
| Nova Assistant | 1 |
| Giỏ, báo giá và đơn hàng | 9 |
| SePay Test Mode | 4 |
| Quản trị | 8 |
| **Tổng** | **29** |

| Method | Đường dẫn | Quyền | Chức năng |
|---|---|---|---|
| GET | `/categories` | Công khai | Danh mục và số sản phẩm đang bán |
| GET | `/products` | Công khai | Danh sách, tìm kiếm, lọc, phân trang |
| GET | `/products/{id}` | Công khai | Chi tiết theo ID |
| GET | `/products/by-slug/{slug}` | Công khai | Chi tiết theo slug |
| POST | `/auth/register` | Công khai | Đăng ký CUSTOMER |
| POST | `/auth/login` | Công khai | Đăng nhập, cấp JWT |
| GET | `/auth/me` | Đã đăng nhập | Đọc hồ sơ của phiên |
| POST | `/ai/chat` | Công khai | Tư vấn theo catalog và ngữ cảnh |
| GET | `/cart` | CUSTOMER | Xem giỏ của mình |
| POST | `/cart/items` | CUSTOMER | Thêm sản phẩm vào giỏ |
| PUT | `/cart/items/{id}` | CUSTOMER | Đổi số lượng dòng giỏ |
| DELETE | `/cart/items/{id}` | CUSTOMER | Bỏ dòng khỏi giỏ |
| POST | `/checkout/quote` | CUSTOMER | Tính tổng, phí và voucher |
| POST | `/orders` | CUSTOMER | Đặt đơn COD hoặc SePay Test Mode |
| GET | `/orders` | CUSTOMER | Lịch sử của mình |
| GET | `/orders/{id}` | CUSTOMER | Chi tiết đơn của mình |
| POST | `/orders/{id}/cancel` | CUSTOMER | Hủy đơn đủ điều kiện |
| GET | `/payments/sepay/options` | Công khai | Khả dụng của tùy chọn Test Mode |
| GET | `/orders/{id}/sepay` | CUSTOMER | Đọc VietQR và trạng thái lượt thanh toán của đơn mình |
| POST | `/orders/{id}/sepay/retry` | CUSTOMER | Thử lại lượt đủ điều kiện trên đơn mình |
| POST | `/payments/sepay/webhook` | Chữ ký HMAC | Nhận kết quả tiền vào từ SePay |
| GET | `/admin/products` | ADMIN | Liệt kê sản phẩm quản trị |
| POST | `/admin/products` | ADMIN | Tạo sản phẩm |
| PUT | `/admin/products/{id}` | ADMIN | Sửa sản phẩm |
| DELETE | `/admin/products/{id}` | ADMIN | Ngừng bán sản phẩm |
| GET | `/admin/orders` | ADMIN | Liệt kê đơn hàng |
| GET | `/admin/orders/{id}` | ADMIN | Xem chi tiết và trạng thái thanh toán |
| PUT | `/admin/orders/{id}/status` | ADMIN | Cập nhật trạng thái xử lý đơn |
| GET | `/admin/dashboard` | ADMIN | Tổng hợp số liệu quản trị |

Admin xem trạng thái thanh toán và điều phối trạng thái xử lý đơn. Với SePay, dịch vụ thanh toán ghi `PAID` sau khi kiểm tra chữ ký, mã, số tiền, trạng thái lượt và ID giao dịch.
