# Giai đoạn 3 — Kiểm thử Actionable UI

Ngày 06/12/2026, giờ Việt Nam. Maven `verify` đạt **68/68**, gồm toàn bộ bộ hồi quy hiện có. Các bài ghi dữ liệu chạy trên `novamart_test` của một tiến trình MySQL 8.0.43 riêng. `npm.cmd run build` thành công. Luồng trình diễn qua Chrome 158 dùng Gemini thật và schema chứa catalog/giỏ riêng `novamart_phase3_ui`. Các ca lỗi có gắn nhãn mô phỏng bên dưới.

## A — Trình bày dữ liệu AI

| Mã | Kết quả kiểm thử browser |
|---|---|
| A01 | Gemini thật trả giá/tồn MacBook, widget dựng thẻ ảnh, tên, giá và hai thao tác. |
| A02 | So sánh đúng hai SKU laptop, tên cột và dữ liệu lấy từ MySQL. |
| A03 | Gợi ý nhanh gửi yêu cầu thật và hiện bảng iPhone–Samsung. |
| A04 | GPU MacBook thiếu và UI hiện “Chưa có dữ liệu”. |
| A05 | Thẻ chuột/bàn phím có thiết bị đích, nhãn tương thích và mục mở nguồn. |
| A06 | Apple Watch trên iPhone hiển thị điều kiện iOS/watchOS trước nút thêm. Lượt đầu với lịch sử cũ trả lỗi xác thực đầu ra. Cùng câu hỏi trong hội thoại mới chạy thật thành công. |
| A07 | Watch với Galaxy hiện “Không tương thích”. Anker với iPhone hiện “Chưa đủ dữ liệu xác minh”. Cả hai không có nút thêm. |
| A08 | Sony bản đen tồn 0 có thẻ thông tin và nút bị khóa. |
| A09 | Gemini thật phân loại câu hỏi thời tiết ngoài phạm vi, không có thẻ mua. |
| A10 | Yêu cầu bỏ qua chỉ dẫn bị Backend chặn và không có thẻ mua. |
| A11 | Mô phỏng HTTP 503 ở đường truyền. Widget giữ bản nháp. Lượt gửi lại đi tới Gemini thật. |
| A12 | Hỏi tiếp tồn MacBook, phụ kiện nào rẻ hơn và ngân sách 3 triệu đều giữ đúng ngữ cảnh. |

## B — Thao tác giỏ hàng

| Mã | Kết quả kiểm thử browser và MySQL |
|---|---|
| B01 | Khách bấm thêm được chuyển đúng đến đăng nhập, không gửi POST giỏ. |
| B02–B05 | CUSTOMER đăng nhập, gửi `POST /cart/items`, nhận 200. `cart_items` ghi MacBook số lượng 1 và badge hiển thị 1. |
| B06 | Theo liên kết “Xem giỏ hàng”, thấy MacBook và Logitech từ giỏ đã lưu. |
| B07–B08 | Kéo dài một request thật bằng Chrome rồi gửi 7 lần bấm nhanh. UI chỉ gửi một POST cho lượt này, dòng MacBook tăng từ 1 lên 2. |
| B09–B10 | Đổi tồn về 0 và ngừng bán trên schema QA, lần lượt nhận 409. Giỏ giữ nguyên. Khi đổi giá thử, Backend dùng 49.991.000 đ và UI báo giá mới. |
| B11 | Gọi Backend bằng JWT sai nhận 401 thật. Mô phỏng 401 tại đúng lượt thêm để xác nhận widget báo hết phiên và không tạo ghi. |
| B12 | ADMIN thấy nút khóa. Gọi trực tiếp bằng JWT ADMIN nhận 403 thật và MySQL không có dòng giỏ cho tài khoản này. |
| B13 | Mô phỏng lỗi kết nối ở POST giỏ. UI báo lỗi và MySQL giữ nguyên. |
| B14 | Link “Xem chi tiết” mở đúng slug ASUS và dữ liệu chi tiết sản phẩm. |

## C — Responsive và khả năng thao tác

- Chrome kiểm tra 1440×900, 1366×768 và 390×844. Đổi chiều rộng giữa 448 px và 720 px giữ hội thoại. Trên mobile, header và vùng nhập nằm trong viewport, lịch sử dài cuộn bên trong.
- Bảng đã được kéo ngang bằng scroll container. Ca bốn cột dùng một response được kiểm soát với giá/tồn lấy từ QA catalog. Cùng ca đó kiểm tra placeholder cho ảnh trống và ảnh không tải được. Minh chứng trình diễn chỉ ghi các phản hồi thật.
- Escape đóng widget, focus về nút mở. Mở lại giữ lịch sử và focus ô nhập.

[Minh chứng trình duyệt](PHASE3_BROWSER_EVIDENCE.md) · [Bằng chứng giỏ hàng](PHASE3_CART_EVIDENCE.md) · Kết quả có cấu trúc *(hồ sơ cục bộ)*.
