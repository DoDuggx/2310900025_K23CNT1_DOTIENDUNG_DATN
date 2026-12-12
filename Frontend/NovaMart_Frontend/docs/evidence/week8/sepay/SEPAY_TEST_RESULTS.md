# Kết quả kiểm thử SePay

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
