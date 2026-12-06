# Chương 4 — Nova Assistant và Gemini

Nova Assistant hỗ trợ khách chọn thiết bị theo tên, SKU, hãng, danh mục, nhu cầu và ngân sách. Giao diện React gửi câu hỏi tới Spring Boot. Mọi giá bán, số tồn và thông số xuất hiện trong kết quả được lấy từ MySQL của NovaMart.

Bản nghiệm thu dùng `gemini-3.5-flash-lite`. Spring Boot gọi Gemini để chọn trạng thái, trọng tâm, tiêu chí và ID. Backend đọc lại dữ liệu MySQL trước khi dựng kết quả. Bảng `ai_consultations` có trong lược đồ hiện hành, còn hội thoại của Nova Assistant được giữ ngắn hạn trong state của widget. [Kiến trúc, request/response và giới hạn đã đối chiếu](../../../../../docs/handover/week7/AI_ARCHITECTURE_FINAL.md) · [Các điểm hiệu đính báo cáo](../../../../../docs/handover/week7/REPORT_CORRECTIONS.md).

```mermaid
sequenceDiagram
    participant UI as Nova Assistant React
    participant API as Spring Boot
    participant DB as MySQL 8.0
    participant AI as Gemini API
    UI->>API: POST /api/v1/ai/chat
    API->>API: Validation, phạm vi và giới hạn request
    API->>DB: Tra ứng viên từ catalog đang bán
    DB-->>API: ID, SKU, giá, tồn và specs
    API->>AI: generateContent với system instruction và JSON catalog
    AI-->>API: Quyết định JSON gồm trạng thái, trọng tâm và ID
    API->>DB: Xác minh lại sản phẩm đã chọn
    DB-->>API: Giá, tồn và thông số hiện hành
    API-->>UI: Văn bản và dữ liệu sản phẩm đã xác minh
```

## Tìm và xác minh sản phẩm

`AiCatalogSearch` truy vấn `ProductRepository` bằng JPA Specification và ưu tiên kết quả khớp tên, SKU, hãng và nhóm nhu cầu. Ngân sách được đổi về VND nguyên. Chẳng hạn, “dưới 20 triệu” chỉ nhận giá nhỏ hơn 20.000.000 đồng, còn “tối đa 20.000.000 đồng” bao gồm cận trên. Truy vấn ứng viên mua yêu cầu sản phẩm còn hàng. Nếu khách hỏi đích danh một mẫu đang bán hết hàng, hệ thống có thể trả thông tin tồn 0 với quyền thêm giỏ tắt.

`GeminiClient` gọi `generateContent` qua HTTPS bằng `RestClient` và xác thực ở header `x-goog-api-key`. System instruction và dữ liệu câu hỏi/catalog đi ở trường riêng. Key được lưu bằng Windows DPAPI trên máy phát triển. Model chỉ trả quyết định đã định dạng bằng JSON Schema. `AiChatService` xác thực cấu trúc và ID trước khi đọc lại sản phẩm để dựng câu trả lời. Khi giá mới vượt ngân sách, tồn không còn phù hợp hoặc sản phẩm đã ngừng bán, kết quả bị loại.

## Quy tắc vận hành

Spring Security cho khách vãng lai gọi riêng POST chat. Giới hạn theo IP, tổng lượt và đồng thời giúp kiểm soát quota trong một tiến trình. Backend chặn các yêu cầu rõ ràng đòi lộ bí mật, đổi dữ liệu hoặc bỏ qua chỉ dẫn. Request Gemini chỉ có các trường catalog phục vụ chọn sản phẩm. Timeout, hết quota và lỗi xác thực có mã `ProblemDetail` để widget giữ câu hỏi và cho phép gửi lại.

Widget gửi tối đa ba câu hỏi gần nhất và năm ID sản phẩm, cùng ID nhóm so sánh, phụ kiện và thiết bị đang tư vấn nếu có. Backend xác minh lại với MySQL. Schema hiện hành đến V5, bao gồm quan hệ tương thích. Nova Assistant đọc catalog và quan hệ để tư vấn. Khi khách bấm thêm, API giỏ xử lý ghi dữ liệu riêng theo quyền CUSTOMER.

## Minh chứng cần đưa vào báo cáo

- Sơ đồ tuần tự trên và vai trò của từng lớp Backend.
- Bảng đối chiếu ID, giá, tồn và một số giá trị `specs` từ MySQL với đầu ra API.
- Ảnh trình duyệt có nhãn “Gemini qua Spring Boot” và trường hợp NovaMart chặn yêu cầu ngoài phạm vi thao tác.
- Phân biệt kết quả Maven dùng test double với kiểm thử khói Gemini thật. Ghi phạm vi 84 ca nghiệm thu, độ phủ catalog và giới hạn lỗi dịch vụ. [Tổng kết Giai đoạn 4](phase4/FINAL_TEST_SUMMARY.md).

## Phần bổ sung Giai đoạn 2

Khi có yêu cầu so sánh hoặc gợi ý phụ kiện, `AiChatService` chuyển sang `AiProductAdviceService`. `AiShoppingIntent` nhận diện các lượt so sánh, chọn thiết bị và tìm phụ kiện. Hai tên trong câu so sánh được phân giải độc lập qua `AiCatalogSearch`. Tên đầy đủ và SKU cho phép phân biệt các biến thể. Khi tên rút gọn vẫn khớp nhiều SKU, người dùng được yêu cầu làm rõ. Các lượt hỏi tiếp gửi ID nhóm so sánh, ID phụ kiện gần nhất và ID thiết bị đã chọn, sau đó Backend tra lại từ MySQL.

