# Nghiệm thu NovaMart Tuần 7 — Giai đoạn 4

Ngày 06/12/2026, giờ Việt Nam. Phiên bản local dùng package `vn.novamart`. **84/84 ca nghiệp vụ đạt theo tiêu chí cuối**, trong đó có ca dùng minh chứng Giai đoạn 2–3 kết hợp kiểm thử tự động trên bản hiện tại. Các lần lỗi trước sửa được giữ trong hồ sơ. Maven verify **72/72** và Frontend build thành công. Hệ thống chính đang chạy ở cổng 5173, 8080 và 3306.

## Bốn nhóm kiểm thử

| Nhóm | Pass | Fail | Not Run | Blocked | Chi tiết |
|---|---:|---:|---:|---:|---|
| Xác thực và phân quyền | 10 | 0 | 0 | 0 | [Bảng AUTH](FINAL_AUTH_TEST_CASES.md) |
| Mua hàng và quản trị | 18 | 0 | 0 | 0 | [Bảng SHOP](FINAL_SHOP_TEST_CASES.md) |
| Thanh toán COD và mô phỏng | 8 | 0 | 0 | 0 | [Bảng PAY](FINAL_PAYMENT_TEST_CASES.md) |
| AI Shopping Assistant | 48 | 0 | 0 | 0 | [Bảng AI](FINAL_AI_TEST_CASES.md) |
| **Tổng** | **84** | **0** | **0** | **0** | |

Số ca nghiệp vụ bao gồm kiểm chứng chéo. Maven chạy 68 bài đã có và 4 bài hồi quy mới. Kết quả cuối 72 chạy, 0 lỗi, 0 thất bại, 0 bỏ qua. Unit kiểm chính sách và ràng buộc dữ liệu, MockMvc kiểm xác thực và request, integration test đọc/ghi MySQL QA, API bổ sung quyền sở hữu, giỏ và chống lặp thanh toán. Chrome xác minh thao tác người dùng. Gemini thật kiểm chính xác dữ liệu và hội thoại. Timeout, HTTP 429 và JSON hỏng dùng test double, HTTP 503 dùng fixture Chrome. [Minh chứng browser](FINAL_BROWSER_EVIDENCE.md) · [Minh chứng MySQL](FINAL_MYSQL_EVIDENCE.md).

## Lỗi phát hiện và kiểm tra lại

1. **Apple Watch nhận HTTP 502 AI_INVALID_RESPONSE.** Đã tái hiện đúng chuỗi Giai đoạn 3. Câu gợi ý chuột/bàn phím trả thiết bị ID 1 và phụ kiện 7, 8. Câu hỏi giá giữ thiết bị 1 và so sánh 8, 7. Trần 3 triệu chỉ giữ phụ kiện 8. Request Apple Watch mang ba câu cũ, `productIds=[1,8,7,3,4]`, `deviceProductId=1`, `accessoryProductIds=[8]`. Backend đã chọn iPhone ID 3 và quan hệ Watch ID 9, ngân sách của lượt hiện tại là null. Tuy nhiên payload Gemini còn lịch sử MacBook. Probe có lịch sử cũ trả JSON hợp lệ với mảng ID rỗng, còn probe xóa lịch sử trả ID 9. Cắt lịch sử gửi Gemini khi nêu thiết bị mới và giới hạn schema theo ID đủ điều kiện. Replay trả 200 với ID 3, 9 và điều kiện iOS 18/watchOS 11.
2. **Ba laptop có SKU ASUS cùng tiền tố bị nhận mơ hồ.** So khớp theo đoạn từ làm SKU bản gốc cùng khớp trong SKU bản 1 TB. Thêm ưu tiên SKU đầy đủ. Regression test giữ tách biệt ID 2 và ID 14. Chrome bản cuối trả cả ba ID 1, 2, 14 và kiểm ba cột giá.
3. **Hỏi RAM cao hơn sau so sánh ba laptop trả 502 hai lần.** Hai phản hồi browser bị validation từ chối. Probe riêng trả khóa `ram` hợp lệ, vì vậy chưa xác định được trường cụ thể sai ở hai lượt browser. Schema theo câu hỏi RAM có dữ kiện chỉ còn khóa `ram`, danh sách phụ kiện rỗng và lựa chọn mua rỗng. Test schema và Chrome bản cuối qua, hai SKU ASUS cùng 32 GB có dung lượng danh nghĩa cao nhất.

