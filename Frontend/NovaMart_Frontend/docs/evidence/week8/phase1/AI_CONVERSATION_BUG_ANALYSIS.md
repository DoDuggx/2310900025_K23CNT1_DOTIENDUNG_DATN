# Phân tích lỗi hội thoại Nova Assistant

Kiểm tra ngày 10/12/2026 trên bản Tuần 7 `af90c7af230a3a4146ea8a71c77e4f5337ae24e8` và nhánh Tuần 8. Hai lượt tái hiện Tuần 7 dùng API thật với ngữ cảnh phụ kiện MacBook. Phản hồi đã lọc nằm tại `D:\NovaMart-Week8-20261210\baseline.json`. Hai kiểm thử khoanh vùng thất bại trước bản sửa nằm tại `qa\regression-before.log` cùng thư mục.

## A01. Laptop gaming và ngữ cảnh phụ kiện MacBook

Lượt hỏi “Mình cần laptop chơi game tầm 50 triệu, tư vấn giúp mình nhé” trả HTTP 200 và lặp lại MacBook cùng Logitech và Keychron từ lượt cũ. `AiShoppingIntent` từng dùng điều kiện có số tiền cùng lịch sử phụ kiện để chọn nhánh tiếp nối phụ kiện, nên yêu cầu laptop hiện tại đi vào xử lý tương thích.

Tầng nhận diện ưu tiên danh mục và mục tiêu rõ trong lượt hiện tại. Ngân sách nối tiếp chỉ đi cùng loại yêu cầu còn phù hợp. Catalog lọc laptop còn bán, còn hàng, có căn cứ gaming và trong khoảng 50 triệu. Kho hiện tại thiếu ứng viên thỏa các điều kiện nên trả `no_matches`. Trình duyệt xác minh rằng thẻ MacBook và phụ kiện cũ không xuất hiện trong phản hồi mới.

## A02. Valorant, GTA V và lập trình

Lượt tái hiện trả HTTP 200 với `needs_clarification` từ NovaMart. Kiểm thử trước bản sửa chứng minh từ “phù hợp” trong câu hỏi bị xem là dấu hiệu so sánh dù câu không có phép so sánh. Không tái hiện được 502 nguyên thủy. Log cũ không ghi giai đoạn từ chối nên chưa thể quy 502 về JSON, schema, định tuyến, mã sản phẩm hay phía Gemini.

Bộ nhận diện yêu cầu dấu hiệu so sánh rõ hoặc câu nối có tham chiếu phù hợp. Kiểm thử Chrome cho thấy Gemini chọn hai SKU laptop có GPU được ghi trong catalog ở lượt hỏi này. Phản hồi giải thích căn cứ cấu hình, không cam kết FPS hoặc hiệu năng từng trò chơi.

## A04. Chuyển từ điện thoại sang chuột

Ca hồi quy API phát hiện “chuyển sang mua chuột máy tính” vẫn được xem là nối tiếp vì có cụm “mẫu nào”. Danh mục điện thoại trong lượt trước lấn át chuột, dẫn đến danh sách trống. Lượt đã nêu danh mục cụ thể giờ được lọc theo danh mục mới. Kiểm thử riêng xác minh catalog nhận chuột và không dùng ID điện thoại làm ứng viên.

## Dữ liệu và xác minh phản hồi

Gemini nhận ứng viên đã lọc cùng tập mã sản phẩm và khóa thông số được phép. Model chọn mã, thứ tự ưu tiên, căn cứ và cách trình bày. Backend kiểm tra lại rồi diễn đạt từ giá, tồn kho và thuộc tính thật. Các chọn lựa SKU và tổng tiền bộ thiết bị được tính ở Backend. Khi tên mơ hồ hệ thống đưa danh sách ngắn theo nhóm, kèm giá và phiên bản, rồi chờ khách xác nhận.

Lỗi phản hồi được ghi theo giai đoạn cố định gồm JSON không đọc được, schema và trạng thái, ID ngoài tập ứng viên, khóa căn cứ lạ, dữ liệu so sánh hoặc tương thích không hợp lệ. Lỗi nhà cung cấp dùng mã HTTP khi có. Log chẩn đoán không kèm nội dung yêu cầu, phản hồi raw, dữ liệu khách, cấu hình DPAPI hay API Key. Phản hồi không hợp lệ bị chặn trước khi sinh thẻ. Người dùng có thể thử lại sau khi có lỗi khả dụng từ nhà cung cấp.
