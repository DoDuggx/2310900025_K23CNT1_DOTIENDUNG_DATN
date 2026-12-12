# Kiểm kê dung lượng NovaMart

Kiểm kê chỉ đọc trên workspace gốc, các thư mục NovaMart ở ổ D, cache npm và kho Maven trên ổ C. Dung lượng tính theo kích thước tệp logic. Bản liệt kê đường dẫn ở `D:\NovaMart-Week8-20261210\sepay\disk-inventory.json`.

| Nhóm đề xuất dọn của VNPay QA đã dừng | Kích thước |
| --- | ---: |
| `vnpay/workspace/Frontend/NovaMart_Frontend/node_modules` | 77,7 MiB |
| Hai JAR build của Backend trong `vnpay/workspace/Backend/NovaMart_Backend/target` | 59,0 MiB |
| 9 thư mục `Cache`, `Code Cache` và `GPUCache` thuộc trình duyệt VNPay QA | 44,1 MiB |
| Tổng có thể giải phóng nếu được duyệt | **180,8 MiB** |

Cache npm và kho Maven dùng chung trên C khoảng **878,6 MiB**, phục vụ bản chính và các lần build. Kiểm kê nhận diện 100 log ngoài các vùng được giữ riêng, khoảng 0,86 MiB. Chín gói ZIP, bundle và tệp backup chiếm khoảng 15,8 MiB. So sánh SHA-256 theo cùng kích thước không phát hiện bản sao trùng byte.

Giữ MySQL QA, hồ sơ Chrome ngoài thư mục cache đã liệt kê, lockfile, báo cáo Surefire, chứng cứ, Git, cấu hình DPAPI, log và gói sao lưu.

Người dùng đã duyệt đúng 12 mục ở bảng trên. Kiểm tra đường dẫn xác nhận toàn bộ ở trong workspace VNPay và chiếm 189.598.916 byte. Cơ chế xét duyệt lệnh đã chặn thao tác xóa, kể cả lệnh chỉ nhắm đến hai tệp JAR. Dung lượng thực tế đã giải phóng là 0 MiB.
