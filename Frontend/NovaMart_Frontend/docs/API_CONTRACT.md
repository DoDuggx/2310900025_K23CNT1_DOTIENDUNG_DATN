# Hợp đồng API NovaMart Frontend ↔ Spring Boot

Base URL: `/api/v1`

| Method | Endpoint | Mục đích | Payload / tham số chính |
|---|---|---|---|
| GET | `/categories` | Danh sách danh mục | — |
| GET | `/products` | Danh sách, tìm kiếm, lọc, phân trang | `keyword`, `categoryId`, `brand`, `minPrice`, `maxPrice`, `page`, `size`, `sort` |
| GET | `/products/{id}` | Chi tiết sản phẩm theo ID | — |
| GET | `/products/by-slug/{slug}` | Chi tiết cho liên kết trực tiếp | — |
| GET | `/cart` | Giỏ hàng của tài khoản CUSTOMER | Trả `{items}` với giá, tồn, trạng thái bán và số lượng hiện tại |
| POST | `/cart/items` | Thêm hoặc cộng số lượng | `{productId, quantity}` |
| PUT | `/cart/items/{productId}` | Đặt số lượng | `{quantity}` |
| DELETE | `/cart/items/{productId}` | Bỏ sản phẩm khỏi giỏ | Trả giỏ đã cập nhật |
| POST | `/checkout/quote` | Báo giá | `{items: [{productId, quantity}], voucherCode}` |
| POST | `/orders` | Tạo đơn hàng | Header `Idempotency-Key` và thông tin bên dưới |
| GET | `/orders` | Lịch sử đơn của khách | `page`, `size` |
| GET | `/orders/{id}` | Chi tiết đơn của khách | — |
| POST | `/orders/{id}/cancel` | Hủy đơn đang chờ xác nhận | — |
| GET | `/payments/sepay/options` | Khả dụng của SePay Test Mode | `{enabled}` |
| GET | `/orders/{id}/sepay` | Đọc thông tin chuyển khoản và trạng thái lượt SePay | Chủ đơn CUSTOMER |
| POST | `/orders/{id}/sepay/retry` | Mở lượt mới khi mã SePay đã hết hạn | Chủ đơn CUSTOMER |
| POST | `/payments/sepay/webhook` | Nhận giao dịch tiền vào từ SePay | JSON gốc cùng `X-SePay-Timestamp` và `X-SePay-Signature` |
| POST | `/auth/register` | Tạo tài khoản CUSTOMER | `{fullName, email, password}` |
| POST | `/auth/login` | Đăng nhập và cấp JWT | `{email, password}` |
| GET | `/auth/me` | Hồ sơ của phiên đang dùng | Header `Authorization: Bearer <JWT>` |
| GET | `/admin/products` | Quản trị: danh sách sản phẩm | Yêu cầu role ADMIN |
| POST | `/admin/products` | Quản trị: thêm sản phẩm | DTO sản phẩm; yêu cầu role ADMIN |
| PUT | `/admin/products/{id}` | Quản trị: cập nhật sản phẩm | DTO sản phẩm; yêu cầu role ADMIN |
| DELETE | `/admin/products/{id}` | Quản trị: xóa/ngừng bán | Yêu cầu role ADMIN |
| GET | `/admin/orders` | Tìm và lọc đơn | `keyword`, `status`, `page`, `size` |
| GET | `/admin/orders/{id}` | Xem chi tiết đơn | Yêu cầu role ADMIN |
| PUT | `/admin/orders/{id}/status` | Cập nhật trạng thái đơn | `{status}` và role ADMIN |
| GET | `/admin/dashboard` | Thống kê đơn hàng | Tổng đơn, đơn chờ, đơn hoàn tất và doanh thu đơn hoàn tất |

## Catalog

