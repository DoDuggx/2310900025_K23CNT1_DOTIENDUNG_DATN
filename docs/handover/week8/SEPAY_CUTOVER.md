# Chuyển phiên bản bảo vệ NovaMart sang SePay Test Mode

## Phạm vi và điểm khôi phục

- Điểm nghiệm thu ứng dụng là `0e24fedc805a6ee04b766d878863234881cebf48`, nhánh `feature/week8-sepay-sandbox`. Nhánh chuẩn bị `release/novamart-sepay-defense` bổ sung launcher, bước Flyway vận hành và tài liệu. Checkout giữ đúng COD và SePay VietQR Test Mode. Luồng SePay do webhook có chữ ký xác nhận. Lịch sử `SIMULATED` vẫn đọc được.
- Cổng chính `5173/8080` hiện chạy từ workspace gốc dưới `D:\Đồ án tốt nghiệp\2310900025_K23CNT1_DOTIENDUNG_DATN`, gồm trạng thái Git chưa commit. Cả nguồn đang chạy và checkpoint AI `b04f6f5` tại `D:\NovaMart-Week7-Release-20261206\integration` được sao lưu. JAR đang phục vụ cổng 8080 được nhận diện từ tiến trình và sao lưu theo SHA-256.
- Bản sao lưu riêng ở `D:\NovaMart-Week8-20261210\release-prep\private-backup-20261212-204749`. Chứa nguồn thực tế, hai Git bundle, cấu hình local, JAR, gói QA, MySQL V5 và kết quả thử khôi phục. ACL giới hạn tài khoản Windows hiện tại và SYSTEM. DPAPI và SePay CLI dùng lại cùng tài khoản Windows. Nếu đổi tài khoản Windows, xác thực CLI và nhập lại khóa qua cửa sổ ẩn.
- Nhánh VNPay `feature/week8-vnpay-sandbox` giữ ở `a9b1a3b`. Các migration đã áp dụng trong lịch sử và cơ sở dữ liệu QA VNPay được giữ.

## Kết quả diễn tập

- Bản sao đầy đủ `novamart_db_v5_full.sql` được tạo bằng quyền root với routine, event và trigger, qua kết nối chỉ đọc. Kiểm kê có 11 bảng, 0 view, 0 trigger, 0 routine, 0 event. File trùng SHA-256 với ảnh chụp đã khôi phục vào hai schema riêng trên `127.0.0.1:56519`. Cả hai bản phục hồi ở V5 và xuất lại đúng hash. `FULL-BACKUP-VERIFIED.json` và `SHA256SUMS.txt` lưu kết quả. DPAPI của MySQL, JWT, Gemini và SePay trong bản sao giải mã được bằng tài khoản Windows hiện tại.
- Flyway kiểm tra chỉ đọc trên MySQL chính báo đúng V5 và duy nhất `V7__add_sepay_test_payment.sql` đang chờ. Bản phục hồi `novamart_release_rehearsal` áp dụng đúng một migration, sau đó validate ở V7. Không có V6 trong danh sách. **15 đơn, 17 dòng hàng, 18 lượt thanh toán, 22 tài khoản và các bảng còn lại** khớp từng giá trị cũ với bản phục hồi V5. V7 mở rộng miền phương thức đặt hàng và thêm cột ID SePay nullable với ràng buộc duy nhất.
- Bản phục hồi `novamart_release_rollback` giữ V5. JAR cũ chạy thử trên 8091 và trả catalog gồm 16 sản phẩm đang bán, 12 danh mục, khớp ứng viên V7. Ứng viên trên cổng 5182 và 8090 trả HTTP 200, bật SePay và kiểm tra thành công đăng nhập/lịch sử CUSTOMER, ADMIN. Maven verify 94/94 và Frontend build thành công. Listener SePay Sandbox thực tế tiếp tục phục vụ QA 8089. Bước thử giao dịch trên bản chính chờ duyệt chuyển đổi.
- Người dùng nghiệm thu trực tiếp trên QA 5181 với đơn 3, ba ASUS ROG Zephyrus G16, 194.970.000 VND và mã `NOVA906970`. Đã đối chiếu SePay CLI, MySQL QA và Admin. [Biên bản đối chiếu đơn QA 3](../../../Frontend/NovaMart_Frontend/docs/evidence/week8/sepay/SEPAY_USER_ACCEPTANCE_ORDER3.json)

## Chuyển đổi sau khi được duyệt riêng

