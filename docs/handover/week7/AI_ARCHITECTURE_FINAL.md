# Kiến trúc Nova Assistant đã xác minh

Bản nghiệm thu chạy React 19 và Spring Boot 3.5.14, package `vn.novamart`. Endpoint `POST /api/v1/ai/chat` nhận `application/json`. Spring Security cho cả khách vãng lai gọi endpoint này. Cấu hình DPAPI hiện lưu model `gemini-3.5-flash-lite`, trùng mặc định Backend và model đã qua nghiệm thu Giai đoạn 4.

## Thành phần và trách nhiệm

| Vị trí | Thành phần | Trách nhiệm |
|---|---|---|
| `vn.novamart.controller` | `AiController` | Gắn route, Bean Validation và giới hạn theo IP do servlet cung cấp |
| `vn.novamart.dto` | `AiChatDtos`, `ProductResponse` | Hợp đồng chat và dữ liệu catalog |
| `vn.novamart.service` | `AiRequestLimiter`, `AiInputPolicy` | Giới hạn lượt và số request đang xử lý. Chuẩn hóa và lọc các mẫu yêu cầu sai phạm vi, bí mật, dữ liệu cá nhân và thao tác ghi |
| `vn.novamart.service` | `AiChatService`, `AiCatalogSearch` | Điều phối, tìm ứng viên, giải ngân sách, xác minh đầu ra và dựng thẻ/văn bản từ catalog |
| `vn.novamart.service` | `AiShoppingIntent`, `AiProductAdviceService`, `AiComparisonFacts`, `AiAccessoryCompatibility` | Nhận diện so sánh, phụ kiện và chọn thiết bị. Đối chiếu thông số và quan hệ cho đúng mẫu |
| `vn.novamart.repository` | `ProductRepository`, `ProductCompatibilityRepository` | Đọc `products` qua JPA Specification và đọc bảng tương thích qua `JdbcClient` với tham số |
| `vn.novamart.integration.gemini` | `GeminiClient`, `GeminiProperties` | Gọi HTTPS `generateContent`, áp schema, giải mã và kiểm định JSON, ánh xạ sự cố upstream |
| `vn.novamart.security` và `exception` | `SecurityConfig`, `AiException`, `ApiExceptionHandler` | Quyền truy cập, mã lỗi `ProblemDetail` và `Retry-After` |
| Frontend | `ChatWidget.jsx`, `AiMessageDetails.jsx`, `aiService.js` | Gửi context, giữ câu hỏi và kết quả, hiển thị thẻ và bảng |
| Frontend và API giỏ | `useCustomerCartAction`, `useCartStore`, `useAccountCart`, `CommerceController`, `CartService`, `CommerceRepository` | Kiểm phiên, thực thi thao tác thêm giỏ riêng theo JWT CUSTOMER, cập nhật giỏ MySQL và đồng bộ lại UI |

## Request và response

```json
{
  "message": "Có phụ kiện nào tương thích với mẫu đó không?",
  "context": {
    "recentUserMessages": ["Tôi chọn MacBook Pro 14 M4 Pro"],
    "productIds": ["1"],
    "comparisonProductIds": [],
    "accessoryProductIds": [],
    "deviceProductId": "1"
  }
}
```

`message` khác rỗng, tối đa 2.000 ký tự. Context tùy chọn, tối đa 3 câu hỏi cũ, mỗi câu tối đa 2.000 ký tự, tối đa 5 ID sản phẩm và 4 ID cho mỗi nhóm so sánh hoặc phụ kiện. ID gửi dạng chuỗi số nguyên dương, tối đa 19 chữ số và được giải về `long` khi xử lý.

| Trường response | Nội dung |
|---|---|
| `reply` | Văn bản do Backend dựng từ trạng thái và dữ kiện đã xác minh |
| `provider` | `gemini` khi dùng quyết định upstream, `novamart` cho kết quả nghiệp vụ tạo cục bộ |
| `status` | `answered`, `needs_clarification`, `no_matches`, `out_of_scope`, `blocked` |
| `products[]` | `id`, `slug`, `name`, `image`, `price` VND, `stockQty`, `canAddToCart` |
| `comparison` | Nullable. Có `productIds`, `rows[]` chứa `key/label/values` theo ID, `criteria`, `preferredProductId` nullable, `notes`, `missingSpecs` với `productId/keys` |
| `accessories[]` | Cặp có thể đề xuất mua. Có `deviceProductId`, `accessoryProductId`, `compatibilityStatus`, `reason`, `conditions`, `evidence` với `publisher/model/url/accessedOn` |
| `compatibilityChecks[]` | Các cặp được hỏi đích danh nhưng chưa thể đề xuất. Dùng cấu trúc như `accessories[]` |
| `conversation` | Nullable. Nếu có, chứa `deviceProductId` đã xác minh hoặc null khi cần chọn lại |

## Từ MySQL đến Gemini và quay lại