- `GET /categories` trả mảng `{id, name}`. ID có thể là chuỗi hoặc số nguyên dương biểu diễn chính xác trong JavaScript. Dùng chuỗi cho ID Java vượt giới hạn này. `categoryId` trong bộ lọc và DTO sản phẩm tham chiếu cùng ID.
- `GET /products` trả trực tiếp `{content, totalElements, totalPages, number, size}`. `page` và `number` bắt đầu từ 0. `size` là kích thước trang. API chấp nhận nhiều khóa `sort` dạng `field,asc|desc` theo thứ tự ưu tiên. Giao diện dùng `price`, `createdAt`, `rating` và `id`. ID làm tiêu chí cuối để các trang ổn định khi giá trị sắp xếp trùng.
- Kết quả rỗng trả `200` với `content: []`, `totalElements: 0` và `totalPages: 0`. Khi yêu cầu vượt trang cuối nhưng vẫn có kết quả, giữ metadata đúng và trả `content: []` để giao diện điều hướng về trang hợp lệ.
- Hai endpoint chi tiết trả cùng DTO. `id` dùng cho định danh và giỏ hàng. `slug` duy nhất dùng cho liên kết storefront. Các trường chính là `id`, `slug`, `name`, `categoryId`, `price` nguyên không âm theo VND và `stockQty` nguyên không âm. Có thể bổ sung `brand`, `sku`, `image`, `gallery`, `description`, `specs`, `oldPrice`, `rating`, `reviewCount` và `createdAt`. Trả `404` khi sản phẩm không tồn tại.

## Xác thực và quản trị sản phẩm

- `POST /auth/register` trả HTTP `201` và `{id, fullName, email, role}`. Email được chuẩn hóa và kiểm tra duy nhất. Trùng email trả `409`. Vai trò đăng ký do Backend đặt thành `CUSTOMER`.
- `POST /auth/login` trả `200` với `{accessToken, expiresAt, user}`. Sai thông tin đăng nhập trả `401`. `GET /auth/me` trả cùng cấu trúc hồ sơ như đăng ký. JWT thiếu, sai chữ ký hoặc hết hạn trả `401`. Tài khoản đã xác thực nhưng thiếu quyền Admin nhận `403`. Token có thời hạn 30 phút. Backend kiểm tra tài khoản còn được bật và dùng vai trò hiện tại từ MySQL.
- Admin gửi cùng header Bearer. `GET /admin/products` trả mảng DTO sản phẩm, gồm cả bản ghi ngừng bán với `active: false`.
- `POST /admin/products` trả `201`, `PUT /admin/products/{id}` trả `200`. Cả hai nhận `name`, `slug`, `sku`, `brand`, `categoryId`, `price`, `stockQty`, `active` và các trường tùy chọn `oldPrice`, `image`, `gallery`, `description`, `specs`, `badge`. Giá nguyên VND và tồn kho nguyên đều không âm. `specs` là đối tượng JSON có giá trị văn bản hoặc số. Trùng SKU hoặc slug trả `409`.
- `DELETE /admin/products/{id}` đặt `active=false` và trả `204`. API catalog chỉ hiển thị sản phẩm đang bán. Bản ghi giữ nguyên ID để bảo toàn tham chiếu lịch sử. Có thể bật bán lại bằng `PUT`.

## Giỏ hàng, đơn hàng và thanh toán

Các endpoint giỏ hàng, báo giá, đơn hàng và thanh toán yêu cầu JWT của `CUSTOMER`. Khách chỉ xem hoặc thao tác với đơn của mình. Truy cập chi tiết hoặc hủy đơn của người khác trả `404`. Dữ liệu giỏ demo trên trình duyệt được dùng riêng trong chế độ demo.

`POST /checkout/quote` trả `{items, subtotal, discount, shipping, total, voucherCode}`. Backend tra giá, trạng thái bán và tồn kho từ MySQL. NOVA10 giảm 10% tối đa 1.000.000 đồng và TECH5 giảm 5%. Khoản giảm làm tròn đến đồng gần nhất, với phần lẻ 0,5 đồng được làm tròn lên. Phí giao hàng là 30.000 đồng nếu tiền hàng lớn hơn 0 và dưới 2.000.000 đồng, tính trước giảm giá. Sản phẩm thiếu hàng hoặc ngừng bán trả `409`. Mã không hợp lệ trả `400`.

