# Nghiệm thu NovaMart V7

Kết quả cho mã ứng dụng `de25702f4981670550d991febb4fe57af8fb81c2` của nhánh `release/novamart-sepay-defense`. Bản bàn giao sau checkpoint cập nhật tài liệu và minh chứng.

| Hạng mục | Kết quả xác minh |
|---|---|
| Maven verify | 94 ca, 0 lỗi, 0 thất bại, 0 bỏ qua. MySQL kiểm thử riêng. [Tóm tắt log](evidence/MAVEN_VERIFY.txt) |
| CUSTOMER và ADMIN | Các bộ tích hợp MySQL đã lưu xác minh phân quyền, catalog, giỏ, báo giá, COD, vòng đời đơn và quản trị. Kết quả Chrome lưu riêng cho luồng CUSTOMER/AI và trạng thái thanh toán CUSTOMER/ADMIN. |
| Vite 6.4.6 | Build thành công, 1.632 module, CSS `index-_AxKajPc.css`, JS `index-B0-I12fN.js`. Đã đối chiếu artifact còn trên đĩa. |
| Chrome và Gemini QA | 8/8 ca đã xác minh, gồm đăng ký/đăng nhập/đăng xuất, duy trì ngữ cảnh, tư vấn gaming, so sánh SKU, phụ kiện chính xác, kiểm soát phạm vi và thêm từ thẻ AI vào giỏ MySQL. Nội dung Gemini đã ghi được đối chiếu lại bằng ID catalog. [Kết quả chi tiết](evidence/FINAL_QA_AI_CHROME.json) |
| Bản chính ngày 13/12/2026 | Shortcut trỏ đúng workspace. Launcher dùng lại MySQL80 3306 / V7, Backend 8080, Frontend 5173 và listener SePay Test Mode. Frontend HTTP 200, 16 sản phẩm, 12 danh mục và API chi tiết phản hồi. Đăng nhập CUSTOMER đọc được giỏ. Google Models API trả HTTP 200 cho `gemini-3.5-flash-lite`. Tái kiểm tra metadata không sinh nội dung. |
| Checkout và SePay chính | Checkout có COD và SePay. Đơn 16, 2.390.000 VND, mã `NOVA542942`, một lượt `SEPAY_TEST / PAID`. Webhook Test Mode thật qua CLI được chấp nhận HTTP 200. MySQL và CUSTOMER/ADMIN khớp. [Checkout](../../../Frontend/NovaMart_Frontend/docs/evidence/week8/sepay/13-main-checkout-two-methods.png) · [SePay](../../../Frontend/NovaMart_Frontend/docs/evidence/week8/sepay/SEPAY_MAIN_ORDER16.json) · [MySQL](../../../Frontend/NovaMart_Frontend/docs/evidence/week8/sepay/MYSQL_MAIN_ORDER16_PAID.json) |
| SePay QA và hồi quy | Đơn QA 3 do người dùng thực hiện, 194.970.000 VND, webhook thành công 1/1, Admin và MySQL cùng `PAID`. Bộ QA lưu các ca chữ ký, sai số tiền, replay, trạng thái và COD. [QA 3](../../../Frontend/NovaMart_Frontend/docs/evidence/week8/sepay/SEPAY_USER_ACCEPTANCE_ORDER3.json) · [Ma trận kiểm thử SePay](../../../Frontend/NovaMart_Frontend/docs/evidence/week8/sepay/SEPAY_TEST_RESULTS.md) |
| API thanh toán cũ | Các yêu cầu cũ bị từ chối trên bản chính trước webhook, đơn khi đó vẫn chờ. Lịch sử thanh toán cũ được giữ. [Kết quả](../../../Frontend/NovaMart_Frontend/docs/evidence/week8/sepay/API_REJECTION_MAIN.json) |
| Khởi tạo từ SQL | Đã dựng schema trống riêng trên MySQL QA 56519. 11 bảng, 12 danh mục, 16 sản phẩm, 7 quan hệ tương thích, 12 tài khoản mẫu vô hiệu hóa, 0 đơn và 0 lượt thanh toán. Spring Boot 8092 xác thực đủ 6 migration, schema V7 up-to-date và API trả 16 sản phẩm. [Lược đồ](SCHEMA_V7.sql) · [Seed](SEED_SAFE.sql) |
| Giữ dữ liệu khi lên V7 | Ứng dụng dùng MySQL thật. Kết quả đối chiếu trước/sau migration lưu riêng. [Đối chiếu V7](../../../Frontend/NovaMart_Frontend/docs/evidence/week8/sepay/MAIN-V7-PRESERVATION.json) |
| Bảo mật Git | Scan checkpoint 1.306 object, 437 blob, 33 blob nhị phân, 0 phát hiện. Scanner kiểm tra đường dẫn, chuỗi bí mật nhận diện và giá trị cấu hình hiện hành trong nội dung văn bản. [Kết quả scan](evidence/HISTORY_SECURITY.json) |

## Phạm vi còn lại

- SePay được xác minh trên Test Mode. Minh chứng chính và QA mô tả các lượt Test Mode đã xác nhận qua webhook.
- Live Gemini cần mạng, model và quota của dự án. Hạ tầng hiện được kiểm tra trên máy bảo vệ và thử cài SQL trên MySQL QA cùng máy.
- GitHub main hiện là checkpoint tuần 7. Gói bàn giao xác định commit tài liệu cuối trên nhánh phát hành cục bộ. Cần xác nhận riêng để xuất bản. [Kế hoạch GitHub](GITHUB_PREP.md)
