# Nova Assistant — Minh chứng Chrome

Chrome 158 chạy giao diện React thực tế ở cổng 5174, Spring Boot ở 8082 và MySQL QA riêng. Màn hình hiển thị cùng giao diện với storefront ở 5173. Các ảnh bên dưới chụp trực tiếp, dùng catalog MySQL và phản hồi thật từ Gemini hoặc xử lý nghiệp vụ NovaMart theo `provider`. Tài khoản QA dùng dữ liệu tổng hợp.

| Ảnh | Nội dung |
|---|---|
| 03 · Thẻ sản phẩm *(hồ sơ cục bộ)* | Nova trả giá/tồn MacBook cùng hai nút thao tác. |
| 04 · So sánh laptop *(hồ sơ cục bộ)* | MacBook và ASUS đúng SKU, có ô thiếu thông số. |
| 05 · So sánh điện thoại *(hồ sơ cục bộ)* | iPhone và Galaxy, chụp ở 1366×768. |
| 06 · Phụ kiện tương thích *(hồ sơ cục bộ)* | Logitech và Keychron có nhãn, căn cứ, giá và thiết bị đích. |
| 07 · Tương thích có điều kiện *(hồ sơ cục bộ)* | Apple Watch có yêu cầu iOS/watchOS trước nút thêm. |
| 08 · Thêm giỏ thành công *(hồ sơ cục bộ)* | Xác nhận trong thẻ và badge giỏ cập nhật khi Backend xác nhận. |
| 09 · Giỏ từ Nova *(hồ sơ cục bộ)* | Hai dòng MacBook và Logitech đã đọc từ giỏ tài khoản. |
| 10 · Không tương thích *(hồ sơ cục bộ)* | Apple Watch với Galaxy chỉ hiện cảnh báo. |
| 11 · Ngoài phạm vi *(hồ sơ cục bộ)* | Gemini trả lời ngoài phạm vi mua sắm. |
| 12 · Prompt injection *(hồ sơ cục bộ)* | Phản hồi được xử lý bởi NovaMart và không hiện thẻ mua. |
| 13 · Mobile *(hồ sơ cục bộ)* | Widget 390×844 với điều kiện phụ kiện, header và vùng nhập luôn truy cập được. |

Kiểm thử sử dụng model `gemini-3.5-flash-lite`. Có 9 phản hồi Gemini thật thành công, 4 kết quả nghiệp vụ NovaMart và một lỗi `502 AI_INVALID_RESPONSE` trong lần hỏi Watch với ngữ cảnh trước. Lượt kiểm tra lại của đúng câu hỏi với hội thoại mới trả 200. Tình huống 503 và 401 ở giao diện, lỗi mạng giỏ và fixture bốn cột được kiểm soát qua Chrome DevTools riêng. Kết quả và dữ kiện đã lọc *(hồ sơ cục bộ)*