`POST /orders` nhận payload sau. Bỏ qua `voucherCode` nếu khách chưa áp dụng mã. Backend xác nhận mã, giá và tồn kho, sau đó tính lại tổng tiền.

```json
{
  "recipientName": "Khách Demo",
  "recipientPhone": "0901234567",
  "recipientEmail": "customer@example.test",
  "shippingAddress": "123 Đường Ví Dụ",
  "note": "",
  "items": [{ "productId": "17", "quantity": 1 }],
  "paymentMethod": "SEPAY_TEST",
  "voucherCode": "NOVA10"
}
```

- Phương thức đặt hàng nhận `COD` hoặc `SEPAY_TEST`. Backend tính lại giá trong transaction, khóa dòng sản phẩm, trừ tồn kho và ghi đơn cùng các dòng sản phẩm. API trả `201` với `id`, `orderCode`, `status`, `paymentStatus`, `totalAmount` và chi tiết đơn. Gửi mới `SIMULATED` trả `400`. API đọc lịch sử vẫn trả giá trị đã lưu.
- `Idempotency-Key` dài 8–128 ký tự, gồm chữ, số, dấu gạch ngang hoặc gạch dưới. Cùng tài khoản, khóa và payload trả lại đơn đã tạo. Cùng khóa với payload khác trả `409`. CORS cho phép `Authorization`, `Content-Type` và `Idempotency-Key`.
- `GET /orders` và `GET /admin/orders` trả `{content, totalElements, number, size}`, với trang bắt đầu từ 0 và kích thước tối đa 100. Chi tiết đơn trả giá tại thời điểm đặt và lịch sử từng lần thanh toán.
- SePay cấp mã chuyển khoản cho tài khoản thử nghiệm. Trạng thái `PAID` được ghi sau khi webhook có HMAC hợp lệ và khớp lượt hiện hành, tài khoản nhận, số tiền, mã thanh toán và ID giao dịch. Hai route thanh toán mô phỏng cũ đã được gỡ khỏi Backend.
- Luồng Admin là `PENDING → CONFIRMED → SHIPPING → COMPLETED`. Có thể hủy từ `PENDING` hoặc `CONFIRMED`. Khách chỉ hủy được `PENDING`. Xác nhận đơn trực tuyến yêu cầu `PAID`. Hủy đơn hoàn tồn kho một lần và đóng giao dịch đang chờ. Đơn SePay đã thanh toán cần được đối soát trước khi hủy. COD chuyển sang `PAID` khi Admin hoàn tất đơn.

## Chat

`POST /api/v1/ai/chat` nhận JSON. Khách vãng lai có thể gọi đúng route POST này. Mặc định có 8 yêu cầu/phút theo IP, tối đa 12 yêu cầu/phút toàn tiến trình và 2 yêu cầu đồng thời.

```json
{
  "message": "Có phụ kiện nào tương thích với mẫu đó không?",
  "context": {
    "recentUserMessages": ["So sánh MacBook Pro và ASUS ROG Zephyrus G16", "Tôi chọn MacBook Pro"],
    "productIds": ["1", "2"],
    "comparisonProductIds": ["1", "2"],
    "deviceProductId": "1",
    "accessoryProductIds": []
  }
}
```

`message` bắt buộc, từ 1 đến 2.000 ký tự. `context` là tùy chọn, có tối đa 3 câu hỏi cũ (mỗi câu tối đa 2.000 ký tự) và 5 `productIds`. `comparisonProductIds` và `accessoryProductIds` tối đa 4 ID mỗi trường. `deviceProductId` lưu thiết bị được chọn. Các ID là chuỗi số nguyên dương. Backend đối chiếu MySQL và loại bản ghi không tồn tại hoặc đã ngừng bán.

