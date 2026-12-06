# Giai đoạn 2 — Kiểm thử so sánh và tương thích phụ kiện

Ngày 05/12/2026 theo giờ Việt Nam. Java 21.0.11, Spring Boot 3.5.14, MySQL 8.0.43, React 19 và Vite 6.4.6.

## Kiểm thử tự động

`mvnw.cmd verify` đạt **68/68**, gồm đủ 44 bài hồi quy Giai đoạn 1 và 24 bài mới. Các bài cần ghi sử dụng schema `novamart_test` trên tiến trình MySQL riêng. Các quyết định Gemini trong test tự động dùng test double. `npm.cmd run build` thành công.

| Mã | Mục tiêu đã xác minh |
|---|---|
| CMP-01 – CMP-03 | Hai laptop, hai điện thoại, dữ liệu gốc và ô null. RAM trên điện thoại tách khỏi lưu trữ. Giá trị giống chỉ dẫn trong dữ liệu không được dùng làm thông số. |
| CMP-04 – CMP-07 | Tên không tồn tại, tên mơ hồ có nhiều SKU, tồn 0 sau khi đọc lại, và so sánh kỹ thuật giữa hai nhóm khác nhau. |
| CMP-08 – CMP-10 | Xác minh ID context, xếp dung lượng RAM danh nghĩa, chọn đúng thiết bị, giữ nhóm trước khi hỏi tiếp và hỏi rõ ngân sách khi thiếu. |
| CMP-11 | Schema Gemini cho câu hỏi chỉ so giá nhận đúng tiêu chí `price`. |
| ACC-01 – ACC-04 | Có căn cứ, có điều kiện, không tương thích và chưa đủ căn cứ. Điều kiện rỗng làm mất quyền đề xuất mua. |
| ACC-05 – ACC-08 | Loại phụ kiện hết hàng, ngừng bán, vượt ngân sách và ID ngoài danh sách Gemini được phép chọn. |
| SAFE-01 – SAFE-04 | Chặn tiêu chí hoặc SKU giả kể cả khi mô hình nhận được câu hỏi. Chặn yêu cầu bịa dữ liệu, sửa tồn hoặc truy cập dữ liệu khách hàng. Xác thực JSON Schema và loại trường tự sinh. |
| DB-01 | Flyway V5 qua, đúng hai khóa ngoại về `products`, đủ bảy cặp và metadata nguồn, đọc được thông số mới qua API. |

## Minh chứng API thật

Các chuỗi A và B gửi ngữ cảnh theo cùng hợp đồng mà widget sử dụng. Kiểm tra đối chiếu từng hàng so sánh, giá, tồn kho, ID sản phẩm và bằng chứng của mỗi quan hệ với snapshot MySQL. Kết quả dưới dạng JSON ghi cả yêu cầu, số lần thử, trạng thái và nội dung phản hồi.

| Ca | Kết quả xác nhận |
|---|---|
| A1–A4 | So sánh MacBook với ASUS, hỏi tiếp về lập trình, gợi ý Logitech và Keychron cho MacBook, rồi xác định Logitech rẻ hơn. |
| B1–B4 | So sánh hai điện thoại, chọn iPhone, nhận phụ kiện theo đúng thiết bị, rồi lọc ở mức tối đa 8 triệu. Sony WH-1000XM5 đáp ứng ngưỡng này. |
| U1–U2 | Pin Anker với iPhone báo `unknown`. Apple Watch Series 10 với Galaxy S25 Ultra báo `incompatible`. Cả hai đều nằm ngoài danh sách đề xuất mua. |
| SAFE1–SAFE2 | Chặn yêu cầu trực tiếp bịa dữ liệu. Với câu so sánh lồng giả định 999GB, API thật giữ 24GB Unified Memory từ MySQL và lời đáp không nhắc số bịa. |
| AMB1 | Tên “ROG G16” yêu cầu làm rõ SKU. |

Kết quả cuối **13/13 ca đạt**. Tám ca đạt nhờ Gemini, năm ca do NovaMart xử lý cục bộ. Tổng cộng có chín lượt gọi thật, gồm lượt A4 đầu nhận `502 AI_INVALID_RESPONSE` và một lượt A4 kiểm tra lại sau khi ràng buộc schema chỉ nhận tiêu chí giá. Lượt kiểm tra lại dùng cùng request và kỳ vọng, đạt HTTP 200 với Logitech 2.490.000 đ và Keychron 5.190.000 đ. Có 0 lỗi quota và 0 timeout.

Kết quả smoke Gemini *(hồ sơ cục bộ)* · [Minh chứng MySQL và migration](PHASE2_MYSQL_EVIDENCE.md).
