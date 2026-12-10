# Hồi quy NovaMart Tuần 7

## Phạm vi và kết quả

- Maven Wrapper `verify` qua `scripts/Start-NovaMart.ps1 -Verify`, 90 bài qua, 0 lỗi, 0 bỏ qua. Log cuối `D:\NovaMart-Week8-20261210\qa\verify-complete.log`.
- `npm.cmd run build` thành công bằng Vite 6.4.6, tạo `dist/index.html` cùng bundle CSS/JS.
- Kiểm thử có ghi dữ liệu dùng MySQL riêng trên ổ D, cổng 56519. `novamart_test` dành cho Maven và `novamart_week8_qa` cho API/Chrome.
- Catalog, xác thực và phân quyền CUSTOMER/ADMIN, giỏ, đơn, thanh toán COD và thanh toán mô phỏng được bao phủ bởi kiểm thử MySQL. Trình duyệt kiểm chứng khách chưa đăng nhập được hướng dẫn đăng nhập và CUSTOMER có thể thêm đúng SKU Logitech vào giỏ MySQL.
- Grounding, kiểm tra giá và tồn mới, hàng hết tồn, xác minh danh mục và SKU, quan hệ tương thích và không tương thích, điều kiện kỹ thuật và loại bỏ dữ kiện giả được hồi quy bằng các nhóm `AiChatServiceTest`, `AiProductAdviceServiceTest`, `AiAccessoryCompatibilityTest`, `AiCatalogSearchTest` và `GeminiClientTest`.
- Chrome kiểm tra thẻ sản phẩm, liên kết chi tiết, bảng SKU, trích dẫn kỹ thuật, thao tác thêm phụ kiện và cuộn giao diện. Kích thước 390 × 844 được sử dụng để xác minh các nút gợi ý xuống dòng và không tràn ngang.
- Backend tính tổng 57.670.000 đ cho MacBook, chuột Logitech và bàn phím Keychron. Sau lượt tư vấn cả bộ, giỏ chỉ chứa chiếc chuột đã được thêm bằng thao tác xác nhận.
- Git cung cấp lại đúng Flyway V1–V5 của Tuần 7. Kết quả kiểm thử tuần này dùng phạm vi ảnh hưởng và các bài có sẵn của dự án. Mốc 84 ca nghiệm thu thủ công thuộc Tuần 7.

## Minh chứng Chrome

| Ảnh | Kết quả |
| --- | --- |
| [01 Phụ kiện MacBook](01-phu-kien-macbook.png) | Hai phụ kiện có căn cứ tương thích |
| [02 Laptop gaming 50 triệu](02-laptop-gaming-50tr.png) | Đổi chủ đề và báo chưa có mẫu phù hợp |
| [03 Valorant, GTA V và lập trình](03-valorant-gta-lap-trinh.png) | Tư vấn cấu hình ASUS có dữ liệu xác minh |
| [04 Ngân sách cho cả bộ](04-ngan-sach-ca-bo.png) | Tổng giá và sản phẩm trong ngân sách |
| [05 Chọn phiên bản](05-chon-phien-ban.png) | Danh sách lựa chọn trong catalog |
| [06 So sánh SKU](06-so-sanh-dung-sku.png) | Bảng đúng SKU đã chọn |
| [07 Thêm phụ kiện vào giỏ](07-phu-kien-them-vao-gio.png) | Thao tác thực tế trên MySQL QA |
| [08 Giao diện ở 390 × 844](08-mobile-nut-goi-y.png) | Nút gợi ý xuống dòng |

Ảnh được chụp trong lần chạy Chrome đạt các ca tương ứng. API kiểm tra lại đổi sang chuột và ngân sách cả bộ qua nhiều lượt. Chrome trên cổng 5173 cũng mở catalog, đi tới chi tiết MacBook và xác minh lượt laptop gaming 50 triệu sau khi chuyển workspace. Kết quả riêng ở `qa\browser-results.json`, `qa\extra-results.json`, `qa\final-api-results.json`, `qa\bundle-final-results.json` và `qa\primary-browser-results.json`.

## Gemini thật

Dùng model `gemini-3.5-flash-lite`. Qua các lượt tái hiện và kiểm thử, 15 yêu cầu đến Gemini gồm 12 phản hồi thành công ở phía nhà cung cấp và 3 lỗi HTTP 503. Hai phản hồi thành công về kết nối vẫn bị đánh trượt nghiệp vụ trước khi sửa, gồm lặp phụ kiện ở A01 và đi sai luồng ở lượt thay ngân sách cả bộ. E06 đạt sau một lần chạy lại. Lượt cuối trên Backend chính ở cổng 8080 trả `answered`, chọn SKU ASU-ROG-G16-1TB, xóa phạm vi phụ kiện cũ. Kiểm tra API cuối cho cả ba bước bộ thiết bị không phát sinh yêu cầu Gemini.

## MySQL chính

Đối chiếu `CHECKSUM TABLE` trước và sau trên 10 bảng nghiệp vụ/AI cùng `flyway_schema_history`. 11 checksum khớp. Các test có ghi phát sinh trên MySQL thử nghiệm. Tập 217 tệp và archive minh chứng Tuần 7 cũng đã được đối chiếu SHA-256.