| Trường phản hồi | Ý nghĩa |
|---|---|
| `reply` | Văn bản tiếng Việt dựng từ quyết định đã xác thực và dữ liệu MySQL hiện hành |
| `provider` | `gemini` khi sử dụng quyết định có cấu trúc của Gemini. `novamart` khi ứng dụng tự xác nhận tồn 0 hoặc tạo thông báo. |
| `status` | `answered`, `needs_clarification`, `no_matches`, `out_of_scope` hoặc `blocked` |
| `products` | Danh sách mục có `id`, `slug`, `name`, `image`, giá VND nguyên `price`, `stockQty` và `canAddToCart`. Sản phẩm được hỏi đích danh có thể trả tồn 0 và `canAddToCart: false`. |
| `comparison` | Có giá trị khi đối chiếu thành công. Gồm `productIds`, `rows`, `criteria`, `preferredProductId` có thể null, `notes` và `missingSpecs`. Mỗi hàng có `key`, `label`, và `values` theo ID. Ô thiếu giữ `null`, giá và tồn là số nguyên. |
| `accessories` | Các đề xuất mua đã xác minh. Mỗi mục có `deviceProductId`, `accessoryProductId`, `compatibilityStatus`, `reason`, `conditions` và `evidence` gồm hãng, model, URL và ngày đối chiếu. Hai ID có dữ liệu hiện hành trong `products`. |
| `compatibilityChecks` | Kết quả kiểm tra cặp được hỏi đích danh khi chưa thể đề xuất mua. Dùng cùng cấu trúc với `accessories` và có thể trả `unknown` hoặc `incompatible`. ID trong mục kiểm tra không cấp quyền thêm giỏ. |
| `conversation` | Khi hướng tư vấn thay đổi, trả `deviceProductId` đã xác minh hoặc `null` nếu cần chọn lại một thiết bị. `conversation: null` dùng cho luồng chat cơ bản. |

So sánh kỹ thuật nhận 2–4 laptop hoặc 2–4 điện thoại. Nếu tên rút gọn khớp nhiều biến thể, Nova yêu cầu tên đầy đủ hoặc SKU. Hai phụ kiện đã tư vấn có thể đối chiếu theo giá. Tên, thông số, tồn kho, giá và kết luận dựa trên dữ liệu hiện hành. Chỉ đề xuất mua phụ kiện `compatible` hoặc `conditional` có nguồn và điều kiện rõ, còn bán, còn hàng và trong ngân sách nếu có.

Backend ưu tiên SKU trùng đầy đủ khi các biến thể dùng chung tiền tố. Với câu hỏi riêng về giá hoặc xếp dung lượng RAM có dữ kiện, Gemini chỉ chọn khóa tiêu chí tương ứng. Với phụ kiện, schema Gemini ràng buộc một đến bốn ID trong tập đã xác minh. Khi câu hỏi nêu một thiết bị khác thiết bị đã xác minh trong context, Backend gửi tập phụ kiện của thiết bị mới và bỏ các câu cũ khỏi payload Gemini của lượt đó. Ngân sách được áp ở Backend theo câu hiện tại hoặc khi người dùng yêu cầu dùng ngân sách đã nêu. Backend kiểm tra quyết định Gemini rồi đọc lại giá, tồn kho và quan hệ tương thích trước khi trả response.

Widget Giai đoạn 3 liên kết `comparison.productIds`, `accessories.deviceProductId` và `accessories.accessoryProductId` với dữ liệu thẻ trong `products`. Chỉ phản hồi `answered` có sản phẩm hợp lệ mới hiển thị thẻ mua hàng. Ô so sánh `null` hiển thị “Chưa có dữ liệu”. `compatibilityChecks` hiển thị cảnh báo và nguồn tham khảo, không mở thao tác mua.

