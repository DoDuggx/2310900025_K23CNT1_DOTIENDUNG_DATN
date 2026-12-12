# Cài NovaMart V7 trên máy Windows khác

## 1. Kiểm tra môi trường và tạo schema mới

Cần Windows PowerShell 5.1, JDK 21 trong `JAVA_HOME`, Node.js 20 hoặc 22 trở lên theo `engines`, MySQL Server 8.0.43 đã kiểm chứng và SePay CLI cho demo trực tuyến. Launcher dùng dịch vụ `MySQL80`, MySQL 3306, Backend 8080 và Frontend 5173. Script cấp tài khoản DB tìm `mysql.exe` ở đường dẫn cài MySQL mặc định của Windows. Kiểm tra dịch vụ bằng `Get-Service MySQL80`. Nếu đang dừng, chạy `Start-Service MySQL80` trong PowerShell quản trị.

Dùng trình khách MySQL với tùy chọn `--password` để nhập mật khẩu quản trị qua prompt. Cài mới trên một instance phát triển đang trống. Nếu `novamart_db` đã tồn tại, xem `SHOW TABLES` trước khi nhập. Schema có dữ liệu cần quy trình nâng cấp hoặc khôi phục riêng. [Quy trình chuyển đổi và rollback](../week8/SEPAY_CUTOVER.md)

```sql
CREATE DATABASE novamart_db CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE novamart_db;
SHOW TABLES;
SOURCE C:/NovaMart/docs/handover/final/SCHEMA_V7.sql
SOURCE C:/NovaMart/docs/handover/final/SEED_SAFE.sql
SELECT version, success FROM flyway_schema_history ORDER BY installed_rank;
```

Thay `C:/NovaMart` bằng đường dẫn bản checkout thực tế. Sau khi nhập lược đồ phải có Flyway V1, V2, V3, V4, V5 và V7 thành công. SQL kèm catalog mẫu, 12 tài khoản mẫu vô hiệu hóa, không có dữ liệu đơn và thanh toán. Smoke test đã chạy artifact Spring Boot với SQL này trên MySQL QA riêng. [Kết quả nghiệm thu](FINAL_ACCEPTANCE.md)

## 2. Cài Backend, Gemini và Frontend

Từ thư mục gốc repo, chạy trong PowerShell.

```powershell
Push-Location .\Backend\NovaMart_Backend
try {
    $project = (Get-Location).Path
    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\Connect-MySql.ps1 -ProjectRoot $project
    .\mvnw.cmd -B -ntp '-DskipTests' package
    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\Set-NovaMartGemini.ps1 -ProjectRoot $project
} finally {
    Pop-Location
}
Push-Location .\Frontend\NovaMart_Frontend
try {
    npm.cmd ci
} finally {
    Pop-Location
}
```

Dùng `Connect-MySql.ps1` khi máy chưa có cấu hình MySQL cho NovaMart. Nhập mật khẩu qua prompt ẩn. Script chuẩn bị tài khoản DB ứng dụng, JWT và thông tin demo. Chọn mật khẩu demo từ 12 ký tự đến 72 byte UTF-8. Với profile `dev`, Backend bật hai tài khoản demo đã có trong seed nếu chúng đang vô hiệu hóa.

| Vai trò | Tài khoản mẫu |
|---|---|
| CUSTOMER | `customer1@novamart.example` |
| ADMIN | `admin@novamart.example` |

Tạo key Gemini trong Google AI Studio và dán vào prompt ẩn. Mặc định bản đã nghiệm thu dùng `gemini-3.5-flash-lite`. Chọn model hỗ trợ đầu ra theo JSON Schema trong hạn mức dự án. Windows DPAPI lưu bí mật theo tài khoản Windows chạy launcher. Khi sang máy khác, nhập lại qua script. Nếu chạy Vite riêng, dùng `VITE_API_BASE_URL=http://localhost:8080/api/v1` và `VITE_DEMO_MODE=false` từ `.env.example`. [Google AI Studio](https://aistudio.google.com/apikey) · [Gemini structured output](https://ai.google.dev/gemini-api/docs/structured-output)

## 3. Cấu hình SePay Test Mode

1. Cài CLI chính thức cho Windows và xác định đường dẫn tuyệt đối đến `sepay.exe`. Chạy `sepay login --env sandbox` và xác nhận trong trình duyệt. [Cài SePay CLI](https://developer.sepay.vn/vi/agents/cli/cai-dat)
2. Trong tài khoản SePay Test Mode, chọn webhook đang hoạt động, kiểu nhận qua CLI (`listen`), sự kiện tiền vào (`In_only`), chữ ký `HMAC_SHA256`. Trên máy mới có thể thiết lập một webhook Test Mode theo hướng dẫn SePay. Mỗi webhook dùng một listener. [Nhận webhook trên máy Sandbox](https://developer.sepay.vn/vi/agents/cli/webhook-listen)
3. Trong `Backend/NovaMart_Backend`, chạy lệnh dưới đây và nhập Webhook Secret trong prompt ẩn.

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\Set-NovaMartSePay.ps1 -ProjectRoot (Get-Location).Path
```

4. Tạo `Backend/NovaMart_Backend/.local/sepay-demo.json` dùng cấu trúc sau. Thay hai giá trị ví dụ bằng đường dẫn CLI và UUID webhook Test Mode của máy. Key HMAC do DPAPI lưu riêng.

```json
{
  "CliPath": "C:\\DuongDan\\sepay.exe",
  "Webhook": "THAY_BANG_UUID_WEBHOOK_TEST_MODE"
}
```

5. Chạy từ gốc repo.

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\Start-SePayDemo.ps1 -CheckOnly
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\Start-SePayDemo.ps1
```

Shortcut `NovaMart - SePay Test Mode` trên máy bảo vệ chạy launcher này. Trên máy mới có thể tạo shortcut với đích `powershell.exe -NoProfile -ExecutionPolicy Bypass -File "C:\NovaMart\Start-SePayDemo.ps1"` và trường **Start in** trỏ về gốc repo. CLI chuyển tiếp về `http://127.0.0.1:8080/api/v1/payments/sepay/webhook`. Hệ thống demo dùng Test Mode và dữ liệu mẫu.

## 4. Kiểm tra sau khi khởi động

- Mở `http://localhost:5173/san-pham`, rồi kiểm tra danh mục, chi tiết sản phẩm và quyền CUSTOMER/ADMIN.
- Dùng `Invoke-RestMethod http://127.0.0.1:8080/api/v1/payments/sepay/options` và kiểm tra `enabled` là `true`. Xem log cục bộ dưới `Backend/NovaMart_Backend/.local/` nếu launcher báo lỗi.
- Checkout với giỏ có hàng hiển thị COD và SePay VietQR Test Mode. Theo [kịch bản bảo vệ](DEFENSE_DEMO.md) để dùng minh chứng sẵn có.
- Kiểm thử ghi dữ liệu dùng MySQL riêng. Ví dụ `-Verify -TestDbUrl 'jdbc:mysql://127.0.0.1:56519/novamart_test_sepay' -TestDbUser 'novamart_test_user'` cho `Start-NovaMart.ps1`. Cung cấp mật khẩu QA qua `NOVAMART_TEST_DB_PASSWORD` của phiên. Build Frontend dùng `npm.cmd run build`. Quá trình chuẩn bị gói cuối sử dụng kết quả kiểm thử hiện có.