Validation ID, giá, tồn và tương thích tiếp tục thực thi. Phản hồi và probe đã kiểm *(hồ sơ cục bộ)* · [Giới hạn còn lại](KNOWN_ISSUES.md) · [Hỗ trợ JSON Schema của Gemini](https://ai.google.dev/gemini-api/docs/structured-output).

## Gemini và trình duyệt

- **27 lượt Gemini thật.** Có 22 lượt cho kết quả đáp ứng kiểm tra và 5 lượt không đạt trong các bản trước sửa hoặc probe. Trong 5 lượt có 3 phản hồi ứng dụng 502 và 2 JSON probe HTTP 200 nhưng thiếu ID phụ kiện. Có một lần thử lại câu RAM trước sửa, hai lượt sau sửa xác minh Apple Watch và RAM, và hai lượt gửi lại thành công sau fixture Chrome 503. Chỉ tính lượt gửi thật. Không chủ động làm cạn quota.
- **28 ảnh Chrome mới.** Các thao tác người dùng sử dụng Chrome 158.0.8127.108, desktop 1440×900, laptop 1366×768, mobile 390×844. Các ca tiêu biểu có hồ sơ CUSTOMER/ADMIN, đặt đơn, thanh toán mô phỏng thành công/thất bại, bảng so sánh, phụ kiện, thêm giỏ, từ chối ngoài phạm vi và prompt injection. [Danh mục ảnh](FINAL_BROWSER_EVIDENCE.md).
- Frontend đọc .env với `VITE_API_BASE_URL=http://localhost:8080/api/v1`, `VITE_DEMO_MODE=false`. Kiểm tra cuối chính có 16 sản phẩm đang bán, 12 danh mục và chi tiết MacBook đúng SKU. Chat dùng `gemini-3.5-flash-lite`.

## Môi trường, sao lưu và CSDL

| Thành phần | Kết quả |
|---|---|
| Windows và Java | Windows 11. Lệnh `java` trong PATH báo Oracle 24.0.1. `JAVA_HOME` trỏ Microsoft OpenJDK 21.0.11 và Maven Wrapper cùng Backend thực tế chạy Java 21. |
| Build | Maven Wrapper 3.9.11, Spring Boot 3.5.14. Node 24.18.1, npm 11.16.0, React 19, Vite 6.4.6. `npm.cmd run build` hoàn tất trong 16,23 giây, với 1.631 module. Git 2.49.0.windows.1. |
| MySQL chính | Dịch vụ MySQL80 Running tại 3306, MySQL 8.0.43. Năm migration trước/sau cùng checksum, 11 bảng nghiệp vụ và metadata cùng checksum. |
| DPAPI | Hai tệp cấu hình MySQL và Gemini đang có, launcher nạp được. Xác minh bằng đăng nhập MySQL, khởi động Spring và chat Gemini thật. |
| Sao lưu source | `D:\Đồ án tốt nghiệp\NovaMart-Backup-Week7-PrePhase4-20261206-115703`, 4,8 MiB. SHA-256 đối chiếu 167/167 tệp. Sao lưu gồm 14 ảnh Tuần 6 và 26 tệp Tuần 7. Đối chiếu 41 tệp minh chứng cũ sau QA, tất cả trùng hash. `CHAPTER_4_AI.md` là tài liệu kỹ thuật được cập nhật theo yêu cầu và bản trước vẫn ở bản sao. |
| Ổ C | 54,773 GiB trống trước QA, 51,041 GiB sau QA. Đây là thay đổi dung lượng trống toàn ổ. |
| Ổ D | 279,876 GiB trống trước QA, 279,451 GiB sau QA. Dữ liệu kiểm thử, log và profile riêng tại `D:\NovaMart-Phase4-QA-20261206-115703` có 363,6 MiB. |

Bản sao source loại trừ `.local`, tệp chứa bí mật, dependency, build và cache. MySQL chính giữ 47 dòng sản phẩm, 16 đang bán, 15 còn hàng và đang bán, 12 danh mục và 7 quan hệ tương thích. Mọi thao tác ghi đi vào instance QA. Các cổng 5174, 8082, 54690 và Chrome debug QA đã đóng. Kiểm tra cuối chỉ thấy cổng 3306, 5173 và 8080 phục vụ NovaMart. [Checksum và số liệu QA](FINAL_MYSQL_EVIDENCE.md).

## Thư mục tạm cũ

Tại thời điểm kiểm kê, không thấy tiến trình đang dùng các đường dẫn dưới `C:\Users\Admin\AppData\Local\Temp` sau đây. Tổng khoảng 3075.6 MiB. Các mục có log, script, datadir hoặc SQL được giữ vì chưa xác minh tất cả nội dung đã có bản khác. Giai đoạn 4 giữ toàn bộ mục cũ. Các tiến trình QA trên ổ D đã dừng. Thư mục lưu log Maven và cơ sở dữ liệu thử nghiệm để đối chiếu. Backend chính hiện ghi log vào hai tệp backend-release trong cùng thư mục, nên giữ lại thư mục này khi Backend đang chạy.

| Tên dưới TEMP | Dung lượng | Đánh giá |
|---|---:|---|
| `novamart-audit-backend-2391947d4f87470191648827f11bf266` | 59.2 MiB | Giữ để đối chiếu trước khi dọn |
| `novamart-audit-frontend-cbb806635a96462c8ab2fac298517902` | 88.3 MiB | Ứng viên dọn sau kiểm tra nội dung trùng |
| `novamart-front-check-6a1213f9513a46a798125a85f82b3bc7` | 99.7 MiB | Có profile, script và log Chrome, giữ |
| `novamart-mysql-browser-28926` | 193.1 MiB | Có datadir, giữ tới khi xác nhận bản sao |
| `novamart-mysql-browser-final-28926` | 193.1 MiB | Có datadir, giữ tới khi xác nhận bản sao |
| `novamart-mysql-test-28926` | 193.1 MiB | Ứng viên dọn sau kiểm tra nội dung trùng |
| `novamart-mysql-ui-28926` | 193.1 MiB | Ứng viên dọn sau kiểm tra nội dung trùng |
| `novamart-mysql-ui-check-28926` | 193.1 MiB | Ứng viên dọn sau kiểm tra nội dung trùng |
| `novamart-mysql-verified-28926` | 194.1 MiB | Có datadir, giữ tới khi xác nhận bản sao |
| `novamart-p2-mysql-eb244baaf0484a8da6409f2714585782` | 182.1 MiB | Giữ để đối chiếu trước khi dọn |
| `novamart-p2-mysql-eb244baaf0484a8da6409f2714585782-final` | 182.1 MiB | Giữ để đối chiếu trước khi dọn |
| `novamart-p2-mysql-eb244baaf0484a8da6409f2714585782-release` | 182.1 MiB | Giữ để đối chiếu trước khi dọn |
| `novamart-p2-smoke-9bb1be8813fe4315b2cb114f27d22c7e` | 0 MiB | Có script hoặc kết quả kiểm thử, giữ |
| `novamart-p3-qa-1eaa20c12a45403993b4d2f17b5babca` | 358.2 MiB | Giữ để đối chiếu trước khi dọn |
| `novamart-phase1-28926` | 85.8 MiB | Giữ để đối chiếu trước khi dọn |
| `novamart-phase2-browser` | 14.4 MiB | Có script hoặc kết quả kiểm thử, giữ |
| `novamart-week7-mysql-224e6422e7184fbe9b8185897f3b1dc3` | 181.5 MiB | Giữ để đối chiếu trước khi dọn |
| `novamart-week7-mysql-224e6422e7184fbe9b8185897f3b1dc3-final` | 181.4 MiB | Giữ để đối chiếu trước khi dọn |
| `novamart-week7-mysql-224e6422e7184fbe9b8185897f3b1dc3-release` | 181.4 MiB | Giữ để đối chiếu trước khi dọn |
| `novamart-week7-smoke-c43c9e7a74064240b0db275eb9c7ebaa` | 119.8 MiB | Có script hoặc kết quả kiểm thử, giữ |
| `novamart-p2-catalog-3f9dfde3b0234ab8b8c024959cc2998f.sql` | 0.02 MiB | Có bản sao SQL, giữ |

## Đối chiếu yêu cầu giảng viên

| Yêu cầu | Kết quả và minh chứng |
|---|---|
| 1. Gemini thật tại Backend | Gemini `gemini-3.5-flash-lite`, gọi Spring Boot thành công trên bản chính, bí mật từ DPAPI. |
| 2. Context Grounding | Catalog giá, tồn, thông số và ID đối chiếu SQL/API. [Minh chứng MySQL](FINAL_MYSQL_EVIDENCE.md). |
| 3. So sánh kỹ thuật | Laptop hai và ba SKU, điện thoại, ô thiếu và câu hỏi tiếp về RAM. [Ảnh so sánh ba mẫu](29-ai-three-laptops.png). |
| 4. Phụ kiện tương thích | Chuột, bàn phím, màn hình, Apple Watch, cảnh báo trường hợp chưa đủ căn cứ và không tương thích. [Hồi quy Apple Watch](05-ai-device-switch.png). |
| 5. Actionable UI | Thẻ, điều hướng chi tiết, nút giỏ, kiểm quyền và số lượng thực trong `cart_items`. Thêm vào giỏ *(hồ sơ cục bộ)*. |
| 6. Kiểm thử 3–4 nhóm | Bốn nhóm AUTH, SHOP, PAY và AI, tổng 84 ca. |
| 7. Bảng AI riêng | 48 ca có độ chính xác SQL, so sánh, phụ kiện, ngoài phạm vi, prompt injection và lỗi Gemini. [Bảng AI](FINAL_AI_TEST_CASES.md). |
| 8. Ảnh thực tế | 28 ảnh chụp Chrome ở ba độ phân giải. [Danh mục ảnh](FINAL_BROWSER_EVIDENCE.md). |
| 9. Tài liệu kỹ thuật | README, hợp đồng API, tài liệu Chương 4 và phần chuẩn bị báo cáo bên dưới. |

## Nội dung chuẩn bị báo cáo và PL04 Tuần 7

- **Chương 3.** Lược đồ có 10 bảng nghiệp vụ và một bảng metadata Flyway. V5 thêm `product_compatibility`, khóa chính ghép `(device_product_id, accessory_product_id)`. Hai khóa ngoại về `products.id` biểu diễn hai vai trò trong quan hệ. Mỗi dòng lưu `accessory_kind`, `compatibility_status`, `reason`, `conditions` và `evidence`. Bốn giá trị trạng thái là `compatible`, `conditional`, `incompatible`, `unknown`. Cặp có điều kiện phải có điều kiện, cặp đã xác minh có nguồn. V5 bổ sung thông số catalog kiểm chứng được cho các SKU liên quan. V4 quản lý idempotency đơn.
- **Chương 4.1.** Java 21.0.11, Spring Boot 3.5.14, Spring Security/JWT/BCrypt, MySQL 8.0.43 với Flyway V1–V5, React 19, Vite 6.4.6 và REST API. Gemini dùng structured output. DPAPI bảo vệ thông tin đăng nhập cục bộ của Backend.
- **Chương 4.2.** Chọn ảnh trang chủ, catalog, chi tiết, đăng nhập/phân quyền, đặt hàng, thanh toán mô phỏng, quản trị và các tình huống 02, 05, 08, 13, 29 của Nova Assistant. Có thể lấy thêm ảnh lịch sử đơn và phụ kiện có điều kiện.
- **Chương 4.3.** Trình bày bốn nhóm, nêu rõ 84 ca nghiệp vụ và 72 bài tự động. Bảng AI trong phần chính có thể chọn giá/tồn theo MySQL, so sánh, phụ kiện tương thích, thêm giỏ, nối tiếp và đổi thiết bị, ngoài phạm vi, prompt injection và lỗi Gemini. Đưa bảng đầy đủ vào phần phụ lục.
- **Kiến trúc AI.** `ChatWidget` → `AiController` → `AiChatService` hoặc `AiProductAdviceService`. Backend tìm ứng viên qua MySQL, chuẩn hóa và giới hạn dữ liệu, gọi Gemini lấy quyết định theo schema, xác thực lại với dữ liệu hiện tại rồi dựng response. Widget hiển thị thẻ, bảng, điều kiện. Hành động thêm giỏ phát sinh riêng khi CUSTOMER bấm và gọi API giỏ có xác thực.
- **Kết luận và hướng phát triển.** Có đủ minh chứng Giai đoạn 4 để chuyển sang hoàn thiện báo cáo. Ghi rõ phạm vi thanh toán mô phỏng, số quan hệ tương thích, phụ thuộc dịch vụ Gemini và số viewport đã kiểm. Hướng mở rộng có thể gồm dữ liệu kỹ thuật có nguồn, phạm vi thiết bị kiểm thử và theo dõi chất lượng phản hồi theo thời gian.
- **PL04 Tuần 7.** Ghi nhận bốn phần việc hoàn thành gồm Gemini thật và dữ liệu MySQL, so sánh và tương thích, thao tác UI, nghiệm thu. Đính kèm bốn bảng, 28 ảnh, checksum 11 bảng, kết quả 72/72 và hướng dẫn chạy.

## Các tệp thay đổi và trạng thái Git

- Mã Backend `AiProductAdviceService.java`, `GeminiClient.java`, `AiCatalogSearch.java`.
- Test `AiProductAdviceServiceTest.java`, `GeminiClientTest.java`, `AiCatalogSearchTest.java`.
- Tài liệu `README.md` ở gốc và Frontend, `docs/API_CONTRACT.md`, `CHAPTER_4_AI.md`, chín tài liệu nghiệm thu và 28 ảnh trong thư mục Giai đoạn 4.
- Local `main` ở `1954e4867a247c930d6324be8d7060da2bcb7caf`. Ref `origin/main` local cùng commit. `ls-remote` ở thời điểm sao lưu thấy GitHub main `833b174d6fec9242377d612e0b742e6c11756945`. Repo có các tệp Frontend đã sửa và Backend local vẫn untracked. Trước lần đồng bộ được cho phép, kiểm tra chênh lệch lịch sử, các tệp dự định đưa lên và sự khác biệt Backend local. Giai đoạn 4 thực hiện kiểm tra Git chỉ đọc.

## Khởi động lại sau này

1. Kiểm tra dịch vụ bằng `Get-Service MySQL80`. Nếu dịch vụ đã dừng, dùng PowerShell quản trị chạy `Start-Service MySQL80`.
2. Từ `Backend/NovaMart_Backend`, chạy `powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\Start-NovaMart.ps1`. Dùng cùng tài khoản Windows đã lưu DPAPI. Khi cần dựng lại JAR, chạy `.\mvnw.cmd -B -ntp verify` trước đó.
3. Từ `Frontend/NovaMart_Frontend` ở PowerShell khác, chạy `npm.cmd run dev -- --strictPort`. Mở `http://localhost:5173/san-pham`. Giữ hai tiến trình chạy cùng MySQL80.
4. Nếu trang báo lỗi API, xác nhận cổng 8080 đang nghe và mở `/api/v1/products`, `/api/v1/categories` trên Backend. `.env` dùng `VITE_DEMO_MODE=false` và URL API chính.

[Hướng dẫn Frontend](../../../../README.md) · [Hợp đồng API](../../../API_CONTRACT.md) · [Chương 4 AI](../CHAPTER_4_AI.md).