Khi khách bấm **Thêm vào giỏ**, widget dùng store giỏ chung và gửi `POST /cart/items` với JWT CUSTOMER và payload `{ "productId": "1", "quantity": 1 }`. Giỏ cập nhật từ response của Backend. Backend xác thực lại trạng thái bán và tồn kho, lấy giá hiện hành từ MySQL và cộng thêm một vào số lượng dòng đã có. Widget giữ cuộc hội thoại sau khi thêm, chỉ báo thành công khi store nhận lại dòng giỏ đã cập nhật. Khi mất quyền hoặc mạng lỗi, widget hiển thị trạng thái và giữ kết quả tư vấn.

| HTTP | `ProblemDetail.code` |
|---|---|
| 400 | `AI_INVALID_REQUEST`, có thể có `fieldErrors` |
| 429 | `AI_RATE_LIMITED` và header `Retry-After` |
| 502 | `AI_INVALID_RESPONSE`, gồm trường hợp Gemini chọn ID ngoài tập ứng viên |
| 503 | `AI_NOT_CONFIGURED`, `AI_UPSTREAM_AUTH`, `AI_MODEL_UNAVAILABLE`, `AI_UPSTREAM_LIMIT` hoặc `AI_UNAVAILABLE` |
| 504 | `AI_TIMEOUT` |

Lỗi giới hạn upstream có thể kèm `Retry-After` nếu Gemini cung cấp giá trị hợp lệ. Lời đáp ngoài phạm vi hoặc bị chặn là phản hồi nghiệp vụ HTTP 200.

Model bản nghiệm thu là `gemini-3.5-flash-lite`. `ChatWidget` giữ ngữ cảnh trong state React và gửi lại qua request. Endpoint chat đọc catalog và quan hệ tương thích, trả kết quả trực tiếp. Thao tác ghi giỏ đi qua endpoint commerce riêng. [Kiến trúc và luồng V7](../../../docs/handover/final/ARCHITECTURE_V7.md).

## Lỗi HTTP

- `400` hoặc `422` dùng cho lỗi validation. Có thể trả `{ "fieldErrors": { "recipientEmail": "Email chưa hợp lệ." } }` để gắn lỗi vào trường tương ứng.
- `401` yêu cầu đăng nhập, `403` báo thiếu quyền, `404` báo tài nguyên không tồn tại, `409` báo xung đột và `500` báo sự cố hệ thống. API thật trả lỗi hoặc danh sách rỗng đúng trạng thái. Giao diện chỉ dùng dữ liệu demo khi chế độ demo được bật.

## Quy tắc tích hợp

1. Giá, tồn kho và tổng tiền phải được backend tính/kiểm tra lại; không tin dữ liệu gửi từ trình duyệt.
2. `VITE_API_BASE_URL` chỉ chứa URL công khai của API. Không đưa Gemini API Key hoặc thông tin cổng thanh toán vào front-end.
3. Gemini API được gọi từ Spring Boot với tập ứng viên giới hạn. Backend dựng lại dữ kiện, giới hạn tiêu chí và ID theo MySQL, rồi xác minh lại trước khi trả. Widget giữ ngữ cảnh ngắn để hỗ trợ lượt sau.
4. Giao dịch SePay chỉ dùng môi trường Test Mode và do webhook đã xác minh chốt kết quả.
5. Các endpoint `/admin/**` phải yêu cầu xác thực và role `ADMIN` ở Spring Security.

## Lưu ý khớp lược đồ Chương 3

MySQL chính có 10 bảng nghiệp vụ và một bảng kỹ thuật Flyway. Lịch sử migration gồm V1–V5 và V7. `products` lưu thương hiệu, ảnh, thông số, giá và tồn kho. `orders` lưu phương thức thanh toán với CHECK bổ sung `SEPAY_TEST` và cặp trường idempotency. `payments` lưu mỗi lượt giao dịch với khóa duy nhất `(provider, transaction_ref)` và ID giao dịch SePay nullable, duy nhất khi có giá trị. `product_compatibility` lưu cặp sản phẩm, trạng thái, điều kiện và nguồn chứng cứ. [Danh mục API V7](../../../docs/handover/final/API_INVENTORY_V7.md) · [ERD và ràng buộc](../../../docs/handover/final/ERD_V7.md).
