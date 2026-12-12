# NovaMart Backend

Backend chạy bằng Java 21, Spring Boot 3.5.14 và MySQL 8.0 với Maven Wrapper 3.9.11. Nova Assistant gọi Gemini qua Spring RestClient và sử dụng dữ liệu catalog từ MySQL.

[Hướng dẫn cài đặt và khởi động](../../docs/handover/week7/SYSTEM_ENVIRONMENT_FINAL.md) · [Lược đồ MySQL cuối cùng](../../docs/handover/week7/DATABASE_SCHEMA_FINAL.md) · [Quan hệ cho ERD](../../docs/handover/week7/DATABASE_RELATIONSHIPS.md).

## Chuẩn bị database

Kết nối MySQL bằng tài khoản có quyền xem schema. Tùy chọn `-p` yêu cầu mật khẩu qua prompt. Có thể thay đường dẫn bằng vị trí MySQL CLI trên máy.

```powershell
& 'C:/Program Files/MySQL/MySQL Server 8.0/bin/mysql.exe' --default-character-set=utf8mb4 -h 127.0.0.1 -u root -p
```

Trong phiên MySQL, kiểm tra trước khi chạy ứng dụng.

```sql
SELECT SCHEMA_NAME FROM INFORMATION_SCHEMA.SCHEMATA WHERE SCHEMA_NAME = 'novamart_db';
SELECT TABLE_NAME FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA = 'novamart_db';
```

Nếu schema chưa có, tạo schema và cấp quyền trên riêng `novamart_db.*` cho tài khoản dự án. Tài khoản chạy Flyway cần quyền DDL và DML trên schema này. Tạo tài khoản và đặt mật khẩu qua công cụ MySQL cục bộ. Không dùng tài khoản root chạy ứng dụng.

```sql
CREATE DATABASE IF NOT EXISTS novamart_db CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
```

Nếu schema đã có bảng, kiểm tra nội dung và lịch sử Flyway trước khi chạy. Flyway từ chối khởi tạo schema có bảng nhưng thiếu lịch sử Flyway. Hibernate chỉ xác thực lược đồ, Flyway clean bị vô hiệu hóa và ứng dụng không tự baseline.

## Chạy trên Windows

Chạy từ thư mục `Backend/NovaMart_Backend` với `JAVA_HOME` trỏ tới JDK 21. Cấu hình ứng dụng và hai tài khoản demo được mã hóa bằng Windows DPAPI trong `.local/` của người dùng Windows hiện tại. Git bỏ qua thư mục này. Các tên biến môi trường nằm trong `.env.example`.

Chỉ khi chưa có cấu hình cục bộ, dùng lệnh dưới đây để kiểm tra schema và cấp quyền ứng dụng. Script yêu cầu mật khẩu root qua prompt ẩn, kiểm tra bảng đang có trước khi tạo schema và cấp quyền trong `novamart_db.*`. Script cũng yêu cầu hai mật khẩu demo riêng. Với schema có bảng mà chưa có lịch sử Flyway, dừng để kiểm tra thủ công. Nếu tài khoản ứng dụng đã có, script yêu cầu mật khẩu đang dùng.

```powershell
& ([ScriptBlock]::Create((Get-Content -Raw -Encoding UTF8 .\scripts\Connect-MySql.ps1)))
```

Đóng gói ứng dụng và chạy Backend trên cổng 8080. Maven mặc định chạy unit test và MockMvc, bao gồm test double của Gemini.

```powershell
.\mvnw.cmd -v
.\mvnw.cmd -B -ntp verify
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\Start-NovaMart.ps1
```

Script sao chép JAR vào `.local/` và chạy bằng Java 21. Maven có thể build lại trên Windows trong khi bản đang chạy giữ tệp riêng. Có thể chạy thủ công bằng `java -jar target/novamart-backend-0.1.0-SNAPSHOT.jar` sau khi cấu hình các biến môi trường. `NOVAMART_JWT_SECRET` là chuỗi Base64 mã hóa ít nhất 32 byte ngẫu nhiên.

Profile `dev` chạy seed V2. Khi hai mật khẩu demo được cung cấp, Backend bật tài khoản `admin@novamart.example` và `customer1@novamart.example` nếu chúng còn bị vô hiệu hóa. Khởi động lại giữ nguyên mật khẩu của tài khoản đã bật. Kiểm thử tích hợp tạo bản ghi riêng và vô hiệu hóa tài khoản hoặc ngừng bán sản phẩm sau kiểm thử.