1. Tạm ngừng truy cập bản chính trong cửa sổ chuyển đổi. Xác minh tiến trình 5173, 8080 và SePay CLI QA đang phục vụ 8089 rồi dừng đúng các tiến trình đó khi bắt đầu. Giữ MySQL80 và máy QA. Không đổi tập tin ở workspace gốc hoặc workspace AI.
2. Tạo bản sao MySQL V5 đầy đủ mới trong thư mục riêng sau khi dừng các luồng ghi. Dùng snapshot giao dịch, bao gồm routine, event và trigger. Lấy SHA-256, đối chiếu metadata, kiểm tra khôi phục trên cổng 56519 và xác nhận không có ghi mới kể từ ảnh chụp. Giữ cấu hình DPAPI và JAR cũ để phục hồi nhanh. [Quyền của mysqldump](https://dev.mysql.com/doc/refman/8.0/en/mysqldump.html)
3. Chạy `scripts/Invoke-SePayV7.ps1 -Target Main` để xem kế hoạch chỉ đọc. Sau khi xác nhận đúng bản V5, đúng một migration V7 và đã có phê duyệt, chạy cùng script với `-Apply -BackupFile <đường-dẫn-dump-V5-đã-xác-minh>`. Script kiểm tra cặp hash và yêu cầu 8080, 5173 đã dừng. Flyway giữ nguyên lịch sử V1–V5 và ghi V7. Không chạy V6, repair, reset hoặc seed lại cơ sở dữ liệu.
4. Tại `D:\NovaMart-Week8-20261210\release-prep\workspace`, chạy `powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\Start-SePayDemo.ps1`. Kiểm tra cổng chính 5173, 8080, đúng dữ liệu từ MySQL thật và listener `--env sandbox` nhận đúng webhook hiện tại, chuyển tiếp duy nhất về loopback 8080. `-CheckOnly` kiểm tra cấu hình CLI trước khi chuyển. Launcher báo xung đột nếu webhook vẫn được luồng QA nhận.
5. Chạy kiểm thử hồi quy tách biệt khỏi MySQL chính. Trên bản chính kiểm tra bằng Chrome và API các luồng Catalog, danh mục, sản phẩm, giỏ, mã giảm giá, quyền CUSTOMER/ADMIN, lịch sử cũ, COD và Nova Assistant. Dùng một lượt Nova Assistant kiểm tra cấu hình thực tế trong quota. Thử một giao dịch SePay Test Mode mới bằng tài khoản giả lập, đối chiếu chữ ký webhook, CLI HTTP 200, MySQL và hai vai trò. Xác minh Checkout có đúng hai lựa chọn và đường dẫn tự xác nhận cũ bị từ chối.
6. Sau khi nghiệm thu, dùng launcher này cho buổi bảo vệ. Cập nhật shortcut của máy nếu cần. Merge hoặc push GitHub là quyết định riêng của người dùng.

## Rollback

- Dừng launcher ứng viên và listener mới đúng chủ sở hữu khi Flyway lỗi, lịch sử sai lệch, cổng khởi động lỗi hoặc hồi quy thất bại. Lưu bản chụp và log lỗi trong thư mục riêng trước khi đụng tới dữ liệu. MySQL DDL có implicit commit, vì vậy lỗi giữa các câu ALTER có thể để lại thay đổi một phần. [Flyway xử lý giao dịch migration](https://documentation.red-gate.com/fd/schema-model-273973399.html)
- Khi cả hai phiên bản đã dừng ghi và chưa phát sinh dữ liệu kể từ snapshot V5, khôi phục bản đầy đủ đã xác minh theo quyết định rollback, so sánh số dòng, dấu vân tay và Flyway V5 rồi khởi động lại workspace gốc với JAR/config đã sao lưu, giữ 5173/8080. Bản sao của trạng thái V7 được giữ để điều tra.
- Nếu đã có đơn, webhook hoặc ghi dữ liệu sau snapshot, sao lưu thêm trạng thái hiện tại rồi đối soát các ghi phát sinh trước khi thay thế dữ liệu. Ưu tiên giữ bản chính ở chế độ ngừng nhận ghi cho đến khi có phương án bảo toàn các giao dịch đó.

Trạng thái ở bước chuẩn bị. MySQL chính vẫn V5. Cần phê duyệt riêng trước migration, chuyển phiên bản chính và bất kỳ merge/push nào.
