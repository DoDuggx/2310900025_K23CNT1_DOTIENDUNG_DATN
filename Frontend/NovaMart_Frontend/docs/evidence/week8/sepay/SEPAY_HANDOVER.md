# NovaMart Tuần 8 · SePay Test Mode

Ngày 12/12/2026, giờ Việt Nam. Bản QA bảo vệ dùng hai phương thức **COD** và **chuyển khoản qua SePay (VietQR – Test Mode)**. SePay xác minh webhook thật qua CLI trước khi ghi `PAID`. Các đơn `SIMULATED` cũ vẫn đọc được trong lịch sử CUSTOMER và ADMIN. Nhánh `feature/week8-sepay-sandbox` xuất phát từ checkpoint AI `b04f6f51aa043a09c3a8fcdfada7e78bfbefac15`. Mã nguồn và minh chứng VNPay được lưu trên `feature/week8-vnpay-sandbox` tại `a9b1a3b`.

## Môi trường

| Thành phần | Giá trị |
| --- | --- |
| Workspace | `D:\NovaMart-Week8-20261210\sepay\workspace` |
| Frontend QA | `http://localhost:5181/san-pham`, API thật |
| Backend QA | `http://127.0.0.1:8089` |
| MySQL QA | `127.0.0.1:56519/novamart_week8_sepay`, kiểm thử tự động dùng `novamart_test_sepay` |
| Môi trường SePay | `sandbox`, tài khoản giả lập MB Bank `0000000001`, webhook hiện có **NovaMart Payment Test** |
| Bản chính | [Frontend 5173](http://localhost:5173/san-pham), Backend 8080, MySQL 3306 Flyway V7, listener SePay Sandbox trên 8080 |

## Khởi động và demo

1. Dùng cùng tài khoản Windows và giữ MySQL QA trên loopback 56519. Chạy lệnh sau trong PowerShell. Script gọi `Start-All.ps1` với đúng cổng, lịch sử giao dịch và cấu hình QA.

   ```powershell
   cd D:\NovaMart-Week8-20261210\sepay\workspace
   powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\Start-SePayQA.ps1
   ```

2. CLI chính thức ở `D:\NovaMart-Week8-20261210\sepay\cli\node_modules\.bin\sepay.cmd` (đã kiểm tra bản 0.1.9). Nếu cần xác thực lại, chạy `sepay login --env sandbox` bằng file này và xác nhận trong trình duyệt. Webhook key được nhập ẩn bằng `Backend/NovaMart_Backend/scripts/Set-NovaMartSePay.ps1` và đọc từ DPAPI khi Backend QA khởi động. [Cài đặt CLI](https://developer.sepay.vn/vi/agents/cli/cai-dat)
3. Chạy listener cho webhook hiện có. ID đã đối chiếu nằm trong tệp local bị Git bỏ qua. Có thể lấy lại lệnh listen từ chức năng sao chép của webhook Test Mode trên dashboard.

   ```powershell
   $cli = 'D:\NovaMart-Week8-20261210\sepay\cli\node_modules\.bin\sepay.cmd'
   $qa = Get-Content -Raw .\Backend\NovaMart_Backend\.local\sepay-qa-resources.json | ConvertFrom-Json
   & $cli webhook listen --env sandbox --webhook $qa.Webhook --events payment_in --forward http://127.0.0.1:8089/api/v1/payments/sepay/webhook
   ```

4. Vào Checkout QA bằng tài khoản CUSTOMER được cấp. Chọn SePay Test Mode. Thông tin thụ hưởng và QR xuất hiện sau khi đặt. Mã là `NOVA` cộng sáu chữ số, khớp cấu hình nhận từ sáu đến tám chữ số và giới hạn 10 ký tự của CLI. Lượt có hiệu lực 30 phút. Hủy đơn hoặc thử lại từ mã hết hạn trên Sandbox.
5. Để demo mới, trên SePay chọn **Test Mode → Mô phỏng giao dịch**, tài khoản **NovaMart Test**, loại **Tiền vào**, nhập đúng số tiền và nội dung chuyển khoản. Có thể dùng `sepay sandbox simulate payment_in` với tài khoản Test Mode tương ứng. NovaMart tự kiểm tra trạng thái sau mỗi 4 giây khi lượt đang chờ. Đơn QA 2 đã thanh toán dùng được để trình bày mà không cần phát sinh lượt mới. [Mô phỏng giao dịch](https://developer.sepay.vn/vi/tien-ich-khac/test-mode/mo-phong-giao-dich)
6. Mở **Đơn hàng** từ tài khoản ADMIN đã cấp để đối chiếu. Mật khẩu demo lưu bằng DPAPI, dùng tài khoản thử nghiệm hiện có.

## Kiểm chứng và bàn giao

- **Bản chính sau chuyển đổi.** Checkout Chrome chỉ có COD và SePay VietQR Test Mode. Đơn **16** trị giá **2.390.000 VND**, mã **NOVA542942**, được chốt từ webhook thật. CLI nhận HTTP 200 lúc 21:15:03. MySQL, CUSTOMER và ADMIN ghi `PAID`. [Checkout bản chính](13-main-checkout-two-methods.png) · [QR bản chính](14-main-qr-order16.png) · [CUSTOMER](15-main-customer-order16-paid.png) · [ADMIN](16-main-admin-order16-paid.png)
- Tại Desktop, mở **NovaMart - SePay Test Mode**. Có thể chạy `Start-SePayDemo.ps1` từ workspace phát hành để dùng cổng 5173/8080 và listener Sandbox.

- **Nghiệm thu trực tiếp của người dùng ngày 12/12/2026.** Đơn QA **3** gồm **3 ASUS ROG Zephyrus G16**, tổng **194.970.000 VND**, mã `NOVA906970`. Người thử ghi nhận một webhook thành công trong một lần gửi và giao diện CUSTOMER tự chuyển sang đã thanh toán. SePay CLI đối chiếu giao dịch tiền vào thành công lúc 20:53:39. MySQL QA ghi đúng một lượt `PAID` lúc 20:53:40.723208. Admin hiển thị **Đã thanh toán**, trạng thái xử lý đơn là **Chờ xác nhận**. [Ảnh Admin đơn 3](12-admin-order3-user-acceptance.png) · [Đối chiếu SePay, MySQL và Admin](SEPAY_USER_ACCEPTANCE_ORDER3.json)

- Bản Checkout chỉ còn hai phương thức đã được kiểm tra trên Chrome. Đơn QA **2**, **2.390.000 VND**, chuyển từ `PENDING` sang `PAID` sau khi Backend nhận webhook SePay Sandbox qua CLI lúc 20:39:38. CUSTOMER và ADMIN đều hiển thị đã thanh toán. [Checkout hiện hành](08-checkout-two-methods.png) · [QR](09-qr-two-methods.png) · [CUSTOMER](10-customer-order2-paid.png) · [ADMIN](11-admin-order2-paid.png)
- **Maven verify 94/94**, Frontend build thành công. `SIMULATED` bị từ chối khi tạo đơn mới. Hai route thanh toán mô phỏng cũ bị từ chối. Lịch sử đơn cũ vẫn đọc được, và đơn QA 1 giữ nguyên thời điểm thanh toán. [Ma trận kiểm thử](SEPAY_TEST_RESULTS.md)

Minh chứng lần nghiệm thu đầu

- Đơn QA **1**, Logitech MX Master 3S – Graphite, **2.390.000 VND**, mã test `NOVA542880`. SePay Sandbox đã tạo bản ghi tiền vào lúc 20:26:13. CLI giao webhook thật lúc 20:26:15, Backend trả HTTP 200, MySQL ghi `PAID` lúc 20:26:15.413802. CUSTOMER tự đổi trạng thái, ADMIN thấy `PAID`.
- Phát lại qua CLI lúc 20:27:32 trả HTTP 200. MySQL giữ một lượt thanh toán và thời điểm thanh toán ban đầu.
- Minh chứng giao dịch Sandbox của phiên nghiệm thu đầu được giữ gồm [QR](02-qr-sepay-test.png), [CUSTOMER](03-customer-sepay-paid.png), [ADMIN](04-admin-sepay-paid.png), [giao dịch Test Mode đọc bằng CLI](05-sepay-cli-sandbox-transaction.png), [hai lần giao webhook](06-sepay-cli-delivery.png) và [MySQL PAID](07-mysql-order-paid.png).

Bản chính cục bộ đã chuyển sang SePay Test Mode. Tệp `SEPAY_CUTOVER.md` trong gói ZIP ghi kết quả V5 → V7, bản sao lưu chốt và phương án phục hồi. [Kết quả chuyển đổi và rollback](../../../../../../docs/handover/week8/SEPAY_CUTOVER.md)

[Kiến trúc và luồng thanh toán](SEPAY_ARCHITECTURE.md) · [Ma trận kiểm thử](SEPAY_TEST_RESULTS.md) · [Kiểm kê dung lượng](DISK_REVIEW.md)
