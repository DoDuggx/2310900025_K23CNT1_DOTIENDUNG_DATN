# Kết quả kiểm thử SePay

## Kết quả trên bản chính 5173/8080

| Ca | Quan sát |
| --- | --- |
| Flyway và dữ liệu | V7 được áp dụng sau khi xác minh bản sao V5 mới. Tất cả dữ liệu hiện hữu của 11 bảng khớp với bản phục hồi V5 |
| Checkout và mã chuyển khoản | Chrome thấy đúng COD và SePay VietQR Test Mode. Đơn 16 có QR và mã `NOVA542942` |
| Cấm tự chốt thanh toán | Hai route cũ trả HTTP 403, webhook thiếu chữ ký trả HTTP 401. Đơn 16 vẫn `PENDING` |
| SePay Sandbox thực tế | CLI giao webhook đến 8080 và nhận HTTP 200. MySQL có đúng một lượt `PAID` trị giá 2.390.000 VND và có ID giao dịch |
| CUSTOMER/ADMIN | CUSTOMER tự đổi sang Đã thanh toán. Admin cùng hiển thị Đã thanh toán |
| Hồi quy | Maven verify 94/94 trên schema test, Frontend build thành công. Catalog 16 sản phẩm, 12 danh mục và chi tiết sản phẩm đọc được |
| Gemini | Chrome mở Nova Assistant, cấu hình DPAPI trùng cấu hình cũ, Google Models API trả HTTP 200. Lượt sinh câu trả lời chưa được chạy |
| Khởi động | Launcher dùng lại đúng Frontend 5173, Backend 8080 và listener SePay Sandbox hiện có |

[Đối chiếu dữ liệu V7](MAIN-V7-PRESERVATION.json) · [Sandbox đơn 16](SEPAY_MAIN_ORDER16.json) · [MySQL đơn 16](MYSQL_MAIN_ORDER16_PAID.json) · [Kiểm tra hai route cũ](API_REJECTION_MAIN.json) · [Chrome và catalog](MAIN_SMOKE.json) · [Gemini metadata](GEMINI_MODEL_VERIFICATION.json)

## Bản bảo vệ với COD và SePay VietQR Test Mode

| Ca | Quan sát |
| --- | --- |
| Checkout Chrome | Có đúng COD và SePay VietQR Test Mode, kèm chỉ dẫn dùng tài khoản thử nghiệm |
| Tạo đơn mô phỏng | API trả HTTP 400 với `paymentMethod=SIMULATED`, không phát sinh đơn mới hay trừ tồn |
| API cũ và webhook không ký | API mở lượt và tự xác nhận cũ trả HTTP 403. Webhook thiếu chữ ký trả HTTP 401. Đơn QA 2 vẫn `PENDING` |
| Lịch sử | CUSTOMER và ADMIN đọc được các lượt `PAID` và `FAILED` cũ. Hủy đơn mô phỏng đã thanh toán không viết lại các lượt cũ |
| SePay Sandbox | CLI chuyển webhook tiền vào của đơn QA 2, 2.390.000 VND, Backend trả HTTP 200. MySQL ghi `PAID` và lưu ID giao dịch. CUSTOMER và ADMIN cùng hiển thị đã thanh toán |
| Nghiệm thu người dùng | Đơn QA 3, 194.970.000 VND, `NOVA906970`. Người dùng thấy CUSTOMER tự chuyển đã thanh toán. SePay CLI xác nhận webhook thành công. Admin và MySQL QA xác nhận đúng một lượt `PAID` |
| Hồi quy | Maven verify 94/94, Frontend build thành công. Đơn QA 1 giữ nguyên, MySQL chính vẫn Flyway V5 |

[API từ chối thao tác cũ](API_REJECTION_ORDER2.json) · [Webhook CLI](SEPAY_ORDER2_CLI.txt) · [Giao dịch Sandbox](SEPAY_SANDBOX_ORDER2.json) · [MySQL đơn QA 2](MYSQL_ORDER2_PAID.json) · [Nghiệm thu người dùng đơn QA 3](SEPAY_USER_ACCEPTANCE_ORDER3.json)

## SePay Test Mode thực tế tại lần nghiệm thu đầu

| Ca | Quan sát | Kết quả |
| --- | --- | --- |
| Checkout và VietQR | Chrome đặt đơn 1, tùy chọn SePay, mã đúng cấu trúc và ảnh QR tải thành công | Pass |
| Giao dịch tiền vào từ SePay | CLI Sandbox tạo một giao dịch khớp 2.390.000 VND và đọc lại đúng bản ghi SePay | Pass |
| Webhook HMAC qua CLI | HTTP 200, bản ghi thanh toán QA có ID SePay và `paid_at` | Pass |
| CUSTOMER và ADMIN | CUSTOMER tự đổi sang đã thanh toán. ADMIN truy cập và thấy trạng thái tương ứng | Pass |
| Webhook phát lại | Gửi lại cùng giao dịch qua SePay CLI. HTTP 200, MySQL vẫn một lượt và giữ nguyên `paid_at` | Pass |

## Kiểm thử tự động trên MySQL QA

| Ca | Kết quả |
| --- | --- |
| Callback đúng, phát lại và ID giao dịch dùng cho mã của đơn khác | Pass |
| Sai mã, sai số tiền, sai tài khoản và tiền ra | Pass |
| Sai chữ ký, body thay đổi, timestamp cũ hoặc tương lai, JSON trùng trường | Pass |
| Đơn đã hủy, mã hết hạn, thử lại và kiểm tra đúng đơn. ADMIN/CUSTOMER phân quyền | Pass |
| Hồi quy AI, Catalog, Auth, giỏ, đơn, COD và Admin | Pass |

Maven verify **94 chạy, 0 lỗi, 0 bỏ qua**. Test âm dùng fixture với khóa riêng và schema `novamart_test_sepay`. Frontend build thành công. [Bản ghi SePay](SEPAY_SANDBOX_TRANSACTION.json) · [Đầu ra CLI](SEPAY_CLI_DELIVERY.txt) · [MySQL trước phát lại](MYSQL_ORDER1_BEFORE_REPLAY.json) · [MySQL sau phát lại](MYSQL_ORDER1_AFTER_REPLAY.json)
