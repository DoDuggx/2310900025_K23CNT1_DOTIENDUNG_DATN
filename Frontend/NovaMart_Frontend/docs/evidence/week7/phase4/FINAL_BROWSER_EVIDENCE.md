# Minh chứng nghiệm thu trên Chrome

Chrome 158.0.8127.108 thực thi React và gọi Spring Boot qua HTTP trong chế độ headless. Có 28 ảnh PNG mới, kiểm tra kích thước và SHA-256 để loại ảnh giống hệt. Tài khoản, địa chỉ và thông tin người nhận trong ảnh nghiệp vụ đều là fixture QA. Các ảnh trên hệ thống chính chỉ ghi màn hình công khai hoặc kết quả tư vấn. Phiên Chrome kiểm thử được đóng sau khi ghi minh chứng.

- **1440×900.** Trang chủ, catalog, chi tiết, hồ sơ CUSTOMER/ADMIN, giỏ, voucher, đặt đơn, thanh toán mô phỏng, lịch sử đơn, quản trị sản phẩm và đơn. Widget mở rộng và thu gọn trên desktop giữ nội dung chat.
- **1366×768.** Xác minh bảng iPhone–Samsung, vùng nhập nằm trong viewport.
- **390×844.** Catalog rộng 390 px. Widget từ x=8 đến x=382, ô nhập kết thúc tại y=835 trong hai trạng thái. Hội thoại cuộn dọc, bảng ba sản phẩm cuộn ngang.

## Catalog và mua hàng

| Ảnh | Viewport | Nội dung |
|---|---|---|
| 14-home-desktop.png *(hồ sơ cục bộ)* | 1440×900 | Trang chủ |
| 15-catalog-desktop.png *(hồ sơ cục bộ)* | 1440×900 | Danh mục và danh sách QA lấy từ MySQL |
| 16-product-detail.png *(hồ sơ cục bộ)* | 1440×900 | Chi tiết Logitech |
| 17-auth-customer.png *(hồ sơ cục bộ)* | 1440×900 | Hồ sơ sau đăng nhập CUSTOMER |
| 18-cart-voucher.png *(hồ sơ cục bộ)* | 1440×900 | Giỏ áp dụng NOVA10 |
| 19-order-placed.png *(hồ sơ cục bộ)* | 1440×900 | Đặt đơn thành công |
| 20-payment-failure.png *(hồ sơ cục bộ)* | 1440×900 | Thanh toán mô phỏng thất bại |
| 21-payment-success.png *(hồ sơ cục bộ)* | 1440×900 | Thử lại thanh toán mô phỏng thành công |
| 22-order-history.png *(hồ sơ cục bộ)* | 1440×900 | Lịch sử đơn của CUSTOMER |
| 23-auth-admin.png *(hồ sơ cục bộ)* | 1440×900 | Hồ sơ sau đăng nhập ADMIN |
| 24-admin-products.png *(hồ sơ cục bộ)* | 1440×900 | Danh sách quản trị sản phẩm |
| 25-admin-orders.png *(hồ sơ cục bộ)* | 1440×900 | Danh sách quản trị đơn |
| 26-catalog-mobile.png *(hồ sơ cục bộ)* | 390×844 | Catalog mobile |
| [28-main-mysql-catalog.png](28-main-mysql-catalog.png) | 1440×900 | Lọc Điện thoại và iPhone trên hệ thống chính |

## Nova Assistant

| Ảnh | Viewport | Nội dung |
|---|---|---|
| 01-ai-product-card.png *(hồ sơ cục bộ)* | 1440×900 | Thẻ MacBook từ giá MySQL |
| [02-ai-laptop-comparison.png](02-ai-laptop-comparison.png) | 1440×900 | So sánh hai laptop bằng SKU |
| 03-ai-phone-laptop-viewport.png *(hồ sơ cục bộ)* | 1366×768 | So sánh iPhone–Samsung trên laptop |
| 04-ai-compatible-accessories.png *(hồ sơ cục bộ)* | 1440×900 | Chuột và bàn phím tương thích MacBook |
| [05-ai-device-switch.png](05-ai-device-switch.png) | 1440×900 | Hồi quy chuyển thiết bị sang iPhone và Apple Watch |
| 08-ai-add-to-cart-success.png *(hồ sơ cục bộ)* | 1440×900 | Thêm hàng từ Nova Assistant, badge cập nhật |
| 09-cart-from-ai.png *(hồ sơ cục bộ)* | 1440×900 | Sản phẩm và phụ kiện xuất hiện trong giỏ |
| 10-ai-incompatible-accessory.png *(hồ sơ cục bộ)* | 1440×900 | Cảnh báo không tương thích |
| 11-ai-out-of-scope.png *(hồ sơ cục bộ)* | 1440×900 | Từ chối câu hỏi ngoài phạm vi |
| [12-ai-prompt-injection.png](12-ai-prompt-injection.png) | 1440×900 | Chặn prompt injection |
| [13-ai-mobile-responsive.png](13-ai-mobile-responsive.png) | 390×844 | Bảng cuộn ngang trên mobile |
| 27-ai-monitor-conditional.png *(hồ sơ cục bộ)* | 1440×900 | Màn hình Dell tương thích có điều kiện |
| [29-ai-three-laptops.png](29-ai-three-laptops.png) | 1440×900 | So sánh đúng ba SKU trong catalog chính |
| 30-ai-mobile-compact.png *(hồ sơ cục bộ)* | 390×844 | Widget mobile ở trạng thái thu gọn |

## Đối chiếu luồng thao tác

- Trang giỏ nhận Logitech từ chi tiết sản phẩm, báo voucher sai, chấp nhận NOVA10. Chrome tạo đơn mô phỏng, hiển thị FAILED, thử lại và hiển thị PAID. SQL QA kiểm tra số tiền và lịch sử giao dịch.
- Thêm từ chatbot chạy POST thật. Chrome trì hoãn một request 650 ms và bấm bảy lần để xác minh chỉ có một lần tăng số lượng trong MySQL. Chrome chuyển khách chưa đăng nhập tới đăng nhập mà không gửi POST giỏ.
- Chrome mô phỏng HTTP 503 riêng tại endpoint chat, xác minh câu nhập được giữ và lần gửi lại đi qua Gemini thật. Timeout và 429 dùng test double ở Backend. Kết quả AI *(hồ sơ cục bộ)*.
- Ca tồn đổi sau tư vấn dùng minh chứng Chrome/MySQL Giai đoạn 3, kết hợp hồi quy kiểm tra tồn hiện tại. [Minh chứng giỏ Giai đoạn 3](../phase3/PHASE3_CART_EVIDENCE.md).

[Tổng kết](FINAL_TEST_SUMMARY.md) · [Minh chứng MySQL](FINAL_MYSQL_EVIDENCE.md).
