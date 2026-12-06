# Quy tắc xác định phụ kiện

Backend lưu kết luận theo từng cặp trong `product_compatibility`. Hai khóa ngoại về `products` biểu diễn vai trò thiết bị và phụ kiện. Cặp ID là khóa chính. Metadata gồm loại phụ kiện, trạng thái, lý do, điều kiện và các nguồn có ngày đối chiếu. Bảng giữ được nguồn và điều kiện riêng cho mỗi cặp mà không lặp hoặc ghi đè `products.specs`.

| Trạng thái | Điều kiện Backend |
|---|---|
| `compatible` | Có nguồn cho tính năng được nêu, ví dụ kết nối Bluetooth cơ bản. |
| `conditional` | Có nguồn và điều kiện có thể đọc được, ví dụ cáp HDMI hoặc bản iOS phù hợp. |
| `incompatible` | Có căn cứ chỉ ra điều kiện ghép nối không được đáp ứng. |
| `unknown` | Thiếu bản ghi được xác minh cho cặp này. |

Khi khách hỏi mua, `AiAccessoryCompatibility` giữ hai trạng thái đủ căn cứ, rồi lọc theo loại phụ kiện, ngân sách, đang bán và tồn kho dương. Gemini chỉ thấy tập đã lọc. Backend kiểm tra ID Gemini trả về và đọc lại toàn bộ cặp trước khi tạo đề xuất. Với câu hỏi về một cặp cụ thể, kết quả chưa thể mua được trả qua `compatibilityChecks` thay vì `accessories`.

| Thiết bị | Phụ kiện | Trạng thái và phạm vi |
|---|---|---|
| MacBook Pro 14 M4 Pro | Logitech MX Master 3S | `compatible` qua Bluetooth Low Energy trên macOS. |
| MacBook Pro 14 M4 Pro | Keychron Q1 Max | `compatible` qua Bluetooth 5.1 trên macOS. |
| MacBook Pro 14 M4 Pro | Dell U2723QE | `conditional` dùng cáp HDMI hỗ trợ 4K 60 Hz và chọn đầu HDMI. |
| MacBook Pro 14 M4 Pro | Sony WH-1000XM5 | `compatible` cho kết nối và phát âm thanh Bluetooth cơ bản trên macOS. |
| iPhone 16 Pro Max | Apple Watch Series 10 | `conditional` iOS 18 với watchOS 11, cần đối chiếu nếu đồng hồ đã cập nhật. |
| iPhone 16 Pro Max | Sony WH-1000XM5 | `conditional` ghép Bluetooth và kiểm tra phát âm thanh cơ bản trên iOS hiện tại. |
| Samsung Galaxy S25 Ultra | Apple Watch Series 10 | `incompatible` vì Apple yêu cầu ghép với iPhone thuộc nhóm model hỗ trợ. |
| iPhone 16 Pro Max | Anker Prime 27.650 mAh | `unknown`. Chưa có căn cứ gắn chính xác thông số cổng, chuẩn sạc và cáp với SKU. |

Kịch bản kiểm tra được thiết kế theo cổng xuất/nhận hình, thiết bị và phiên bản hệ điều hành, Bluetooth và chức năng cụ thể, hoặc chuẩn sạc và công suất theo cổng. Cùng dùng USB-C chưa đủ để xác nhận tương thích sạc hay xuất hình.

[Danh sách nguồn và phạm vi SKU](PRODUCT_SPEC_SOURCES.md).
