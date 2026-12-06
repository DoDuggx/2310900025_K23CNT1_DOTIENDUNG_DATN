# Kiểm tra bản phát hành NovaMart Tuần 7

Ngày 06/12/2026. Nhánh `release/novamart-week7` chuẩn bị trên clone riêng từ GitHub main `833b174d6fec9242377d612e0b742e6c11756945`. Module phát hành dùng package `vn.novamart`. Các thay đổi từ Prompt 07 gồm launcher Windows, tài liệu, bộ bằng chứng công khai và quy tắc Git ignore. Frontend và logic nghiệp vụ thử nghiệm giữ nguyên như bản local nghiệm thu.

| Hạng mục | Kết quả |
|---|---|
| Flyway trên schema mới | V1–V5 thành công và trùng checksum lịch sử. Có 10 bảng nghiệp vụ, 82 trường, 11 FK, 20 CHECK. |
| Seed trên schema mới | 12 danh mục, 16 sản phẩm, 15 đang bán có tồn, 12 tài khoản, hai demo bật và 7 cặp tương thích. Số đơn và giao dịch khi vừa seed bằng 0. |
| Maven | `mvnw.cmd verify` với MySQL 8.0.43 cô lập, 72 chạy, 0 lỗi, 0 skip. |
| Frontend | `npm.cmd ci` cài từ lockfile. `npm.cmd run build` thành công, 1.631 module. Bundle đầu ra cùng tên hash với bản nghiệm thu. |
| Catalog trên bản chạy | GET danh sách trả 16 sản phẩm, 12 danh mục. Chi tiết theo slug trả đúng SKU Logitech. |
| Xác thực và quyền | Đăng ký mới 201, trùng 409, mật khẩu sai 401. Login CUSTOMER/ADMIN đúng role. Khách chưa đăng nhập bị chặn khỏi giỏ, route quản trị và giỏ từ chối role không phù hợp. |
| Mua hàng | NOVA10 cho tổng 2.241.000 đ. Voucher sai bị từ chối. COD tạo đúng đơn, lặp idempotency giữ một đơn, hủy hoàn tồn. Khách khác nhận 404 ở đơn ngoài quyền. |
| Thanh toán mô phỏng | Người khác không thể mở giao dịch. Lượt thất bại rồi thử lại thành công ghi hai dòng FAILED và PAID, cùng số tiền 2.241.000 đ. |
| AI và Actionable UI | Chrome dùng Gemini thật so sánh MacBook và ASUS theo hai SKU, dựng bảng đúng giá. Khách được chuyển đăng nhập. CUSTOMER thêm được MacBook và phụ kiện Logitech. MySQL QA xác nhận hai dòng với số lượng 1. |
| Gemini | Ba lượt thật, hai kết quả đạt. Lượt phụ kiện đầu gặp upstream HTTP 503. Một lần gửi lại trả đúng ID Keychron và Logitech. |
| Launcher | `Start-All.ps1` dùng lại hệ thống chính sẵn có. Khởi động sạch Backend 8084 và Frontend 5176 trên DB QA. Gọi lần hai giữ nguyên PID. Cổng do listener khác giữ bị báo lỗi và listener giữ nguyên. |

Các ca ghi sử dụng hai schema thử nghiệm trên instance MySQL cổng riêng. Các bảng 84 ca nghiệp vụ và ảnh minh chứng Giai đoạn 4 vẫn là hồ sơ nghiệm thu đầy đủ. Lượt phát hành lặp toàn bộ Maven và kiểm khói các luồng ưu tiên ở bảng trên.

## Công bố và bảo toàn

Nhánh tích hợp giữ workflow Java 21 của GitHub. Chủ trương phát hành gồm một Backend, DDL chỉ cấu trúc, migration và seed nguyên bản, các bảng nghiệm thu và sáu ảnh đã xem trực tiếp. Ảnh nghiệp vụ đầy đủ, JSON và tệp nén cũ được giữ trong hồ sơ cục bộ. Rà lịch sử main gồm 64 commit phát hiện JWT secret mặc định và mật khẩu demo cứng từ Backend cũ. Bản phát hành đã loại các đường dẫn đó. Không phát hiện mẫu Gemini key, JWT token hoặc bí mật DPAPI hiện hành trong phần lịch sử văn bản đã quét.

[Hướng dẫn chạy](SYSTEM_ENVIRONMENT_FINAL.md) · [Kế hoạch tích hợp](GITHUB_SYNC_PLAN.md) · [Trạng thái nghiệm thu](FINAL_PROJECT_STATUS.md).
