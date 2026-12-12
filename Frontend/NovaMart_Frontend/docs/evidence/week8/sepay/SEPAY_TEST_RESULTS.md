# Kết quả kiểm thử SePay

## SePay Test Mode thực tế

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
| Hồi quy AI, Catalog, Auth, giỏ, đơn, COD, mô phỏng và Admin | Pass |

Maven verify **94 chạy, 0 lỗi, 0 bỏ qua**. Test âm dùng fixture với khóa riêng và schema `novamart_test_sepay`. Frontend build thành công. [Bản ghi SePay](SEPAY_SANDBOX_TRANSACTION.json) · [Đầu ra CLI](SEPAY_CLI_DELIVERY.txt) · [MySQL trước phát lại](MYSQL_ORDER1_BEFORE_REPLAY.json) · [MySQL sau phát lại](MYSQL_ORDER1_AFTER_REPLAY.json)
