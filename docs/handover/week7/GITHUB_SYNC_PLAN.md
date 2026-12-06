# Kế hoạch đồng bộ GitHub sau khi được phép

Tài liệu này ghi kế hoạch ở Prompt 06. Kết quả thực hiện nằm trong [kiểm tra nhánh phát hành Tuần 7](RELEASE_VERIFICATION.md).

Đối chiếu chỉ đọc ngày 06/12/2026. `main` local và ref `origin/main` local ở `1954e4867a247c930d6324be8d7060da2bcb7caf`. `git ls-remote` xác nhận GitHub main hiện ở `833b174d6fec9242377d612e0b742e6c11756945`. Đã đọc cây tệp, cấu hình và các lớp đại diện tại commit remote cố định. Chỉ mục Git hiện trống. Thư mục Backend local đang untracked, Frontend có bản sửa và tệp mới sau nghiệm thu. [Cây Backend trên GitHub](https://github.com/DoDuggx/2310900025_K23CNT1_DOTIENDUNG_DATN/tree/833b174d6fec9242377d612e0b742e6c11756945/Backend/NovaMart_Backend).

## Khác biệt cần xử lý

| Hạng mục | Local đã nghiệm thu | GitHub main |
|---|---|---|
| Package và công nghệ | `vn.novamart`, Java 21, Spring Boot 3.5.14, Maven Wrapper | `com.novamart`, Java 21, Spring Boot 3.5.7, 49 tệp Backend |
| Quản lý lược đồ | Flyway V1–V5, Hibernate `validate` | Entity Hibernate, cấu hình mặc định `update`, seed bằng `SeedData` |
| Mô hình | 10 bảng nghiệp vụ với `product_compatibility`, voucher theo code và quy tắc | Thiết kế có `vouchers`. Chưa có bảng tương thích. |
| Vai trò | `ADMIN`, `CUSTOMER`; BCrypt và Spring Security JWT | `ADMIN`, `USER`; bộ JWT dựa JJWT |
| AI | Có context, structured output, kiểm ID, so sánh/phụ kiện và UI thêm giỏ, key qua header | Cùng route chat nhưng request chỉ dùng message. Chọn catalog top 10 theo đánh giá, có demo khi thiếu key, lưu lịch sử AI, key trong tham số URL. |
| Thanh toán | COD và `SIMULATED` qua API hiện hành, lưu lần thử và trạng thái | Luồng mô phỏng riêng và nhánh thông báo chưa cấu hình VNPay Sandbox. |
| Cấu hình local | DPAPI, `.env.example`, launcher và script nhập ẩn | `application.properties` dùng biến môi trường. Có giá trị mặc định của JWT và thông tin demo viết trong source. |

## Kết quả rà soát bí mật và dữ liệu xuất bản

- Rà danh sách tệp Git theo dõi và tệp chưa theo dõi có thể thêm, kiểm mẫu API key Gemini, JWT dạng token, private key và so khớp chính xác các giá trị DPAPI hiện hành trên tệp văn bản cục bộ. Không phát hiện các giá trị đang dùng trong tập đã quét. V2 chứa đúng 12 bcrypt hash fixture từ mật khẩu ngẫu nhiên đã loại bỏ, với tài khoản tắt khi seed. Bộ SQL chỉ cấu trúc không lấy dữ liệu các hàng. Kết quả quét theo mẫu có phạm vi hữu hạn và không chứng minh an toàn cho mọi tệp nhị phân hoặc toàn bộ lịch sử Git.
- **Rủi ro trên GitHub main.** Tại commit đã kiểm, `application.properties` có JWT secret mặc định không rỗng và `SeedData.java` có mật khẩu demo dạng literal. `GeminiService` truyền API key trong query URL, nên log tầng HTTP có thể giữ giá trị nếu chạy cấu hình đó. Các giá trị không được sao chép vào hồ sơ. Cần tránh công bố hoặc triển khai bản cũ làm bản nghiệm thu, và kiểm tra riêng nếu cấu hình này từng được dùng ngoài môi trường demo.
- `git check-ignore` xác nhận Frontend bỏ qua `.env`, `node_modules/`, `dist/` và log trong thư mục Frontend. Backend bỏ qua `.local/`, `.env`, `target/`, log và `config/application-local.yml`. Cả hai giữ `.env.example`. Repo hiện không có `.gitignore` cấp gốc. Ví dụ chưa được bảo vệ bởi rule hiện có gồm `src/main/resources/application-local.yml` trong Backend, `db-dump.sql`, `artifact.log`, `qa-artifacts/` ở gốc và `docs/evidence/week7.zip` trong Frontend. Dùng danh sách staging rõ ràng và rà theo đường dẫn trước khi chia sẻ.
- Ảnh, JSON smoke, log và tệp nén cũ cần kiểm riêng vì có thể ghi thông tin người nhận, tài khoản QA hoặc nội dung hội thoại. ZIP Prompt 06 chỉ chứa tài liệu, DDL và bản sao migration. Dữ liệu người nhận và giao dịch của MySQL không nằm trong ZIP.

## Danh sách dự kiến đưa vào commit

Đường dẫn bên dưới tính từ gốc repo. Prefix rút gọn chỉ dùng cho hai danh sách thư mục ngay dưới.

- `README.md` gốc.
- **Backend, 75 tệp local nguồn và hỗ trợ.** `Backend/NovaMart_Backend/` gồm `.env.example`, `.gitignore`, `.mvn/wrapper/maven-wrapper.properties`, `mvnw`, `mvnw.cmd`, `pom.xml`, `README.md`; ba script `Connect-MySql.ps1`, `Set-NovaMartGemini.ps1`, `Start-NovaMart.ps1`; các tệp `src/main/java/vn/novamart/**`, hai `application*.yml`, 5 tệp SQL trong `src/main/resources/db/**` và `src/test/java/vn/novamart/**`. Rà thêm các đường dẫn Backend trùng với remote khi chuẩn bị nhánh tích hợp.
- **Frontend đang thay đổi, trừ bằng chứng:** các tệp sau dưới `Frontend/NovaMart_Frontend/`.

```text
.env.example
README.md
docs/API_CONTRACT.md
src/App.jsx
src/components/ChatWidget.jsx
src/components/ProductCard.jsx
src/components/StoreFooter.jsx
src/components/StoreHeader.jsx
src/pages/AdminPage.jsx
src/pages/CartPage.jsx
src/pages/CheckoutPage.jsx
src/pages/ProductPage.jsx
src/services/aiService.js
src/services/apiClient.js
src/services/orderService.js
src/store/useCartStore.js
src/auth.css
src/commerce.css
src/components/AiMessageDetails.jsx
src/components/AuthSession.jsx
src/components/OrderDetails.jsx
src/components/novaAssistant.css
src/hooks/useCustomerCartAction.js
src/hooks/useOrderQuote.js
src/pages/AccountPage.jsx
src/pages/AdminOrders.jsx
src/pages/AuthPage.jsx
src/pages/OrdersPage.jsx
src/services/adminProductService.js
src/services/authService.js
src/store/useAccountCart.js
src/store/useAuthStore.js
```

- **Tài liệu.** `Frontend/NovaMart_Frontend/docs/evidence/week7/CHAPTER_4_AI.md`; `docs/handover/week7/` với 7 Markdown, `NOVAMART_SCHEMA_ONLY.sql` và 5 bản migration đã đối chiếu. Có thể chọn đưa các bảng kiểm thử và ảnh đã duyệt vào commit tài liệu riêng. Rà lại chúng trước khi quyết định xuất bản.
- **Loại khỏi staging.** `.local/`, tệp DPAPI, `.env*` có dữ liệu thật, credential, cài đặt cá nhân, thư mục dữ liệu MySQL, dump chứa bản ghi, `node_modules/`, `target/`, `dist/`, runtime JAR, log, Chrome profile, thư mục QA, tệp ZIP bàn giao, `docs/evidence/week7.zip`, tài liệu Word chứa dữ liệu cá nhân, ảnh/JSON chưa được duyệt.

## Trình tự đồng bộ đề xuất

1. Giữ bản sao nguồn đã xác minh trên D và lưu hash cho nguồn chuẩn bị đưa lên. Xác nhận lại SHA GitHub main và ghi nhận các thay đổi ngoài Backend.
2. Khi được phép thực hiện, dùng clone/worktree riêng và tạo nhánh tích hợp từ main GitHub. Đưa có chọn lọc bản local đã nghiệm thu vào cây nhánh. Với đường dẫn Backend đang trùng, chọn một bộ nguồn chuẩn `vn.novamart` cho module phát hành. Xem xét phần remote hữu ích độc lập, ví dụ cấu hình CI. Không chồng hai package ứng dụng để tránh hai sơ đồ và cơ chế seed cùng tồn tại trong build.
3. Trước commit, xem diff và danh sách staging theo đúng file, rà mật khẩu/default cũ, thông tin cá nhân và tệp bị lọt khỏi ignore. Giữ tách bạch dữ liệu bàn giao và cấu hình bí mật cục bộ.
4. Trên nhánh tích hợp, dựng MySQL thử nghiệm trống và chạy lại Flyway, Maven verify và Frontend build. Kiểm catalog, quyền, POST AI và thêm giỏ theo phạm vi nghiệm thu. So sánh với bản local trước khi mở PR.
5. Mở PR để xem xét chênh lệch và cập nhật main theo quy trình được phê duyệt. Hạn chế khả năng mất lịch sử bằng cách giữ backup local và tránh ghi đè main trực tiếp trong bước chuẩn bị.

[Trạng thái nghiệm thu và dữ liệu](FINAL_PROJECT_STATUS.md) · [Môi trường triển khai](SYSTEM_ENVIRONMENT_FINAL.md).