1. Backend xác thực payload, giới hạn mặc định 8 lượt/phút/IP, 12 lượt/phút toàn tiến trình, 2 request đồng thời. `AiInputPolicy` xử lý câu hỏi và lọc lượt cũ không phù hợp. Term khớp theo tên, SKU, hãng, danh mục hoặc nhu cầu. `AiCatalogSearch` chọn ứng viên đang bán theo dữ kiện và ngân sách VND. Luồng chung mặc định tối đa 8 ứng viên, giữ trường hợp hỏi đúng mẫu hết hàng để báo tồn 0.
2. `GeminiClient` gửi `systemInstruction` riêng, câu hỏi và dữ liệu catalog trong phần `contents` dưới dạng JSON. Luồng chung gửi ID, SKU, tên, nhóm, hãng, giá, tồn, thông số theo allowlist, giới hạn giá, ID đích danh và lịch sử ngắn. Không chuyển thông tin tài khoản/đơn từ CSDL. Một số dữ liệu đầu vào người dùng vẫn được chuyển sang dịch vụ Gemini.
3. Gemini chọn `status/focus/productIds` cho luồng chung, hoặc `criteria/preferredProductId/accessoryProductIds` cho so sánh và phụ kiện. Khóa truy cập nằm trong header HTTPS `x-goog-api-key`. Structured output dùng `responseJsonSchema`, `application/json` và mặc định tối đa 768 token đầu ra. Backend sở hữu quyền truy vấn và mọi quyết định ghi dữ liệu.
4. `GeminiClient` đọc tối đa 65.536 byte, yêu cầu `finishReason=STOP`, bỏ mảnh thought, từ chối JSON hỏng, trường lạ, danh sách quá giới hạn và ID trùng, và chỉ nhận dạng dữ liệu mong đợi. Service đối chiếu các ID với danh sách đã cung cấp, tải lại giá, tồn và trạng thái ngay trước khi dựng câu trả lời. `canAddToCart` yêu cầu sản phẩm đang bán và tồn dương.

## So sánh, phụ kiện và ngữ cảnh

- So sánh 2–4 thiết bị cùng nhóm laptop hoặc điện thoại. Ưu tiên trùng SKU đầy đủ, hỏi lại với tên mơ hồ. `AiComparisonFacts` chuẩn hóa khóa trong `products.specs`, tách RAM khỏi lưu trữ theo nhóm, giữ ô thiếu là null. Gemini chọn tiêu chí hợp lệ, có thể chọn ID gợi ý khi có nhu cầu đủ căn cứ. Backend dựng các hàng, ghi chú và so sánh định lượng từ MySQL. So giá hoặc xếp dung lượng RAM có dữ kiện sử dụng schema một tiêu chí. Giá thấp nhất và RAM danh nghĩa được xác định bằng dữ liệu hiện có.
- Phụ kiện được đọc theo `device_product_id`, ghép với catalog đang bán, lọc loại, tồn dương, ngân sách và nguồn. `conditional` còn yêu cầu điều kiện có nội dung. `incompatible` và `unknown` được trình bày ở khối kiểm tra khi thích hợp. Gemini chỉ được chọn 1–4 ID trong tập đủ điều kiện của lượt đó. Backend xác minh lần nữa rồi dựng lý do, điều kiện, nguồn từ quan hệ.
- Widget giữ hội thoại trong state React trong phiên của giao diện và gửi các ID để tra lại. Các lượt hỏi tiếp có thể dùng thiết bị đã chọn, nhóm so sánh hoặc phụ kiện gần nhất. Lượt nêu thiết bị khác bỏ lịch sử thiết bị cũ khỏi payload Gemini. Ngân sách đến từ câu hiện tại hoặc lượt trước khi người dùng đề cập lại ngân sách. MySQL có bảng `ai_consultations` nhưng luồng này không ghi lịch sử vào bảng.
- Thao tác giỏ bắt đầu khi người dùng bấm nút. Khách vãng lai chuyển đến đăng nhập, ADMIN không có quyền ghi giỏ. CUSTOMER gọi `POST /api/v1/cart/items` kèm JWT, ID và số lượng 1. Backend xác thực giá/tồn hiện tại và cập nhật `carts`/`cart_items`. UI khóa nút theo ID khi request đang xử lý và dùng response giỏ để cập nhật số lượng, trạng thái và giá.

## Ứng xử lỗi và giới hạn

| Tình huống | HTTP và mã ứng dụng |
|---|---|
| Payload không hợp lệ | 400 `AI_INVALID_REQUEST` |
| Hạn mức tại NovaMart | 429 `AI_RATE_LIMITED`, có `Retry-After` |
| Output không xác minh được | 502 `AI_INVALID_RESPONSE` |
| Thiếu cấu hình, lỗi key, model, quota, kết nối | 503 `AI_NOT_CONFIGURED`, `AI_UPSTREAM_AUTH`, `AI_MODEL_UNAVAILABLE`, `AI_UPSTREAM_LIMIT`, `AI_UNAVAILABLE`. Quota upstream có thể kèm `Retry-After`. |
| Hết thời gian chờ | 504 `AI_TIMEOUT`. Mặc định kết nối 3 giây, đọc 15 giây. |
| Ngoài phạm vi hoặc yêu cầu bị chặn | HTTP 200 với trạng thái nghiệp vụ tương ứng |

Hệ thống xem câu người dùng, lịch sử và text catalog là dữ liệu không đáng tin. Lọc mẫu, allowlist trường, system instruction tách riêng, schema, kiểm ID và phân quyền giảm bề mặt prompt injection. Phạm vi kiểm thử hữu hạn. Widget giữ bản nháp và báo lỗi dịch vụ để khách thử lại. Mẫu hội thoại demo chạy khi cấu hình Frontend bật chế độ offline riêng. Bản nghiệm thu dùng API thật. Kết quả phụ thuộc độ phủ thông số, bảy quan hệ tương thích, kết nối và quota Gemini. Rate limit là bộ nhớ từng tiến trình và lịch sử chat phục vụ ngữ cảnh ngắn.

[Thông tin hiệu đính báo cáo](REPORT_CORRECTIONS.md) · [Môi trường và cách chạy](SYSTEM_ENVIRONMENT_FINAL.md).
