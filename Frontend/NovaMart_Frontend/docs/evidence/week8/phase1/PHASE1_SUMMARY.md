# Bàn giao NovaMart Tuần 8, giai đoạn 1

Ngày chốt 10/12/2026. Workspace chính thức là `D:\NovaMart-Week7-Release-20261206\integration`. GitHub main tiếp tục ở `af90c7af230a3a4146ea8a71c77e4f5337ae24e8`. Thay đổi Tuần 8 ở cây làm việc của nhánh local `feature/week8-ai-conversation`.

## Vận hành và bảo toàn

Ban đầu MySQL80 chạy ở 3306, Spring Boot ở 8080 và Vite ở 5173, hai tiến trình ứng dụng đến từ workspace cũ. Bản Git đồng bộ thiếu file MySQL DPAPI nên launcher dừng trước khi chạy Backend. Hai cấu hình mã hóa MySQL và Gemini được sao chép nguyên byte và vẫn bị Git bỏ qua. Launcher đã kiểm tra đúng chủ sở hữu cổng, đợi Backend trả dữ liệu và khởi chạy Frontend với API thật. Shortcut Desktop gọi script trong workspace chính thức.

Tài liệu khởi động ghi phiên bản môi trường, đường dẫn, các bản sao lưu trên D và phương án khôi phục. Đối chiếu trước và sau xác minh 11 checksum MySQL chính khớp. Workspace gốc và minh chứng Tuần 6/7 được bảo toàn. Đối chiếu 217 tệp trong bản sao Tuần 7 và giữ Flyway V1–V5 đã áp dụng. Không có thay đổi VNPay, Word hoặc repository từ xa.

## Thay đổi và tác động

| Phạm vi | Tệp thay đổi |
| --- | --- |
| Khởi động | `Start-All.ps1`, `Backend/NovaMart_Backend/scripts/Start-NovaMart.ps1` |
| Backend hội thoại | `AiShoppingIntent.java`, `AiCatalogSearch.java`, `AiChatService.java`, `AiProductAdviceService.java`, `AiInputPolicy.java` |
| Hợp đồng và Gemini | `AiChatDtos.java`, `GeminiClient.java`, `AiException.java` |
| Kiểm thử | `AiShoppingIntentTest.java`, `AiCatalogSearchTest.java`, `AiChatServiceTest.java`, `AiProductAdviceServiceTest.java`, `GeminiClientTest.java` |
| Frontend | `ChatWidget.jsx`, `novaAssistant.css` |
| Bàn giao | Năm Markdown và tám ảnh trong thư mục này |

Lượt hiện tại có mục đích và danh mục rõ được ưu tiên. Khi khách chỉ thay tiền hoặc mục đích với tham chiếu rõ, trợ lý giữ thông tin còn liên quan. Loại bỏ bộ nhớ ngữ cảnh phụ kiện khi bắt đầu tư vấn thiết bị. Từ “phù hợp” đứng độc lập được hiểu là tư vấn. Lỗi 502 cũ chưa xác định được nguyên nhân cụ thể, nhưng ca hiện tại trả lời được với Gemini thật sau bản sửa.

Mức tiền nhập theo triệu, tr hay củ được hiểu theo VND. Trần rõ ràng được áp dụng nghiêm, mức ước lượng được xử lý thận trọng theo số người dùng đưa ra. Khi mua cả bộ, tổng và tương thích được tính từ MySQL trước khi hiển thị. Các lựa chọn SKU có tên, phiên bản và giá, cho phép chọn bằng nút, tên hoặc số thứ tự. Danh sách nút gợi ý trong chat tự xuống dòng trên màn hình hẹp.

## Kết quả nghiệm thu phạm vi giai đoạn

- Hội thoại A 5/5, B 10/10, C 7/7, D 5/5 và E 9/9. Tổng 36 Pass, 0 Fail, 0 Not Run, 0 Blocked.
- Maven `verify` 90/90. Frontend build thành công. Chrome có 8 ảnh minh chứng.
- Có 15 lượt Gemini thật gồm 12 phản hồi HTTP thành công và 3 lần 503. Hai phản hồi HTTP thành công thuộc ca sai nghiệp vụ trước bản sửa. Bản chính ở cổng 8080 đã thực hiện thành công lượt Valorant, GTA V và lập trình. Phạm vi kiểm thử và ảnh nằm trong tài liệu hồi quy.
- Xác thực, phân quyền, giỏ, đơn, thanh toán mô phỏng, so sánh SKU, tương thích phụ kiện và kiểm tra giá/tồn kho đã được hồi quy theo phạm vi.

## Giới hạn và điều kiện chuyển giai đoạn

Chất lượng tư vấn phụ thuộc độ đầy đủ của thuộc tính MySQL. Khi thiếu dữ kiện như FPS, benchmark, pin hay hệ điều hành, trợ lý nêu giới hạn hoặc hỏi thêm. Nhận diện tiếng Việt dựa vào từ khóa, dấu hiệu nối tiếp và tối đa ba lượt người dùng gần nhất. Các cách gọi mới có thể cần làm rõ. Gemini chọn ưu tiên, thứ tự và căn cứ, còn Backend dựng nội dung cuối bằng dữ kiện xác minh được. Quota và lỗi tạm thời của nhà cung cấp vẫn ảnh hưởng đến lượt gọi thật.

Giai đoạn ổn định môi trường và hội thoại đủ điều kiện để chuyển sang VNPay Sandbox trong nhiệm vụ riêng. Đánh số mục 4.1.1 Front-end, bỏ UTM trong link báo cáo và hoàn thiện slide bảo vệ nằm ngoài phạm vi giai đoạn này.

[Tài liệu khởi động](WORKSPACE_STARTUP_HANDOVER.md) · [Phân tích lỗi](AI_CONVERSATION_BUG_ANALYSIS.md) · [Ma trận 36 ca](AI_CONVERSATION_TEST_CASES.md) · [Hồi quy và ảnh](AI_CONVERSATION_REGRESSION.md)