`AiComparisonFacts` ánh xạ khóa `products.specs` theo nhóm laptop hoặc điện thoại. Chẳng hạn, khóa “Bộ nhớ” đi vào RAM của laptop và vào lưu trữ của điện thoại. Giá trị hiển thị giữ nguyên dữ liệu gốc, với `null` ở các ô thiếu. Nếu khách hỏi RAM nào lớn hơn, Backend chỉ so dung lượng danh nghĩa khi dữ liệu đủ. Gemini chọn tiêu chí đáng chú ý và có thể chọn một mẫu đủ điều kiện để cân nhắc. Backend dựng nhận xét từ các dữ kiện có trong bảng.

V5 tạo `product_compatibility`. Một sản phẩm có thể xuất hiện trong nhiều dòng dưới vai trò thiết bị hoặc phụ kiện. Mỗi dòng là một cặp duy nhất, có trạng thái, chứng cứ, loại phụ kiện và điều kiện. `AiAccessoryCompatibility` chỉ đưa vào tập ứng viên những phụ kiện đủ căn cứ, đang bán, còn hàng và đáp ứng ngân sách. Sau khi Gemini chọn ID, Backend đọc lại quan hệ và catalog trước khi trả. Kết quả kiểm tra cặp không đủ căn cứ hoặc không tương thích nằm riêng trong `compatibilityChecks`.

Khi tự vẽ sơ đồ cho báo cáo, sinh viên có thể dùng các thành phần React, `AiController`, `AiChatService`, `AiProductAdviceService`, `AiCatalogSearch`, `AiAccessoryCompatibility`, `ProductRepository`, `ProductCompatibilityRepository`, MySQL và Gemini. Trong ERD, nối `products` tới `product_compatibility` hai lần bằng hai quan hệ 1–n, ghi rõ vai trò của mỗi khóa ngoại và khóa chính ghép.

[Nguồn thông số](PRODUCT_SPEC_SOURCES.md) · [Quy tắc tương thích](COMPATIBILITY_RULES.md).

## Phần bổ sung Giai đoạn 3

`ChatWidget` giữ dữ liệu hội thoại và dùng `AiMessageDetails` để hiển thị kết quả. Component nối ID trong bảng so sánh và quan hệ phụ kiện với sản phẩm đã xác minh trong response. Mỗi ô sử dụng giá trị Backend trả về. Ô thiếu hiện “Chưa có dữ liệu”. Gợi ý ưu tiên chỉ xuất hiện khi sản phẩm và ghi chú giải thích hợp lệ. Phụ kiện có điều kiện hiển thị điều kiện và nguồn trước các nút thao tác. Kết quả không tương thích hoặc thiếu căn cứ được trình bày trong khối kiểm tra riêng.

Khi khách bấm thêm, widget kiểm tra `canAddToCart` và gọi `useCustomerCartAction`. Khách vãng lai đi qua trang đăng nhập hiện có. CUSTOMER gọi store giỏ chung, gửi JWT cùng ID và số lượng 1 tới `POST /api/v1/cart/items`. Backend kiểm tra lại sản phẩm và cộng số lượng nếu đã có dòng. Response giỏ cập nhật biểu tượng giỏ và phản hồi trên thẻ. Khi giá tại thời điểm thêm đã đổi, widget hiển thị giá hiện hành nhận lại từ giỏ. Khóa theo ID chặn các lần bấm trùng trong lúc chờ.

Khi mô tả báo cáo, sinh viên có thể bổ sung luồng giữa `ChatWidget`, `AiMessageDetails`, `useCustomerCartAction`, `useAccountCart`, API giỏ và `cart_items`. Phân biệt thao tác tư vấn chỉ đọc với thao tác thêm giỏ do khách chủ động, cùng ca quyền ADMIN hoặc sản phẩm hết hàng. [Minh chứng browser Giai đoạn 3](phase3/PHASE3_BROWSER_EVIDENCE.md).

## Nghiệm thu Giai đoạn 4

Luồng hỏi Apple Watch cho iPhone ngay sau câu hỏi phụ kiện MacBook dưới 3 triệu đã tái hiện `502 AI_INVALID_RESPONSE`. Với lịch sử cũ, Gemini trả danh sách ID rỗng dù MySQL có cặp đủ điều kiện. Backend giới hạn lịch sử gửi tới Gemini theo thiết bị đã xác minh và ràng buộc schema vào tập ID phụ kiện của lượt hiện tại. Lượt kiểm tra lại qua Chrome trả ID 9 cho thiết bị ID 3 và giữ điều kiện iOS/watchOS.

So sánh ba laptop đã xác minh xử lý đúng hai SKU ASUS có chung tiền tố. Câu hỏi tiếp về dung lượng RAM dùng schema một tiêu chí. Các ô thiếu vẫn lấy từ MySQL dưới dạng `null`. Backend chỉ xếp hạng dung lượng danh nghĩa nếu đủ dữ liệu cho toàn bộ nhóm. [Tổng kết nghiệm thu](phase4/FINAL_TEST_SUMMARY.md).
