# Thanh toán mô phỏng và COD

Nghiệm thu ngày 06/12/2026. IT là kiểm thử tích hợp với MySQL thử nghiệm. Chrome và API sử dụng schema QA riêng cho mọi thao tác ghi. [Tổng hợp phương pháp và minh chứng](FINAL_TEST_SUMMARY.md).

| Mã ca kiểm thử | Mô tả | Dữ liệu đầu vào | Kết quả mong đợi | Kết quả thực tế | Trạng thái Pass/Fail |
|---|---|---|---|---|---|
| PAY-01 | Đặt hàng COD | Đơn mới dùng COD | Đơn COD được lưu, trạng thái theo quy tắc | IT tạo đơn COD. Luồng quản trị hoàn tất đơn cập nhật trạng thái thu tiền. | Pass |
| PAY-02 | Mô phỏng thanh toán thành công | Thao tác SUCCESS | API hiển thị PAID, MySQL ghi PAID | Chrome hiển thị đã thanh toán. MySQL có dòng PAID với số tiền 2.241.000 đ. | Pass |
| PAY-03 | Mô phỏng thanh toán thất bại | Thao tác FAILURE | Ghi FAILED và hiện nút thử lại | Chrome và MySQL xác nhận FAILED, tổng giữ 2.241.000 đ. | Pass |
| PAY-04 | Thử lại sau thất bại | FAILED rồi mở giao dịch mới | Giao dịch mới, lịch sử thất bại vẫn còn | Chrome thử lại thành công. MySQL thấy hai dòng FAILED và PAID. | Pass |
| PAY-05 | Chống thanh toán trùng | Mở lại đơn PAID, gửi SUCCESS lần hai | Dùng lại giao dịch PAID, không ghi trùng | API trả cùng ID, MySQL giữ một giao dịch trong ca kiểm tra riêng. | Pass |
| PAY-06 | Giá trị thanh toán do Backend tính | totalAmount gửi 1, voucher NOVA10 | Số tiền hợp lệ tính từ giá MySQL | API và SQL xác nhận orders.total_amount và payments.amount bằng 2.241.000 đ. | Pass |
| PAY-07 | Quyền sở hữu khi thanh toán | CUSTOMER thứ hai mở và hoàn tất đơn người khác | HTTP 404, không thay đổi trạng thái | Cả hai API trả 404. MySQL vẫn PENDING trước khi chủ đơn thực hiện. | Pass |
| PAY-08 | Đồng bộ giữa đơn và lịch sử giao dịch | Đơn SIMULATED và hai kết quả FAILED rồi PAID | Chi tiết đơn phản ánh giao dịch mới nhất | Chrome trả FAILED rồi PAID. SQL thấy orders.status=PENDING cùng lịch sử FAILED, PAID. | Pass |
