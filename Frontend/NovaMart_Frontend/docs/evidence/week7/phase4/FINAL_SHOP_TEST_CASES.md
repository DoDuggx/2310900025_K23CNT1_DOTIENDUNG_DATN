# Mua hàng và quản trị

Nghiệm thu ngày 06/12/2026. IT là kiểm thử tích hợp với MySQL thử nghiệm. Chrome và API sử dụng schema QA riêng cho mọi thao tác ghi. [Tổng hợp phương pháp và minh chứng](FINAL_TEST_SUMMARY.md).

| Mã ca kiểm thử | Mô tả | Dữ liệu đầu vào | Kết quả mong đợi | Kết quả thực tế | Trạng thái Pass/Fail |
|---|---|---|---|---|---|
| SHOP-01 | Đọc catalog và danh mục | GET /products và /categories | Đọc danh mục thật từ MySQL | API chính 16 sản phẩm đang bán, 12 danh mục. Chrome hiển thị catalog. | Pass |
| SHOP-02 | Tìm kiếm và lọc | Từ khóa, category, thứ tự và phân trang | Kết quả đúng bộ lọc và thứ tự | Chrome lọc Điện thoại và từ khóa iPhone, chỉ hiện iPhone 16 Pro Max. IT xác minh sort và phân trang. | Pass |
| SHOP-03 | Chi tiết sản phẩm | ID 8 và slug logitech-mx-master-3s | Dữ liệu của cùng sản phẩm | Chrome mở Logitech. IT returnsSameProductForIdAndSlug đối chiếu ID và slug. | Pass |
| SHOP-04 | Thêm sản phẩm vào giỏ | CUSTOMER bấm thêm MX Master 3S | Giỏ có dòng đúng SKU và số lượng | Chrome và MySQL thử nghiệm ghi LOG-MXM3S số lượng 1. | Pass |
| SHOP-05 | Sửa số lượng và xóa dòng | PUT và DELETE trên giỏ CUSTOMER | Giỏ cập nhật và dòng bị xóa | API trả 200. SQL đối chiếu dòng Logitech số lượng 1, tăng lên 2, rồi bị xóa. IT chạy hồi quy cùng luồng. | Pass |
| SHOP-06 | Voucher hợp lệ | NOVA10, MX Master 3S 2.490.000 đ | Giảm 249.000 đ | Chrome hiển thị mã đã áp dụng, tổng 2.241.000 đ. IT kiểm tra thêm TECH5. | Pass |
| SHOP-07 | Voucher không hợp lệ | INVALID-QA | Hiển thị lỗi | Chrome hiển thị lỗi áp mã. IT xác nhận API trả 400. | Pass |
| SHOP-08 | Tính tổng phía Backend | NOVA10, dữ liệu giá giỏ và payload totalAmount=1 | Backend dùng giá MySQL và chính sách phí, voucher | API và MySQL ghi 2.241.000 đ ở ca thử. IT kiểm tra phí, mức trần và làm tròn. | Pass |
| SHOP-09 | Tạo đơn COD | Sản phẩm còn hàng, phương thức COD | HTTP 201, lưu đơn và trừ tồn | IT replaysSameOrderWithoutConsumingCartOrStockAgainAndCancelsOnce xác minh tạo đơn COD và tồn. | Pass |
| SHOP-10 | Đặt vượt tồn | Tồn thấp, số lượng yêu cầu lớn hơn | HTTP 409, không bán vượt tồn | IT capsVoucherAndRejectsUnavailableOrExcessStock và giá trị tồn kiểm tra lại. | Pass |
| SHOP-11 | Idempotency | Gửi lại khóa với payload cũ hoặc payload khác | Dùng lại đơn, payload khác bị từ chối | IT xác nhận dùng lại ID, chỉ trừ tồn một lần và trả 409 khi payload đổi. | Pass |
| SHOP-12 | Đặt đồng thời | Cùng khóa và hai CUSTOMER cạnh tranh một sản phẩm | Không tạo trùng, không âm tồn | Hai IT kiểm tra đồng thời cùng khóa và cạnh tranh giữa hai tài khoản. | Pass |
| SHOP-13 | Hủy đơn và hoàn tồn | Đơn PENDING và yêu cầu hủy lặp | Hoàn tồn đúng một lần | IT kiểm tra trạng thái, tồn và kết quả yêu cầu hủy lặp. | Pass |
| SHOP-14 | Lịch sử đơn | CUSTOMER vừa đặt đơn mô phỏng | Hiển thị đúng đơn của tài khoản | Chrome thấy mã đơn trong bảng lịch sử. MySQL xác nhận đơn QA. | Pass |
| SHOP-15 | CRUD và ngừng bán của ADMIN | DTO hợp lệ, sửa rồi DELETE | Thêm, sửa, ngừng bán giữ ID | IT auth/admin xác minh catalog phản ánh thay đổi và bản ghi còn tồn tại. Chrome mở bảng quản trị. | Pass |
| SHOP-16 | ADMIN cập nhật tồn | Sửa stockQty qua PUT quản trị | API và MySQL phản ánh tồn mới | IT adminWritesAppearInCatalogAndDeactivationPreservesProductRow kiểm tra stockQty sau sửa. | Pass |
| SHOP-17 | ADMIN duyệt và cập nhật đơn | Luồng trạng thái của đơn COD | CONFIRMED, SHIPPING, COMPLETED theo thứ tự | IT xác minh các chuyển trạng thái và điều kiện thanh toán. Chrome mở bảng đơn quản trị. | Pass |
| SHOP-18 | Khách truy cập đơn của người khác | JWT CUSTOMER thứ hai và ID đơn đã tạo | HTTP 404 | API thực trả 404. IT xác minh thêm quyền hủy và quản trị. | Pass |
