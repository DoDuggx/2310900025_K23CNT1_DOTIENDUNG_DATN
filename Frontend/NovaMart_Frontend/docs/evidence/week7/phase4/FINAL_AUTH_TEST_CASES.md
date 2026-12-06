# Xác thực và phân quyền

Nghiệm thu ngày 06/12/2026. IT là kiểm thử tích hợp với MySQL thử nghiệm. Chrome và API sử dụng schema QA riêng cho mọi thao tác ghi. [Tổng hợp phương pháp và minh chứng](FINAL_TEST_SUMMARY.md).

| Mã ca kiểm thử | Mô tả | Dữ liệu đầu vào | Kết quả mong đợi | Kết quả thực tế | Trạng thái Pass/Fail |
|---|---|---|---|---|---|
| AUTH-01 | Đăng ký hợp lệ | Email mới, tên và mật khẩu đạt điều kiện | Tạo tài khoản CUSTOMER, mật khẩu được băm | API 201. MySQL xác nhận role CUSTOMER và định dạng BCrypt, không in hash. | Pass |
| AUTH-02 | Đăng ký email trùng | Email đã đăng ký | Từ chối tạo tài khoản thứ hai | API 409. IT xác minh ràng buộc email duy nhất. | Pass |
| AUTH-03 | Đăng nhập CUSTOMER | Tài khoản QA hợp lệ | JWT được cấp, mở tài khoản khách hàng | API 200 với role CUSTOMER. Chrome hiển thị hồ sơ và lịch sử đơn. | Pass |
| AUTH-04 | Sai mật khẩu | Email đúng, mật khẩu sai | Từ chối đăng nhập | API 401, không hiển thị dữ liệu phiên. | Pass |
| AUTH-05 | Đăng nhập ADMIN | Tài khoản QA role ADMIN | Truy cập quản trị | Chrome hiển thị console quản trị. IT xác minh quyền theo role. | Pass |
| AUTH-06 | Truy cập tài nguyên riêng khi là khách | GET /cart không có xác thực | HTTP 401 | API trả 401. Chrome chuyển đường dẫn lịch sử đơn tới đăng nhập sau khi đăng xuất. | Pass |
| AUTH-07 | CUSTOMER gọi API quản trị | JWT CUSTOMER và GET /admin/products | HTTP 403 | API trả 403. | Pass |
| AUTH-08 | ADMIN gọi chức năng CUSTOMER | JWT ADMIN và API giỏ | HTTP 403, không ghi giỏ | API ghi giỏ trả 403. SQL xác nhận giỏ của ADMIN thử nghiệm không có dòng. Chrome Giai đoạn 3 xác nhận nút thêm bị khóa. | Pass |
| AUTH-09 | JWT hết hạn hoặc sai | JWT hết hạn do test cấp và JWT sai cấu trúc | HTTP 401 | IT rejectsMalformedAndExpiredJwt xác minh cả hai fixture. | Pass |
| AUTH-10 | Đăng xuất | Phiên CUSTOMER trên Chrome | Xóa dữ liệu phiên và bảo vệ route đơn | Chrome xác nhận khóa sessionStorage đã xóa, /don-hang mở /dang-nhap. | Pass |
