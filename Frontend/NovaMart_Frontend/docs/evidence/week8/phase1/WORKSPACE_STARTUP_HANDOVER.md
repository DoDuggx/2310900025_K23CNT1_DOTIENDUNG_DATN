# Workspace và khởi động NovaMart

Ngày kiểm tra 10/12/2026, múi giờ Việt Nam.

| Thành phần | Trạng thái ban đầu |
| --- | --- |
| MySQL80 8.0.43 | Chạy ở cổng 3306, PID 7656 |
| Spring Boot 3.5.14 | Cổng 8080, PID 3904, JAR runtime trong workspace gốc |
| React 19 và Vite 6.4.6 | Cổng 5173, PID 13088, mã nguồn từ workspace gốc |
| Công cụ | Java 21.0.11, Maven Wrapper 3.9.11, Node.js 24.18.1, npm 11.16.0, Git 2.49.0 |
| Dung lượng trống lúc bắt đầu | C 51,94 GiB, D 278,91 GiB |
| Dung lượng trống khi bàn giao | C 56,68 GiB, D 278,49 GiB |

## Workspace chính thức

- `D:\NovaMart-Week7-Release-20261206\integration`
- Backend `Backend\NovaMart_Backend`, Frontend `Frontend\NovaMart_Frontend`.
- Tiến trình trình diễn đã chuyển sang `integration`. PID trên 8080 là 6420, trên 5173 là 22708 và MySQL cổng 3306 vẫn là 7656. API xác nhận 16 sản phẩm và 12 danh mục.
- Nhánh phát triển local `feature/week8-ai-conversation` xuất phát từ `af90c7af230a3a4146ea8a71c77e4f5337ae24e8`. Mã Tuần 8 đang ở cây làm việc local. `main` giữ mốc Tuần 7.
- Workspace gốc được giữ tại `D:\Đồ án tốt nghiệp\2310900025_K23CNT1_DOTIENDUNG_DATN`.

Lần chạy bị lỗi vì bản clone Git thiếu `Backend\NovaMart_Backend\.local\mysql.dpapi.json`. Bản clone cũng thiếu cấu hình Gemini DPAPI. Hai file mã hóa đã được sao chép nguyên byte từ workspace gốc, đối chiếu SHA-256 và xác minh bị Git bỏ qua. Chúng tiếp tục dùng tài khoản Windows hiện tại. Tách riêng file cấu hình mã hóa khỏi gói bàn giao.

## Mỗi lần trình diễn

Bấm shortcut `NovaMart.lnk` trên Desktop hoặc chạy lệnh trong PowerShell. Quá trình khởi động dùng chính sách thực thi riêng cho tiến trình lệnh.

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "D:\NovaMart-Week7-Release-20261206\integration\Start-All.ps1"
```

Trình khởi động kiểm tra MySQL80 và chờ cổng 3306, khởi động Backend và đợi catalog trả lời ở 8080, rồi khởi động Vite ở 5173 và mở `http://localhost:5173/san-pham`. Vite nhận `VITE_API_BASE_URL=http://localhost:8080/api/v1` và `VITE_DEMO_MODE=false`. Dùng `-NoBrowser` khi chỉ cần dịch vụ. Lần gọi lại dùng chung tiến trình hợp lệ của workspace này. Nếu cổng thuộc tiến trình khác, script báo xung đột. Khi MySQL dừng và quyền hiện tại không đủ, PowerShell quản trị có thể chạy `Start-Service MySQL80` trước.

Đã thử launcher từ trạng thái thiếu Backend/Frontend, chạy lại với cùng hai PID và từ chối tiến trình workspace cũ chiếm cổng. Lời gọi Start-Service khi MySQL dừng được kiểm bằng mô phỏng. MySQL chính được giữ hoạt động suốt kiểm thử.

Sau khi thay đổi Backend, build lại JAR theo README rồi khởi động lại Backend từ workspace chuẩn. Tham số `-Verify` của launcher Backend yêu cầu database kiểm thử riêng. Workflow và mật khẩu demo xem hướng dẫn Tuần 7 và tài khoản đã cấp. Logs dịch vụ ở `Backend\NovaMart_Backend\.local\start-all`.

## Khôi phục Tuần 7

Bản sao chênh lệch, SHA và Git status nằm tại `D:\NovaMart-Week8-20261210\rollback`. Tập 217 tệp Tuần 7 nằm tại `D:\NovaMart-Week7-Release-20261206\source-backup`. Bản sao minh chứng đối chiếu nằm tại `D:\NovaMart-Week7-Release-20261206\evidence-preservation`.

Khi cần trình diễn lại trực tiếp bản cũ, xác định PID theo cổng và đường dẫn thuộc `integration` rồi chỉ dừng hai tiến trình NovaMart đó. Chạy `Start-All.ps1` ở workspace gốc và xác minh catalog tại cổng 8080. Giữ MySQL80 đang chạy. Có thể đối chiếu mã Tuần 7 bằng `git diff af90c7a` ngay trong `integration` với nhánh Tuần 8 và cây mã nguồn đang dùng được giữ nguyên.

[Repository NovaMart](https://github.com/DoDuggx/2310900025_K23CNT1_DOTIENDUNG_DATN)
