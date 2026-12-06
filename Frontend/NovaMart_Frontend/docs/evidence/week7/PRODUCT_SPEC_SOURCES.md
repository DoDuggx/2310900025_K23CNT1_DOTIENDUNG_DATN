# Nguồn thông số và phạm vi áp dụng

Đối chiếu ngày 05/12/2026. Mỗi nguồn áp dụng cho SKU/model ghi trong bảng. Các giá, tồn kho và thông số riêng của từng cấu hình trong kết quả chat lấy từ catalog NovaMart.

| SKU local | Dữ liệu đối chiếu hoặc bổ sung | Nguồn chính thức |
|---|---|---|
| `APL-MBP14-M4P` | MacBook Pro 14-inch M4 Pro (2024). Bổ sung macOS, Bluetooth 5.3 và cổng Thunderbolt 5/DisplayPort, HDMI, SDXC, MagSafe 3, 3.5 mm. | [Apple 121553](https://support.apple.com/en-in/121553) |
| `APL-IP16PM-256` | iPhone 16 Pro Max. Bổ sung iOS, Bluetooth 5.3 và USB-C hỗ trợ USB 3 tối đa 10 Gb/s. Dung lượng RAM và pin tính theo mAh chưa có trong catalog. | [Apple 121032](https://support.apple.com/vi-vn/121032) |
| `DEL-U2723QE` | U2723QE nhận HDMI và 3840 × 2160 ở 60 Hz. Bổ sung trường tần số quét cho mẫu này. | [Dell U2723QE](https://www.dell.com/en-us/shop/dell-ultrasharp-27-4k-usb-c-hub-monitor-u2723qe/apd/210-bdpf/) |
| `KEY-Q1MAX` | Keychron Q1 Max hỗ trợ Bluetooth 5.1 và macOS. Bổ sung phiên bản Bluetooth cho SKU cơ bản. | [Keychron Q1 Max](https://www.keychron.com/products/keychron-q1-max-qmk-via-wireless-custom-mechanical-keyboard) |
| `LOG-MXM3S` | Logitech công bố kết nối Bluetooth Low Energy và hỗ trợ macOS. Phạm vi xác minh là kết nối cơ bản. | [Thông số MX Master 3S](https://support.logi.com/hc/en-au/articles/5218070669847-Specification-MX-Master-3S) · [Trang sản phẩm Logitech](https://www.logitech.com/en-us/shop/p/mx-master-3s) |
| `SNY-WH1000XM5` | Sony mô tả cách ghép WH-1000XM5 với Mac và iPhone. Hỗ trợ iPhone 16 Pro Max được giới hạn ở âm thanh Bluetooth cơ bản có điều kiện. | [Sony cho Mac](https://helpguide.sony.net/mdr/wh1000xm5/v1/en/contents/TP1000536739.html) · [Sony cho iPhone](https://helpguide.sony.net/mdr/wh1000xm5/v1/en/contents/TP1000534731.html) · [Apple ghép phụ kiện Bluetooth](https://support.apple.com/en-gb/105108) |
| `APL-AW-S10` | Series 10 hỗ trợ iPhone XS hoặc mới hơn, bắt đầu từ iOS 18 với watchOS 11. Bản watchOS mới hơn có thể yêu cầu bản iOS tương ứng. | [Apple Watch và iPhone](https://support.apple.com/en-ie/118490) |
| `SAM-S25U-256` | Galaxy S25 Ultra chạy Android. Dữ kiện này dùng để kiểm tra điều kiện ghép đồng hồ, không dùng điền bản Android hiện tại vào catalog. | [Samsung Galaxy S25 Series](https://images.samsung.com/is/content/samsung/assets/us/business/mobile/phones/galaxy-s25/02052025/S25_Series_B2B_Spec_Sheet_HRc.pdf) |
| `ASU-ROG-G16`, `ASU-ROG-G16-1TB` | ASUS có dòng GU605 với nhiều biến thể. Hai SKU local thiếu mã cấu hình GU605 đầy đủ, nên giữ nguyên CPU, GPU và cấu hình đã có trong MySQL. Cổng, hệ điều hành và trọng lượng vẫn thiếu. | [ASUS ROG Zephyrus G16 2024 GU605](https://rog.asus.com/uy/laptops/rog-zephyrus/rog-zephyrus-g16-2024/spec/) |
| `ANK-PRIME-27650` | Catalog ghi 27.650 mAh và tối đa 250 W nhưng thiếu mã nhà sản xuất đã xác minh trên sản phẩm, chuẩn sạc theo từng cổng và thông số cáp theo SKU. Chưa xác nhận cặp với iPhone. | [Anker Prime Power Bank A1340](https://www.anker.com/products/a1340-250w-power-bank?variant=42691851190422) |

V5 chỉ thêm khóa JSON còn thiếu bằng `JSON_INSERT` tại bốn SKU đầu tiên. Điều kiện tương thích của V5 đi theo đúng cặp SKU đã duyệt. Các biến thể Graphite, ANSI, bản đen, bộ văn phòng và bản kèm cáp cần được xác minh và thêm bản ghi riêng trước khi mở rộng phạm vi đề xuất.
