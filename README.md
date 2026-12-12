# NovaMart

Website kinh doanh thiết bị công nghệ tích hợp Nova Assistant bằng Gemini, catalog MySQL và giỏ hàng theo tài khoản. Nhánh trình diễn Tuần 8 hỗ trợ COD và chuyển khoản qua SePay VietQR Test Mode.

Mở shortcut **NovaMart - SePay Test Mode** trên Desktop hoặc chạy `Start-SePayDemo.ps1`. Launcher dùng Frontend 5173, Backend 8080 và khởi động listener SePay Test Mode. Dùng `-CheckOnly` để kiểm tra CLI Sandbox và webhook hiện có. [Kết quả chuyển đổi và rollback](docs/handover/week8/SEPAY_CUTOVER.md)

## Chức năng

- **CUSTOMER** đăng ký, đăng nhập, tìm và lọc sản phẩm, cập nhật giỏ, áp voucher, đặt đơn COD hoặc SePay VietQR Test Mode, theo dõi và hủy đơn khi đủ điều kiện.
- **ADMIN** quản lý sản phẩm, tồn kho và trạng thái đơn hàng. Ngừng bán giữ bản ghi sản phẩm cho lịch sử đơn.
- **Nova Assistant** tìm theo SKU, tên hoặc ngân sách, so sánh thiết bị và gợi ý phụ kiện có căn cứ. Thẻ AI mở đúng sản phẩm và cho CUSTOMER thêm vào giỏ MySQL.

## Kiến trúc và mã nguồn

| Thư mục | Nội dung |
|---|---|
| `Frontend/NovaMart_Frontend/` | React 19, Vite 6.4.6, React Router, Zustand, giao diện storefront và quản trị |
| `Backend/NovaMart_Backend/` | Java 21, Spring Boot 3.5.14, REST API, JWT/BCrypt, MySQL 8.0.43 và Flyway |
| `Backend/NovaMart_Backend/src/main/resources/db/` | Flyway V1–V5. V2 seed chỉ ở profile `dev`. |
| `docs/handover/week7/` | Lược đồ MySQL, cardinality, kiến trúc AI, DDL chỉ cấu trúc, bản sao migration và bàn giao |
| `Frontend/NovaMart_Frontend/docs/evidence/` | Bảng nghiệm thu và một số ảnh đã rà soát để công bố |
| `Start-All.ps1` | Điều phối Backend và Frontend trên Windows |

React → Spring Boot → MySQL và Gemini. Gemini chỉ chọn trạng thái, tiêu chí hoặc ID theo schema. Backend kiểm tra với catalog và quan hệ tương thích rồi dựng câu trả lời. [Hợp đồng API](Frontend/NovaMart_Frontend/docs/API_CONTRACT.md) · [Kiến trúc AI](docs/handover/week7/AI_ARCHITECTURE_FINAL.md).

## Cài lần đầu trên Windows

Yêu cầu PowerShell, MySQL Server 8.0 với dịch vụ `MySQL80`, JDK 21 trong `JAVA_HOME` và Node.js theo `engines` trong `package.json`. Mặc định MySQL dùng cổng **3306**, Backend **8080**, Frontend **5173**. Kiểm tra MySQL bằng `Get-Service MySQL80`. Nếu dịch vụ đang dừng, dùng PowerShell quản trị chạy `Start-Service MySQL80`.

