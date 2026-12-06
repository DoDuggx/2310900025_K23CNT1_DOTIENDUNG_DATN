# Lỗi đã xử lý và giới hạn còn lại

| Tình huống | Kết quả cuối |
|---|---|
| Chuyển từ phụ kiện MacBook dưới 3 triệu sang Apple Watch cho iPhone trả 502 | Tái hiện trên Chrome. Probe cùng tập ứng viên lần lượt trả danh sách ID rỗng với lịch sử cũ và ID 9 khi bỏ lịch sử. Backend bỏ các lượt của thiết bị cũ khỏi payload Gemini khi nêu thiết bị mới, ràng buộc schema vào ID phụ kiện hợp lệ và vẫn xác thực ở Backend. Replay sau sửa trả 200, ID 3 và 9, có điều kiện iOS/watchOS. |
| So sánh ba laptop có hai SKU ASUS chung tiền tố trả yêu cầu làm rõ | SKU bản 1 TB khớp cả tiền tố SKU bản gốc. Ưu tiên trùng SKU đầy đủ và bổ sung unit test. Chrome bản cuối trả đúng ID 1, 2 và 14. |
| Hỏi RAM cao hơn sau so sánh ba laptop trả lỗi xác thực đầu ra hai lần | Schema so sánh chung cho phép nhiều tiêu chí và gợi ý mua trong khi câu chỉ xét RAM. Probe riêng trả JSON hợp lệ ở một lần gọi nên chưa xác định chính xác trường của hai phản hồi browser bị loại. Giới hạn schema cho câu hỏi xếp RAM có dữ kiện vào tiêu chí `ram`. Backend xác thực rồi đọc lại dữ liệu từ MySQL. Chrome bản cuối trả 200 và ghi hai SKU ASUS có RAM danh nghĩa cao nhất bằng nhau. |

- Nova Assistant phụ thuộc vào kết nối, model và quota Gemini. Với đầu ra sai hoặc lỗi dịch vụ, API trả mã lỗi và widget cho thử lại. Timeout và quota được kiểm bằng test double. Lỗi 503 được mô phỏng tại đường truyền Chrome.
- Phạm vi AI dựa trên catalog, dữ liệu thông số và bảy quan hệ tương thích. Cặp chưa có căn cứ hiển thị cảnh báo, ô kỹ thuật thiếu giữ null. Dung lượng RAM danh nghĩa chỉ là thông tin đối chiếu, hiệu năng cần dữ liệu riêng.
- Bài kiểm thử xác nhận các tình huống bảo mật có trong bảng AI. Kết quả không đưa ra bảo đảm chống prompt injection trong mọi tình huống.
- Phiên kiểm thử trên Chrome thật ở chế độ headless, gồm viewport mobile mô phỏng 390×844. Bảng ba sản phẩm có cuộn ngang. Các thao tác ưu tiên đã kiểm trên Chrome, các tổ hợp trình duyệt và thiết bị khác nằm ngoài đợt nghiệm thu này.
- Thanh toán trực tuyến mô phỏng chạy với profile `dev`; backend lưu trạng thái mô phỏng và lịch sử từng lượt.
- Git đang có thay đổi local từ nhiều giai đoạn. Backend local `vn.novamart` còn ở dạng untracked trong repo gốc. Kiểm tra phạm vi file và bí mật trước lần đồng bộ được cho phép.

Phản hồi kiểm thử *(hồ sơ cục bộ)* · [Tổng kết nghiệm thu](FINAL_TEST_SUMMARY.md).
