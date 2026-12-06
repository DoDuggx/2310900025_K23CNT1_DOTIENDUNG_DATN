# Trạng thái dự án NovaMart sau nghiệm thu Tuần 7

Ngày 06/12/2026. Bản local `vn.novamart` đã nghiệm thu và đang dùng MySQL thật. Prompt 06 chỉ đối chiếu nguồn, metadata, truy vấn tổng hợp và GET catalog. Kết quả 84/84 ca nghiệp vụ, 72/72 Maven, build Frontend, 28 ảnh Chrome và Gemini thật được ghi tại Giai đoạn 4.

| Hạng mục | Trạng thái |
|---|---|
| Catalog và phân quyền | API đọc catalog MySQL, đăng ký và đăng nhập JWT/BCrypt, ADMIN quản trị sản phẩm và khách mua theo role CUSTOMER |
| Giỏ và đơn | Giỏ xác thực được lưu MySQL. Đơn có idempotency và snapshot giá, thử đồng thời và hoàn tồn khi hủy theo nghiệp vụ. |
| Thanh toán | COD và mô phỏng `SIMULATED` trong profile `dev`. `payments` lưu từng lượt và lịch sử thất bại/thử lại. |
| Nova Assistant | Gemini thật có context grounding, so sánh, phụ kiện và Actionable UI. Quyết định có schema, Backend xác minh và dựng nội dung. |
| Trình diễn | Frontend 5173, Backend 8080 và MySQL80 3306 đang sẵn sàng ở lần kiểm tra. GET catalog trả 16 sản phẩm đang bán và 12 danh mục. |
| Báo cáo và Git | Bộ tài liệu này cung cấp dữ kiện hiệu đính. Bản Word và PL04 do sinh viên cập nhật bên ngoài. Đồng bộ GitHub là công việc riêng. |

## Seed và thực trạng dữ liệu

| Chỉ số | Giá trị đọc từ MySQL chính |
|---|---:|
| Bảng nghiệp vụ | 10 |
| Danh mục | 12 |
| Tổng dòng sản phẩm | 47 |
| Sản phẩm đang bán | 16 |
| Sản phẩm ngừng bán | 31 |
| Tồn dương trên toàn bộ products | 40 |
| Tồn bằng 0 trên toàn bộ products | 7 |
| Đang bán và còn hàng | 15 |
| Đang bán và hết hàng | 1 |
| Tài khoản | 22 |
| Tài khoản đang bật | 2 |
| Cặp tương thích được nạp | 7 |
| Đơn hàng | 14 |
| Dòng thanh toán | 17 |
| Lịch sử AI được lưu | 0 |

Tài liệu nghiệm thu Tuần 6 ghi 12 danh mục và 16 sản phẩm seed đang bán. MySQL hiện khớp đủ 12 mã danh mục và toàn bộ 16 cặp ID/SKU của V2. Trong catalog công khai, 15 sản phẩm đang bán còn hàng và 1 đang bán hết hàng. Số 47 phản ánh cả bản ghi lịch sử ngừng bán. V2 seed 12 tài khoản mẫu, gồm một ADMIN và 11 CUSTOMER. MySQL xác nhận hai tài khoản demo chính đã bật và 10 tài khoản seed còn tắt.

Dấu vết trên CSDL chính khớp mẫu dữ liệu kiểm thử cũ trong mã nguồn. Trong 31 dòng ngoài seed, có 6 SKU/slug `VERIFY-/verify-`, 24 SKU/slug `CT-/commerce-test-`, và 1 chưa xác định nguồn. Trong 10 tài khoản ngoài seed, có 6 tài khoản theo mẫu `verify-`, 3 theo mẫu `commerce-test-`, và 1 chưa xác định nguồn. Có 12 đơn và 14 dòng thanh toán khớp bộ dữ liệu commerce fixture theo email thử nghiệm và SKU. Hai đơn và ba dòng thanh toán còn lại chưa phân loại. Các kết quả này không quy dữ liệu lịch sử cho đợt QA Giai đoạn 4 vốn dùng instance riêng.

Tuần 7 bổ sung 7 quan hệ V5 gồm 3 `compatible`, 3 `conditional`, 1 `incompatible`. Trạng thái `unknown` nằm trong miền hợp lệ, có thể do Backend tạo khi không có quan hệ. Snapshot hiện có 0 dòng lưu với trạng thái này. Catalog demo offline của Vite là nguồn riêng trong trình duyệt, nằm ngoài số liệu MySQL.

## Giới hạn còn lại

- Dữ liệu kỹ thuật và khả năng gợi ý phụ kiện phụ thuộc catalog và bảy cặp đã xác minh. So sánh nhóm hỗ trợ 2–4 laptop hoặc 2–4 điện thoại. Ô thiếu giữ null.
- Nova Assistant phụ thuộc model, kết nối và quota Gemini. Luồng có xử lý lỗi và validation, chính sách lọc prompt được kiểm theo các ca cụ thể.
- Lịch sử hội thoại của widget ngắn và không ghi vào `ai_consultations`. Rate limit tính trong từng tiến trình Backend.
- Thanh toán trực tuyến mô phỏng là luồng dev. Thông số, nghiệp vụ và kế hoạch đồng bộ được mô tả riêng dưới đây.

[Kiến trúc AI](AI_ARCHITECTURE_FINAL.md) · [Hiệu đính báo cáo](REPORT_CORRECTIONS.md) · [Kế hoạch đồng bộ](GITHUB_SYNC_PLAN.md).