Trong `Backend/NovaMart_Backend`, chạy các lệnh sau trên một máy cài mới.

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\Connect-MySql.ps1
.\mvnw.cmd -B -ntp -DskipTests package
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\Set-NovaMartGemini.ps1
```

`Connect-MySql.ps1` kiểm tra schema và chuẩn bị tài khoản DB cho ứng dụng. Các prompt nhập ẩn tiếp nhận mật khẩu MySQL và mật khẩu demo do người dùng đặt. Launcher chạy Flyway trên schema mới với profile `dev`, tạo 10 bảng nghiệp vụ, nạp 12 danh mục, 16 sản phẩm, 12 tài khoản mẫu và 7 cặp tương thích. Hai tài khoản demo dưới đây được bật ở lần đầu nếu có mật khẩu hợp lệ đã cấu hình.

| Vai trò | Email demo |
|---|---|
| CUSTOMER | `customer1@novamart.example` |
| ADMIN | `admin@novamart.example` |

`Set-NovaMartGemini.ps1` có prompt ẩn để dán key từ Google AI Studio. Hai script lưu cấu hình bằng Windows DPAPI trong `.local/` theo tài khoản Windows hiện tại. Dùng lại cùng tài khoản Windows để launcher tự nạp thiết lập. Chỉ URL API và chế độ demo nằm trong cấu hình công khai của Vite. [Môi trường và cấu hình an toàn](docs/handover/week7/SYSTEM_ENVIRONMENT_FINAL.md) · [DDL chỉ cấu trúc](docs/handover/week7/NOVAMART_SCHEMA_ONLY.sql).

Trong `Frontend/NovaMart_Frontend`, chạy `npm.cmd ci`. Khi cần chạy Vite riêng và chưa có `.env`, sao chép `.env.example` thành `.env` và giữ hai giá trị sau.

```dotenv
VITE_API_BASE_URL=http://localhost:8080/api/v1
VITE_DEMO_MODE=false
```

## Khởi động

Từ thư mục gốc, chạy:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\Start-All.ps1
```

Script kiểm tra MySQL80, các cổng, JDK, JAR và cấu hình, dùng lại tiến trình NovaMart đã sẵn sàng, hoặc chạy Backend và Vite trên loopback. Sau đó script mở `http://localhost:5173/san-pham`. Tham số `-NoBrowser` dành cho kiểm tra tự động. Khi khởi động lỗi, xem log trong `Backend/NovaMart_Backend/.local/start-all/`.

Để chạy riêng, tại thư mục Backend gọi `powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\Start-NovaMart.ps1`. Tại thư mục Frontend chạy `npm.cmd run dev -- --host 127.0.0.1 --strictPort`. Kiểm tra `/api/v1/products` và `/api/v1/categories` trên Backend. [Hướng dẫn Backend](Backend/NovaMart_Backend/README.md) · [Hướng dẫn Frontend](Frontend/NovaMart_Frontend/README.md).

## Kiểm thử

- Backend: `.\mvnw.cmd -B -ntp verify`. Để chạy cả các ca tích hợp MySQL, chuẩn bị instance riêng với schema `novamart_test`, nạp mật khẩu thử nghiệm vào `NOVAMART_TEST_DB_PASSWORD` qua cơ chế cục bộ, rồi chạy launcher với `-Verify -TestDbUrl 'jdbc:mysql://127.0.0.1:33070/novamart_test' -TestDbUser <user-qa>`. Thay cổng ví dụ bằng cổng instance thử nghiệm.
- Frontend: `npm.cmd ci` và `npm.cmd run build`.
- Tuần 7 ghi **84/84 ca nghiệp vụ đạt**. Kiểm thử Backend toàn bộ ghi **72/72** và Frontend build thành công. [Nghiệm thu Giai đoạn 4](Frontend/NovaMart_Frontend/docs/evidence/week7/phase4/FINAL_TEST_SUMMARY.md) · [Kết quả kiểm tra nhánh phát hành](docs/handover/week7/RELEASE_VERIFICATION.md) · [Ảnh đã rà soát](Frontend/NovaMart_Frontend/docs/evidence/PUBLIC_EVIDENCE.md).

## Phạm vi và giới hạn

SePay dùng tài khoản Test Mode và webhook đã xác minh trước khi ghi `PAID`. Lịch sử của các phương thức cũ vẫn đọc được. Nova Assistant dựa trên dữ liệu catalog và các cặp tương thích có chứng cứ. Ô thiếu giữ null. Dịch vụ phụ thuộc kết nối, model và quota Gemini. [Hướng dẫn chạy QA SePay](Frontend/NovaMart_Frontend/docs/evidence/week8/sepay/SEPAY_HANDOVER.md) · [Giới hạn Tuần 7](docs/handover/week7/FINAL_PROJECT_STATUS.md)
