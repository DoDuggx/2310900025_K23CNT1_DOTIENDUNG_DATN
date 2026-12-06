# NovaMart – Minh chứng kiểm thử tuần 6

Kiểm thử ngày 29/11/2026 trên Windows, Java 21 và dịch vụ MySQL80 **8.0.43 tại localhost:3306**. Backend cơ sở chạy trên cổng 8080. Phiên Chrome dùng Frontend localhost:5174 và Backend 127.0.0.1:8081, cùng schema `novamart_db`, do cổng 5173 đã có tiến trình khác.

| Mã | Mô tả | Dữ liệu đầu vào | Kết quả mong đợi | Kết quả thực tế | Pass/Fail |
|---|---|---|---|---|---|
| DB-01 | Kết nối MySQL chính | Tài khoản ứng dụng qua cấu hình DPAPI | MySQL80, schema `novamart_db` | Xác nhận cổng 3306, MySQL 8.0.43, tài khoản `novamart_app@127.0.0.1` | Pass |
| DB-02 | Xác thực schema và seed | Schema trống trước lần chạy, profile `dev` | Flyway V1–V3 thành công | 3 migration thành công, 12 danh mục và 16 sản phẩm seed đang bán | Pass |
| AUTH-01 | Đăng ký hợp lệ | Email mới và mật khẩu thử nghiệm | HTTP 201, vai trò CUSTOMER | Java và Chrome nhận 201. Xác nhận BCrypt cost 12 trong MySQL. | Pass |
| AUTH-02 | Đăng ký email trùng | Gửi lại email vừa đăng ký | HTTP 409, báo trùng email | API trả 409, Chrome hiển thị “Email này đã được đăng ký.” | Pass |
| AUTH-03 | Ngăn tự cấp quyền | Đăng ký gửi thêm `role=ADMIN` | Tài khoản chỉ nhận CUSTOMER | API trả CUSTOMER, quyền lưu thực tế là CUSTOMER | Pass |
| AUTH-04 | Kiểm tra dữ liệu đầu vào | Email sai định dạng, thiếu trường hoặc mật khẩu toàn khoảng trắng | HTTP 400 | Kiểm thử HTTP nhận 400 | Pass |
| AUTH-05 | Đăng nhập CUSTOMER | Tài khoản CUSTOMER demo, mật khẩu nhập cục bộ | HTTP 200, hồ sơ CUSTOMER | Chrome và HTTP nhận 200, trang tài khoản hiển thị CUSTOMER | Pass |
| AUTH-06 | Đăng nhập sai | Email demo hợp lệ, mật khẩu khác | HTTP 401, thông báo rõ ràng | Chrome nhận 401 và hiển thị “Email hoặc mật khẩu không đúng.” | Pass |
| AUTH-07 | JWT không hợp lệ | Bearer token sai định dạng | HTTP 401, xóa phiên Frontend | Backend trả 401, Chrome về đăng nhập và hiện thông báo phiên hết hạn | Pass |
| AUTH-08 | JWT hết hạn | JWT có chữ ký hợp lệ với `exp` trong quá khứ | HTTP 401 | Spring Boot trả 401 trong kiểm thử tích hợp. Chrome kiểm tra riêng việc hết hạn cục bộ và chuyển về đăng nhập. | Pass |
| AUTH-09 | Đăng xuất | Nhấn Đăng xuất trên trang tài khoản | Phiên trên tab được xóa, quay về đăng nhập | Chrome quay về trang đăng nhập | Pass |
| ADMIN-01 | Bảo vệ Admin khi chưa đăng nhập | Mở `/admin`, gọi API thiếu token | Chuyển tới đăng nhập, API 401 | Chrome chuyển đúng trang, HTTP nhận 401 | Pass |
| ADMIN-02 | Chặn CUSTOMER ở Admin | JWT của CUSTOMER | HTTP 403, UI từ chối truy cập | Chrome nhận 403 khi gọi API, route hiển thị “Truy cập bị từ chối” | Pass |
| ADMIN-03 | Đăng nhập ADMIN và tải danh sách | Tài khoản ADMIN demo | HTTP 200, hiển thị sản phẩm MySQL | Chrome hiển thị ADMIN và danh sách có SKU seed | Pass |
| ADMIN-04 | Thêm sản phẩm | SKU và slug mới, giá 15.990.000, tồn kho 6, RAM 16 GB | HTTP 201, xuất hiện trong Admin | Chrome nhận 201 và hiển thị “Đã thêm sản phẩm.” | Pass |
| ADMIN-05 | Chặn SKU và slug trùng | Lần lượt thử SKU trùng, slug trùng | HTTP 409 ở cả hai trường hợp | Kiểm thử HTTP nhận 409 cho từng trường | Pass |
| ADMIN-06 | Chặn giá và tồn kho âm | Giá -1 hoặc tồn kho -1 | HTTP 400 | Kiểm thử HTTP nhận 400 cho từng trường | Pass |
| ADMIN-07 | Sửa sản phẩm | Đổi tên, giá 16.990.000, tồn kho 9 và RAM 32 GB | HTTP 200, storefront tải dữ liệu mới | Chrome nhận 200, bảng Admin cập nhật, trang chi tiết hiển thị tên mới và RAM 32 GB | Pass |
| ADMIN-08 | Ngừng bán | Xác nhận thao tác Ngừng bán | HTTP 204, storefront 404, SQL giữ sản phẩm | Kiểm thử HTTP xác nhận 204 và `active=false`. Chrome hiện thông báo ngừng bán và trang chi tiết nhận 404. | Pass |
| CAT-01 | Hồi quy catalog | Danh mục, phân trang, lọc, chi tiết theo ID và slug | API catalog tiếp tục hoạt động | 6 bài MVC và 3 bài tích hợp catalog đạt trong cùng Maven verify | Pass |
| BUILD-01 | Build dự án | Maven verify và npm.cmd run build | Hai build thành công | Maven 13/13 bài đạt, 0 lỗi, 0 bỏ qua. Vite build thành công. | Pass |

