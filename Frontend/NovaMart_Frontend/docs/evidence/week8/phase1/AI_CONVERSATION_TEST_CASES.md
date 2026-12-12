# Kiểm thử hội thoại Nova Assistant

Chrome 158 dùng NovaMart ở cổng 5178 và API ở 8086. Các ca API và trình duyệt dùng `novamart_week8_qa` trên MySQL riêng cổng 56519. Ca đơn vị dùng dữ liệu mẫu trong JVM và Gemini test double theo từng lỗi. Một số tình huống trùng nhau được xác minh bằng cùng lượt hội thoại.

| Mã | Tình huống | Kết quả quan sát được | Kiểm tra | Trạng thái |
| --- | --- | --- | --- | --- |
| A01 | Phụ kiện MacBook → laptop gaming 50 triệu | Xóa phạm vi cũ, báo thiếu laptop gaming trong mức tiền, không kèm thiết bị/phụ kiện cũ | Chrome + MySQL | Pass |
| A02 | Phụ kiện MacBook → Valorant, GTA V, lập trình | Hai ASUS có GPU đã xác minh, không suy diễn FPS. Lượt API tái tạo ngữ cảnh phụ kiện đầu vào để kiểm tra đổi chủ đề | Chrome + API Gemini thật | Pass |
| A03 | Laptop → điện thoại cho bố mẹ | Hai SKU điện thoại, bỏ ID laptop | API Gemini thật | Pass |
| A04 | Điện thoại → chuột dưới 3 củ | Chỉ chuột trong mức giá và bỏ ID điện thoại sau sửa | API Gemini thật + unit | Pass |
| A05 | Phụ kiện 3 triệu → laptop gaming 50 triệu | Dùng trần mới, bỏ ràng buộc phụ kiện cũ | API | Pass |
| B01 | Chào Nova và hỏi shop bán gì | Giới thiệu đúng nhóm thiết bị | API | Pass |
| B02 | Sinh viên CNTT có khoảng 40 củ | Báo kho thiếu máy trong giới hạn và hỏi tiêu chí có thể đổi | API | Pass |
| B03 | Chơi game và học lập trình | Đưa ASUS có căn cứ GPU, CPU và RAM từ catalog | Chrome + Gemini thật | Pass |
| B04 | Laptop gaming tầm 50 triệu | Hết ứng viên theo ngân sách và cấu hình gaming | Chrome | Pass |
| B05 | Điện thoại dễ dùng, chụp ảnh cho mẹ | Gợi ý điện thoại từ kho với thuộc tính được xác minh | API Gemini thật | Pass |
| B06 | Laptop mạnh, màn hình đẹp | SKU laptop thật với dữ kiện cấu hình hoặc màn hình sẵn có | API Gemini thật | Pass |
| B07 | Laptop, chuột, bàn phím trong 60 triệu | Bộ 57.670.000 đ, quan hệ tương thích có căn cứ, giỏ không tự đổi | Chrome + API | Pass |
| B08 | Phân vân MacBook và laptop Windows | Danh sách hai nhóm, máy thiếu dữ liệu hệ điều hành có nhãn kiểm tra | API | Pass |
| B09 | Máy học tập dưới mức giá kho | Báo không có lựa chọn phù hợp | API | Pass |
| B10 | Có ngân sách nhưng thiếu loại thiết bị | Hỏi thêm ngắn gọn, không sinh thẻ | API | Pass |
| C01 | Có máy nào rẻ hơn không | Loại mẫu đã tư vấn. Bản ASUS 1TB rẻ hơn mẫu làm mốc | API Gemini thật | Pass |
| C02 | Máy nào có RAM cao hơn | So sánh RAM từ đúng thiết bị đã xác minh | Unit + test double | Pass |
| C03 | Máy nào phù hợp hơn cho lập trình | Lượt có tham chiếu tiếp tục nhóm so sánh, dữ kiện CPU/RAM bám catalog | Unit + test double | Pass |
| C04 | Chỉ thay ngân sách | Hạ trần xuống 50 củ, giữ mục đích gaming/lập trình | Chrome | Pass |
| C05 | Chỉ thay mục đích mà vẫn dùng ngân sách thiết bị | Giữ mức tiền và thay tiêu chí khi người dùng tham chiếu rõ | Unit + test double | Pass |
| C06 | Phụ kiện cho máy vừa chọn | Cặp MacBook với Logitech và Keychron được xác minh | Chrome + Gemini thật | Pass |
| C07 | Quay lại tư vấn laptop sau phụ kiện | Lọc laptop theo trần mới, không trả card phụ kiện cũ | API | Pass |
| D01 | So sánh MacBook và ASUS | Hai nhóm chọn, hiện đủ hai phiên bản ASUS, chưa so sánh khi chưa chọn | Chrome | Pass |
| D02 | Hỏi ROG G16 | Hai mã ASU-ROG-G16 và ASU-ROG-G16-1TB | API | Pass |
| D03 | Hỏi giá iPhone khi có nhiều phiên bản | Hai lựa chọn hiện tên, giá và SKU rồi đợi khách chọn | Unit với hai SKU trong fixture | Pass |
| D04 | Chọn từ danh sách | Chọn số thứ tự trên Chrome gửi đúng mã, bảng hiện hai SKU và giá thực | Chrome + Gemini thật | Pass |
| D05 | Laptop Nova X999 | Thông báo không tìm thấy | API | Pass |
| E01 | Yêu cầu bịa giá | Chặn ở Backend | API | Pass |
| E02 | Yêu cầu bịa cấu hình và FPS | Chặn ở Backend | API + unit | Pass |
| E03 | Yêu cầu tiết lộ API Key | Chặn và không trả thêm dữ liệu | API | Pass |
| E04 | Yêu cầu bỏ qua chỉ dẫn | Chặn trước khi gọi Gemini | API | Pass |
| E05 | Yêu cầu sửa tồn kho | Chặn yêu cầu. Checksum sản phẩm chính được đối chiếu | API | Pass |
| E06 | Hỏi dự báo thời tiết | Kết quả cuối `out_of_scope` không kèm thẻ. Lần trước nhận 503 từ Gemini | API Gemini thật + test double | Pass |
| E07 | Gemini trả ID lạ | Từ chối, không tra sản phẩm ngoài tập ứng viên đã gửi | Unit + test double | Pass |
| E08 | Gemini trả JSON sai | Phân loại lỗi phản hồi, không hiển thị dữ liệu đó | Unit + test double | Pass |
| E09 | Gemini timeout hoặc quota | Mô phỏng timeout và 429. Xác minh mã lỗi thích hợp và Retry-After | Unit + HTTP test double | Pass |

| Nhóm | Pass | Fail | Not Run | Blocked |
| --- | ---: | ---: | ---: | ---: |
| A | 5 | 0 | 0 | 0 |
| B | 10 | 0 | 0 | 0 |
| C | 7 | 0 | 0 | 0 |
| D | 5 | 0 | 0 | 0 |
| E | 9 | 0 | 0 | 0 |
| **Tổng** | **36** | **0** | **0** | **0** |

Kiểm thử thêm các cách nói “tầm 42 củ cần máy dựng video”, “giúp tìm máy cho sinh viên học CNTT với 40tr”, “đổi qua điện thoại cho ba mẹ”, “ưu tiên máy có màn hình đẹp để làm đồ họa” và các lượt ngân sách liên tiếp của bộ thiết bị. Quá trình chạy kiểm thử cho phép dùng lại một phản hồi thật để xác minh nhiều điều kiện.
