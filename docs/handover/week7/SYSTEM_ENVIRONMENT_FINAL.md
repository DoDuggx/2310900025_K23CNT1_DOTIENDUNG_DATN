# Môi trường và khởi động NovaMart

Xác minh trên Windows 11 ngày 06/12/2026. Bản nghiệm thu dùng Java 21.0.11 qua `JAVA_HOME`, Maven Wrapper 3.9.11, Spring Boot 3.5.14, MySQL 8.0.43, React 19.0.0, Vite 6.4.6, Node.js 24.18.1, npm 11.16.0 và Git 2.49.0.windows.1. `java.exe` trên PATH có thể khác JDK Maven sử dụng. Chrome nghiệm thu Giai đoạn 4 là 158.0.8127.108.

| Thành phần | Cấu hình máy nghiệm thu |
|---|---|
| MySQL80 | `127.0.0.1:3306/novamart_db`, dịch vụ Running |
| Spring Boot | `http://localhost:8080`, bind mặc định `127.0.0.1`, profile `dev` từ launcher |
| Vite | `http://localhost:5173`, script npm hiện bind `0.0.0.0` |
| Fetch API | `VITE_API_BASE_URL=http://localhost:8080/api/v1`, `VITE_DEMO_MODE=false` |
| Gemini | `gemini-3.5-flash-lite`, key ở Backend |
| Flyway | V1–V5 đã áp dụng, `ddl-auto=validate`, `baseline-on-migrate=false`, `clean-disabled=true` |

## Lần đầu trên máy Windows có schema trống

1. Cài MySQL Server 8.0, Microsoft/OpenJDK 21 và Node.js theo `engines` trong `package.json`. Đặt `JAVA_HOME` trỏ JDK 21. Kiểm tra bằng `mvnw.cmd -v`, `node --version`, `npm.cmd --version` và `Get-Service MySQL80`. Nếu dịch vụ có sẵn và đang dừng, chạy `Start-Service MySQL80` trong cửa sổ quản trị.
2. Từ `Backend/NovaMart_Backend`, chạy script thiết lập lần đầu. Script yêu cầu nhập ẩn mật khẩu MySQL và mật khẩu demo, cấp quyền trên schema dự án cho tài khoản ứng dụng riêng và lưu bí mật bằng DPAPI theo tài khoản Windows hiện tại. Script kiểm tra schema có sẵn trước khi thao tác. Máy đang có CSDL và DPAPI dùng ngay launcher ở mục tiếp theo.

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\Connect-MySql.ps1
.\mvnw.cmd -B -ntp -DskipTests package
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\Set-NovaMartGemini.ps1
```

3. Lệnh cuối mở prompt ẩn để dán key. `.local/mysql.dpapi.json` và `.local/gemini.dpapi.json` thuộc người dùng Windows đã lưu. Launcher giải mã trong tiến trình và chỉ chuyển bí mật cho ứng dụng cục bộ. Cùng tài khoản Windows có thể khởi động lại với cấu hình đã lưu.
4. Trong `Frontend/NovaMart_Frontend`, chạy `npm.cmd ci`. Nếu chưa có `.env`, chạy `Copy-Item .env.example .env`. Giữ đúng URL API và `VITE_DEMO_MODE=false`. Các biến `VITE_*` là cấu hình công khai đóng gói vào trình duyệt.

## Chạy lại với cấu hình sẵn

Trong PowerShell 1 tại `Backend/NovaMart_Backend`:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\Start-NovaMart.ps1
```

Script dùng JAR đã đóng gói ở `target/` và tạo bản tạm riêng trong `.local/`. Nếu thiếu JAR hoặc nguồn vừa thay đổi, đóng gói lại trước. Giữ tiến trình chạy trong lúc trình diễn.

Trong PowerShell 2 tại `Frontend/NovaMart_Frontend`:

```powershell
npm.cmd run dev -- --strictPort
```

Mở `http://localhost:5173/san-pham`. Chẩn đoán qua GET `http://localhost:8080/api/v1/products` và `http://localhost:8080/api/v1/categories`. Khi chỉ trình diễn trên máy này, lựa chọn `npm.cmd run dev -- --host 127.0.0.1 --strictPort` giới hạn Vite về loopback. Hệ thống đang chạy tiếp bằng cấu hình hiện có.

## Tài khoản demo trên MySQL

| Vai trò | Email demo | Hiện trạng và cách cấp |
|---|---|---|
| ADMIN | `admin@novamart.example` | Đã bật. Mật khẩu do người dùng đặt qua prompt ẩn. |
| CUSTOMER | `customer1@novamart.example` | Đã bật. Mật khẩu do người dùng đặt qua prompt ẩn. |
| CUSTOMER khác trong V2 | `customer2` đến `customer11` tại `novamart.example` | V2 tạo 10 tài khoản mẫu ở trạng thái tắt. |

Bản cài mới tạo tất cả tài khoản V2 ở trạng thái tắt. `DemoAccountSetup` trong profile `dev` chỉ chủ động bật hai email đầu khi có mật khẩu hợp lệ đã cấu hình, tối thiểu 12 ký tự, và tài khoản đang tắt. Các lần khởi động sau dùng tài khoản đã bật. V2 chứa 12 chuỗi băm BCrypt mẫu từ mật khẩu ngẫu nhiên đã loại bỏ, không phải giá trị cấu hình truy cập đang dùng.

## Tái tạo schema

- **Cài ứng dụng trên schema mới.** Dùng Flyway qua launcher. Bản sao đặt theo cấu trúc `flyway/db/migration/` có V1, V3–V5 và `flyway/db/dev/` có V2. Profile `dev` hợp nhất hai location, chạy V1, V2, V3, V4 và V5 đúng phiên bản. Profile thường chỉ dùng location migration, vì vậy sẽ có cấu trúc tương thích nhưng dữ liệu dev vắng mặt, và phần JOIN nạp metadata V5 cần catalog đúng SKU.
- **Dựng cấu trúc phục vụ đối chiếu ERD.** Dùng `NOVAMART_SCHEMA_ONLY.sql` trên một schema trống riêng, đã chọn bằng tùy chọn database của client MySQL. DDL này dựng 10 bảng, không mang seed hay lịch sử Flyway. Dùng Flyway từ đầu cho môi trường ứng dụng vì cấu hình sẽ từ chối schema có bảng nhưng thiếu metadata Flyway.
- V2 chứa catalog minh họa và định danh demo, V5 chèn quan hệ dựa trên SKU có sẵn và bổ sung một số thông số. Các bước cài mới giữ nguyên migration đã phát hành. [Bản DDL](NOVAMART_SCHEMA_ONLY.sql) · [Lược đồ đã kiểm](DATABASE_SCHEMA_FINAL.md).

## Dùng Start-All.ps1

Từ gốc dự án, chạy `powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\Start-All.ps1`. Launcher nhận biết hai dịch vụ NovaMart đã chạy, kiểm tra catalog và URL API Vite, chờ Backend trong thời gian giới hạn, rồi mở trang sản phẩm. Nếu cần chuẩn bị tiến trình mới, script dùng loopback và giữ log trong `Backend/NovaMart_Backend/.local/start-all/`. Dùng `-NoBrowser` để kiểm tra tự động. Các cổng có thể chỉ định riêng bằng `-BackendPort`, `-FrontendPort` và `-MySqlPort`. Khi thay cổng MySQL, cung cấp `SPRING_DATASOURCE_URL` cho một schema NovaMart cục bộ phù hợp với cổng đó. [Kết quả kiểm launcher](RELEASE_VERIFICATION.md).