Để chạy cả kiểm thử có ghi dữ liệu, chuẩn bị schema riêng tên `novamart_test` hoặc `novamart_test_…` trên MySQL local. Truyền mật khẩu thử nghiệm qua biến `NOVAMART_TEST_DB_PASSWORD` từ cơ chế lưu bí mật cục bộ. Cổng ví dụ dưới đây dành cho một phiên MySQL thử nghiệm.

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\Start-NovaMart.ps1 -Verify -TestDbUrl 'jdbc:mysql://127.0.0.1:33070/novamart_test' -TestDbUser 'novamart_test_user'
```

## Cấu hình Gemini

Chạy script một lần bằng tài khoản Windows sẽ khởi động Backend. Dán key trong prompt ẩn. Script lưu bản mã DPAPI vào `.local/gemini.dpapi.json`, ngoài Git. `Start-NovaMart.ps1` tự nạp key cho tiến trình Java ở những lần sau. Trên môi trường triển khai khác, cấu hình `GEMINI_API_KEY` qua kho bí mật của Backend.

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\Set-NovaMartGemini.ps1
```

`GEMINI_MODEL` cho phép chọn model; mặc định là `gemini-3.5-flash-lite`. `.env.example` liệt kê timeout kết nối/đọc, giới hạn ứng viên, output token, tần suất theo IP và giới hạn chung. Spring đọc các biến từ môi trường tiến trình. Frontend dùng các biến `VITE_*` chỉ cho URL công khai và chế độ chạy. API chat sử dụng `ProblemDetail` khi Gemini chưa được cấu hình hoặc gặp lỗi. [Tạo key trên Google AI Studio](https://aistudio.google.com/apikey) · [Gemini structured outputs](https://ai.google.dev/gemini-api/docs/structured-output)

## Kiểm tra API và Frontend

| GET dưới `/api/v1` | Chức năng |
|---|---|
| `/categories` | ID, tên, ảnh và số sản phẩm đang bán |
| `/products` | Tìm trong tên, hãng, SKU. Lọc theo danh mục, hãng chính xác và khoảng giá bao gồm hai cận. |
| `/products/{id}` | Chi tiết sản phẩm theo ID |
| `/products/by-slug/{slug}` | Chi tiết sản phẩm cho liên kết trực tiếp |

Danh sách mặc định `page=0`, `size=8`, tối đa 100 sản phẩm/trang. Ví dụ lọc và truyền nhiều điều kiện sắp xếp:

```powershell
Invoke-RestMethod 'http://localhost:8080/api/v1/products?categoryId=phone&size=2&sort=price,desc&sort=id,asc'
```

Trong một terminal khác, tại thư mục Frontend, chạy Vite với biến môi trường chỉ áp dụng cho phiên kiểm tra.

```powershell
$env:VITE_API_BASE_URL = 'http://localhost:8080/api/v1'
$env:VITE_DEMO_MODE = 'false'
try {
    npm.cmd run dev -- --strictPort
} finally {
    Remove-Item Env:VITE_API_BASE_URL, Env:VITE_DEMO_MODE -ErrorAction SilentlyContinue
}
```

Mở `http://localhost:5173` để kiểm tra catalog, xác thực và giỏ hàng của bản chính. Với nhánh SePay, chạy QA bằng `scripts/Start-SePayQA.ps1` từ thư mục gốc. Dùng tài khoản CUSTOMER để đặt đơn COD hoặc SePay Test Mode, rồi dùng ADMIN để xem và duyệt đơn. SePay chốt thanh toán bằng webhook đã xác minh. [Hướng dẫn QA](../../Frontend/NovaMart_Frontend/docs/evidence/week8/sepay/SEPAY_HANDOVER.md)

## Đối chiếu báo cáo Chương 3

Repository có bản tóm tắt ERD trong README Frontend và `docs/API_CONTRACT.md`. Sau V5 có mười bảng nghiệp vụ và bảng kỹ thuật `flyway_schema_history`.

| Bảng | Các trường và ràng buộc cần ghi vào báo cáo | Seed dev |
|---|---|---:|
| `users` | Email duy nhất, `password_hash`, `enabled`, vai trò `CUSTOMER` hoặc `ADMIN`, thời điểm tạo | 12 |
| `categories` | ID chuỗi khớp Frontend, tên duy nhất, ảnh đại diện và thứ tự hiển thị | 12 |
| `products` | SKU và slug duy nhất, hãng, giá cũ, ảnh, gallery JSON, specs JSON, điểm đánh giá, số lượt đánh giá, nhãn, trạng thái bán và thời điểm tạo. Giá VND nguyên, tồn kho và số lượt đánh giá không âm. | 16 |
| `carts` | Một giỏ trên mỗi user, mốc cập nhật | 0 |
| `cart_items` | Một dòng cho mỗi cặp giỏ và sản phẩm, số lượng dương | 0 |
| `orders` | Mã đơn duy nhất, FK user có thể null khi tài khoản bị xóa. Tạo đơn qua API cần CUSTOMER. Đơn lưu thông tin người nhận, ghi chú, mã ưu đãi, tiền hàng, giảm giá, phí giao, tổng tiền, phương thức và trạng thái. | 0 |
| `order_items` | Lưu tên, SKU và giá tại thời điểm đặt, số lượng dương | 0 |
| `payments` | Mã tham chiếu duy nhất theo nhà cung cấp, số tiền, trạng thái và mốc thanh toán | 0 |
| `ai_consultations` | Cấu trúc lưu tư vấn với user tùy chọn, câu hỏi, câu trả lời, nguồn và mốc tạo. Luồng AI hiện xử lý trực tiếp và không ghi vào bảng này. | 0 |
| `product_compatibility` | Khóa chính ghép từ hai khóa ngoại về `products`, vai trò thiết bị và phụ kiện. Có nhóm phụ kiện, trạng thái, lý do, điều kiện JSON và nguồn JSON. | 7 |

Seed phát triển giữ 10 sản phẩm gốc và thêm 6 sản phẩm minh họa dùng lại ảnh từ Frontend, có một sản phẩm hết hàng. Có 1 tài khoản `ADMIN` và 11 `CUSTOMER`. V2 tạo các tài khoản ở trạng thái vô hiệu hóa với BCrypt cost 12. Profile dev có thể bật hai tài khoản demo với mật khẩu đặt cục bộ ở lần đầu.

ID sản phẩm trong MySQL là `BIGINT` và được trả dưới dạng chuỗi. API chi tiết trả cùng DTO cho ID và slug. Danh mục dùng mã chuỗi. `product_compatibility` dùng PK ghép từ hai ID sản phẩm. Các FK được tạo ở V1 và V5. [Cột, khóa, mặc định và CHECK đã đối chiếu](../../docs/handover/week7/DATABASE_SCHEMA_FINAL.md).

## Thay đổi Chương 3 ở giai đoạn 2

- V3 thêm `ck_users_role_canonical` phân biệt hoa thường để MySQL chỉ chấp nhận `CUSTOMER` và `ADMIN`. Cột và khóa ngoại từ V1 được giữ nguyên.
- Đăng ký ghi `users` với BCrypt cost 12 và luôn cấp `CUSTOMER`. JWT HS256 kiểm tra chữ ký, hạn 30 phút, issuer và audience. Backend nạp trạng thái và vai trò hiện tại từ MySQL. Frontend giữ phiên trong sessionStorage của tab và xóa khi đăng xuất, hết hạn hoặc nhận 401.
- DELETE sản phẩm là ngừng bán qua `products.active=false`. Mã sản phẩm, khóa ngoại và dữ liệu liên quan được giữ. Catalog công khai chỉ trả sản phẩm đang bán.
- JWT hiện có thời hạn cố định 30 phút và đăng xuất xóa phiên ở trình duyệt.

## Thay đổi Chương 3 ở giai đoạn 3

- V4 thêm khóa idempotency theo tài khoản, hash yêu cầu và index phục vụ tra cứu đơn cùng các lần thanh toán. Ràng buộc phương thức bổ sung `SIMULATED`. Chín bảng nghiệp vụ được giữ nguyên.
- Giỏ khách lưu trong `carts` và `cart_items`. Backend kiểm tra giá và tồn kho trước khi báo giá và khi tạo đơn. Transaction khóa dòng tài khoản và sản phẩm, ghi giá theo thời điểm đặt vào `order_items` và chỉ trừ tồn khi tạo đơn mới.
- `orders.status` theo luồng xử lý đơn. `payments.status` ghi trạng thái mỗi lượt thanh toán. Đơn đang chờ giữ tồn đến khi được hủy hoặc xử lý tiếp. Hủy hợp lệ hoàn tồn một lần và đóng giao dịch đang chờ hoặc ghi hoàn tiền mô phỏng khi đã thanh toán.
- Chương 4 có thể dùng các ảnh 07–14 và bảng kết quả trong `Frontend/NovaMart_Frontend/docs/evidence/week6`. Mô tả luồng Gemini nằm trong [minh chứng tuần 7](../../Frontend/NovaMart_Frontend/docs/evidence/week7/CHAPTER_4_AI.md).