## Ảnh trình duyệt

Các ảnh chụp ở kích thước 1440 × 1000. Hai địa chỉ email hiển thị là tài khoản demo thuộc miền `novamart.example`.

1. Giao diện đăng nhập *(hồ sơ cục bộ)*
2. Tài khoản CUSTOMER *(hồ sơ cục bộ)*
3. Tài khoản ADMIN *(hồ sơ cục bộ)*
4. Danh sách quản trị từ MySQL *(hồ sơ cục bộ)*
5. Thêm sản phẩm thành công *(hồ sơ cục bộ)*
6. Sửa sản phẩm thành công *(hồ sơ cục bộ)*

Sau đợt kiểm thử giai đoạn 2, các sản phẩm thử nghiệm được ngừng bán và các tài khoản đăng ký thử được vô hiệu hóa.

## Giai đoạn 3 – Giỏ hàng, đặt hàng và thanh toán mô phỏng

Xác minh trên MySQL80 8.0.43, schema `novamart_db`, cổng 3306. Kết quả cuối của Maven `verify` là **20 bài đạt, 0 lỗi, 0 bỏ qua**, gồm 6 MockMvc và 14 tích hợp MySQL. 13 bài của giai đoạn 1–2 vẫn đạt. `npm.cmd run build` thành công với cấu hình kết nối API.

| Mã | Mô tả | Dữ liệu đầu vào | Kết quả mong đợi | Kết quả thực tế | Pass/Fail |
|---|---|---|---|---|---|
| CART-01 | Đồng bộ và sửa giỏ | Thêm sản phẩm, đặt số lượng 2, tải giỏ, xóa | Giỏ MySQL trả đúng số lượng và bỏ dòng sau khi xóa | Kiểm thử tích hợp nhận `200` ở các thao tác. Chrome thực hiện thêm, tăng và giảm số lượng. | Pass |
| CART-02 | Tách giỏ demo cũ | Bản ghi localStorage trùng ID với sản phẩm thật | Giỏ tài khoản lấy dữ liệu MySQL | Chrome đăng nhập và thấy giỏ tài khoản trống, không có tên hay giá từ giỏ demo cũ. | Pass |
| QUOTE-01 | NOVA10 và mức trần | Tiền hàng 1.250.010 đồng và 12.000.000 đồng | Giảm 125.001 đồng và 1.000.000 đồng | MySQL/API trả đúng cả hai mức. Chrome áp NOVA10 cho đơn COD. | Pass |
| QUOTE-02 | TECH5, phí giao và làm tròn | 1.250.010 đồng và 2.500.020 đồng tiền hàng | TECH5 giảm 62.501 đồng ở ca đầu. Phí 30.000 đồng ở ca đầu và 0 đồng ở ca thứ hai. | API cho tổng 1.217.509 đồng ở ca TECH5 và 2.250.018 đồng ở ca NOVA10 đủ điều kiện miễn phí. Chrome áp TECH5 cho đơn mô phỏng. | Pass |
| QUOTE-03 | Voucher sai | Mã `WRONG` | HTTP `400` | Kiểm thử tích hợp và Chrome nhận `400`. | Pass |
| ORD-01 | Đặt hàng và tính lại tiền máy chủ | Đơn COD, gửi thêm tổng tiền 1 đồng | HTTP `201`, tổng tính theo DB và tồn giảm | Kiểm thử tích hợp nhận tổng đúng 4.000.000 đồng. Chrome tạo đơn COD 2.241.000 đồng và hiển thị mã đơn MySQL. | Pass |
| ORD-02 | Từ chối hàng không đủ điều kiện | Đặt 2 khi tồn 1, tồn 0 hoặc sản phẩm ngừng bán | `409`, tồn giữ nguyên | Cả ba yêu cầu bị từ chối. Số tồn trong MySQL lần lượt vẫn là 1, 0 và 5. | Pass |
| ORD-03 | Hai khách đặt sản phẩm cuối cùng | Hai JWT và hai yêu cầu đồng thời, tồn ban đầu 1 | Chỉ một đơn được tạo | Kết quả một `201` và một `409`. MySQL trả tồn bằng 0. | Pass |
| ORD-04 | Gửi lại khóa sau khi đặt | Cùng khóa và payload, sau đó dùng cùng khóa với số lượng khác | Cùng payload trả cùng đơn. Payload khác trả `409`. | ID đơn giữ nguyên và tồn chỉ giảm một lần. Yêu cầu đổi số lượng nhận `409`. | Pass |
| ORD-05 | Cùng khóa tại cùng thời điểm | Hai yêu cầu đồng thời từ cùng tài khoản, cùng payload và `Idempotency-Key` | Một đơn, một lượt COD, tồn giảm một | Cả hai phản hồi `201` có cùng ID. SQL đếm một đơn, một dòng thanh toán và tồn từ 2 xuống 1. | Pass |
| ORD-06 | Lịch sử và quyền sở hữu | JWT của chủ đơn và khách thứ hai | Chủ xem được đơn, khách thứ hai nhận `404` | API trả đúng khi xem chi tiết và khi khách khác thử hủy. Chrome xác minh lịch sử và chi tiết đơn đã lưu. | Pass |
| PAY-01 | Thanh toán thất bại | Chọn `FAILURE` trong mô phỏng | Giao dịch `FAILED`, đơn vẫn chờ | API và Chrome xác nhận `FAILED`. MySQL lưu lượt thất bại. | Pass |
| PAY-02 | Thử lại và thanh toán thành công | Lượt mới sau `FAILED`, chọn `SUCCESS` và gửi lại cùng kết quả | Lượt mới `PAID`, không tạo giao dịch dư hoặc trừ tồn thêm | Có đúng hai lượt. Chrome và MySQL xác nhận `FAILED` rồi `PAID`, với đơn vẫn `PENDING`. Kiểm thử SQL xác nhận tồn chỉ giảm lúc đặt. | Pass |
| PAY-03 | Hủy đơn và hoàn tồn | Hủy COD hai lần và hủy đơn mô phỏng đã trả | Hoàn tồn đúng một lần. COD chờ chuyển `EXPIRED`, mô phỏng đã trả chuyển `REFUNDED`. | Kiểm thử HTTP và SQL xác nhận cả hai tình huống. | Pass |
| PAY-04 | Hủy trước khi mở thanh toán | Đơn mô phỏng chưa có giao dịch | Đơn `CANCELLED`, thanh toán `EXPIRED`, hoàn tồn mà không tạo giao dịch | Kiểm thử xác nhận cả chi tiết và lịch sử báo `EXPIRED`. Danh sách giao dịch vẫn rỗng và tồn từ 1 tăng lại 2. | Pass |
| AORD-01 | Chặn CUSTOMER truy cập quản trị đơn | JWT của CUSTOMER gửi `GET /admin/orders` | HTTP `403` | Kiểm thử tích hợp nhận `403`. | Pass |
| AORD-02 | Admin tìm, lọc, duyệt và chuyển trạng thái | ADMIN, mã đơn và trạng thái `PENDING` | Lọc đúng đơn, duyệt hợp lệ, từ chối nhảy trạng thái | Chrome tìm, lọc và duyệt COD thành `CONFIRMED`. Kiểm thử tích hợp đi tiếp `SHIPPING → COMPLETED`, COD chuyển `PAID`; nhảy trạng thái và hủy đơn đã hoàn tất nhận `409`. | Pass |
| AORD-03 | Dashboard lấy số liệu MySQL | Mở tổng quan sau khi xử lý đơn | Hiển thị thống kê đơn thật | Kiểm thử API xác nhận doanh thu đơn hoàn tất. Chrome hiển thị mục thống kê từ Backend. | Pass |
| RUN-03 | Chạy Frontend, Backend và MySQL chính | Frontend preview 5173, API 8080, MySQL80 3306 | Màn hình sản phẩm và đơn tải dữ liệu đã lưu | Chrome đọc catalog, đơn COD đã xác nhận và hai lượt thanh toán mô phỏng của đơn đã có. Lần kiểm tra này chỉ đọc và giữ nguyên ảnh. | Pass |

### Ảnh giai đoạn 3

7. Giỏ áp dụng voucher *(hồ sơ cục bộ)*
8. Checkout *(hồ sơ cục bộ)*
9. Đặt hàng thành công và chi tiết đơn *(hồ sơ cục bộ)*
10. Lịch sử đơn hàng *(hồ sơ cục bộ)*
11. Thanh toán mô phỏng thất bại *(hồ sơ cục bộ)*
12. Thanh toán mô phỏng thành công sau khi thử lại *(hồ sơ cục bộ)*
13. Admin quản lý đơn hàng *(hồ sơ cục bộ)*
14. Admin duyệt đơn thành công *(hồ sơ cục bộ)*

[Minh chứng truy vấn MySQL đã ẩn thông tin nhạy cảm](MYSQL_EVIDENCE.md)
