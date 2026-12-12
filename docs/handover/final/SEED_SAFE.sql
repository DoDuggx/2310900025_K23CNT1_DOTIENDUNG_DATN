-- NovaMart sample catalog only. Apply once after SCHEMA_V7.sql to an empty database.
-- Demo accounts are disabled until provisioned with operator-supplied passwords.
SET NAMES utf8mb4;
START TRANSACTION;
-- Dev profile only. Demo accounts are disabled and hashes use independent discarded random passwords.
INSERT INTO categories (id, name, image, sort_order) VALUES
    ('laptop', 'Laptop', 'https://images.unsplash.com/photo-1496181133206-80ce9b88a853?auto=format&fit=crop&w=700&q=80', 1),
    ('phone', 'Điện thoại', 'https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?auto=format&fit=crop&w=700&q=80', 2),
    ('audio', 'Âm thanh', 'https://images.unsplash.com/photo-1505740420928-5e560c06d30e?auto=format&fit=crop&w=1100&q=85', 3),
    ('monitor', 'Màn hình', 'https://images.unsplash.com/photo-1527443224154-c4a3942d3acf?auto=format&fit=crop&w=1100&q=85', 4),
    ('accessory', 'Phụ kiện', 'https://images.unsplash.com/photo-1587829741301-dc798b83add3?auto=format&fit=crop&w=1100&q=85', 5),
    ('wearable', 'Thiết bị đeo', 'https://images.unsplash.com/photo-1523275335684-37898b6baf30?auto=format&fit=crop&w=1100&q=85', 6),
    ('keyboard', 'Bàn phím', 'https://images.unsplash.com/photo-1587829741301-dc798b83add3?auto=format&fit=crop&w=1100&q=85', 7),
    ('mouse', 'Chuột', 'https://images.unsplash.com/photo-1527814050087-3793815479db?auto=format&fit=crop&w=1100&q=85', 8),
    ('power-bank', 'Pin dự phòng', 'https://images.unsplash.com/photo-1609091839311-d5365f9ff1c5?auto=format&fit=crop&w=1100&q=85', 9),
    ('gaming', 'Thiết bị gaming', 'https://images.unsplash.com/photo-1593642632823-8f785ba67e45?auto=format&fit=crop&w=1100&q=85', 10),
    ('workstation', 'Thiết bị văn phòng', 'https://images.unsplash.com/photo-1527443224154-c4a3942d3acf?auto=format&fit=crop&w=1100&q=85', 11),
    ('mobile-audio', 'Âm thanh di động', 'https://images.unsplash.com/photo-1505740420928-5e560c06d30e?auto=format&fit=crop&w=1100&q=85', 12);

INSERT INTO products (id, category_id, slug, name, sku, brand, price, old_price, stock_qty, description, image, gallery, specs, rating, review_count, badge, created_at) VALUES
    (1, 'laptop', 'macbook-pro-14-m4-pro', 'MacBook Pro 14 M4 Pro', 'APL-MBP14-M4P', 'Apple', 49990000, 52990000, 12, 'MacBook Pro 14 inch với chip M4 Pro, hiệu năng mạnh mẽ cho lập trình, sáng tạo nội dung và xử lý công việc chuyên sâu.', 'https://images.unsplash.com/photo-1517336714731-489689fd1ca8?auto=format&fit=crop&w=1100&q=85', '["https://images.unsplash.com/photo-1517336714731-489689fd1ca8?auto=format&fit=crop&w=1100&q=85","https://images.unsplash.com/photo-1496181133206-80ce9b88a853?auto=format&fit=crop&w=1100&q=85"]', '{"Bộ xử lý":"Apple M4 Pro","Bộ nhớ":"24GB Unified Memory","Ổ cứng":"512GB SSD","Màn hình":"14.2 inch Liquid Retina XDR","Bảo hành":"12 tháng chính hãng"}', 4.9, 128, 'Bán chạy', '2026-01-01 00:00:00'),
    (2, 'laptop', 'asus-rog-zephyrus-g16', 'ASUS ROG Zephyrus G16', 'ASU-ROG-G16', 'ASUS', 64990000, 67990000, 7, 'Laptop gaming cao cấp với thiết kế mỏng nhẹ, màn hình OLED và hiệu năng đồ họa mạnh cho công việc sáng tạo.', 'https://images.unsplash.com/photo-1593642632823-8f785ba67e45?auto=format&fit=crop&w=1100&q=85', '["https://images.unsplash.com/photo-1593642632823-8f785ba67e45?auto=format&fit=crop&w=1100&q=85","https://images.unsplash.com/photo-1588872657578-7efd1f1555ed?auto=format&fit=crop&w=1100&q=85"]', '{"Bộ xử lý":"Intel Core Ultra 9","GPU":"NVIDIA GeForce RTX 4070","Bộ nhớ":"32GB DDR5","Ổ cứng":"1TB SSD","Màn hình":"16 inch OLED 240Hz"}', 4.8, 86, 'Gaming', '2026-01-02 00:00:00'),
    (3, 'phone', 'iphone-16-pro-max', 'iPhone 16 Pro Max 256GB', 'APL-IP16PM-256', 'Apple', 31990000, 34990000, 19, 'Điện thoại cao cấp với hệ thống camera Pro, màn hình lớn và hiệu năng đáp ứng đa dạng nhu cầu.', 'https://images.unsplash.com/photo-1592750475338-74b7b21085ab?auto=format&fit=crop&w=1100&q=85', '["https://images.unsplash.com/photo-1592750475338-74b7b21085ab?auto=format&fit=crop&w=1100&q=85","https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?auto=format&fit=crop&w=1100&q=85"]', '{"Chip":"Apple A18 Pro","Màn hình":"6.9 inch Super Retina XDR","Camera":"Fusion 48MP","Bộ nhớ":"256GB","Bảo hành":"12 tháng chính hãng"}', 4.9, 214, 'Ưu đãi', '2026-01-03 00:00:00'),
    (4, 'phone', 'samsung-galaxy-s25-ultra', 'Samsung Galaxy S25 Ultra', 'SAM-S25U-256', 'Samsung', 28990000, 33990000, 14, 'Flagship Android với màn hình lớn, camera độ phân giải cao và bút S Pen phục vụ công việc.', 'https://images.unsplash.com/photo-1610945265064-0e34e5519bbf?auto=format&fit=crop&w=1100&q=85', '["https://images.unsplash.com/photo-1610945265064-0e34e5519bbf?auto=format&fit=crop&w=1100&q=85","https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?auto=format&fit=crop&w=1100&q=85"]', '{"Chip":"Snapdragon 8 Elite","Màn hình":"6.9 inch Dynamic AMOLED 2X","Camera chính":"200MP","Bộ nhớ":"256GB","Bút":"S Pen tích hợp"}', 4.8, 102, 'Mới', '2026-01-04 00:00:00'),
    (5, 'audio', 'sony-wh-1000xm5', 'Sony WH-1000XM5', 'SNY-WH1000XM5', 'Sony', 7490000, 8990000, 23, 'Tai nghe chống ồn chủ động, âm thanh chi tiết và thiết kế thoải mái cho làm việc, di chuyển.', 'https://images.unsplash.com/photo-1505740420928-5e560c06d30e?auto=format&fit=crop&w=1100&q=85', '["https://images.unsplash.com/photo-1505740420928-5e560c06d30e?auto=format&fit=crop&w=1100&q=85"]', '{"Loại":"Over-ear không dây","Chống ồn":"Active Noise Cancelling","Kết nối":"Bluetooth 5.2","Thời lượng pin":"Tối đa 30 giờ","Sạc":"USB-C"}', 4.8, 174, 'Yêu thích', '2026-01-05 00:00:00'),
    (6, 'monitor', 'dell-ultrasharp-u2723qe', 'Dell UltraSharp U2723QE', 'DEL-U2723QE', 'Dell', 13990000, 15990000, 9, 'Màn hình 4K phục vụ thiết kế và làm việc chuyên nghiệp, hỗ trợ kết nối đa dạng.', 'https://images.unsplash.com/photo-1527443224154-c4a3942d3acf?auto=format&fit=crop&w=1100&q=85', '["https://images.unsplash.com/photo-1527443224154-c4a3942d3acf?auto=format&fit=crop&w=1100&q=85"]', '{"Kích thước":"27 inch","Độ phân giải":"4K UHD","Tấm nền":"IPS Black","Kết nối":"USB-C, HDMI, DisplayPort","Bảo hành":"36 tháng"}', 4.7, 63, 'Văn phòng', '2026-01-06 00:00:00'),
    (7, 'accessory', 'keychron-q1-max', 'Keychron Q1 Max', 'KEY-Q1MAX', 'Keychron', 5190000, NULL, 16, 'Bàn phím cơ custom khung nhôm, kết nối không dây và trải nghiệm gõ cao cấp.', 'https://images.unsplash.com/photo-1587829741301-dc798b83add3?auto=format&fit=crop&w=1100&q=85', '["https://images.unsplash.com/photo-1587829741301-dc798b83add3?auto=format&fit=crop&w=1100&q=85"]', '{"Layout":"75%","Kết nối":"2.4GHz, Bluetooth, USB-C","Vỏ":"Nhôm CNC","Keycap":"PBT Double-shot","Tương thích":"Windows / macOS"}', 4.9, 48, 'Premium', '2026-01-07 00:00:00'),
    (8, 'accessory', 'logitech-mx-master-3s', 'Logitech MX Master 3S', 'LOG-MXM3S', 'Logitech', 2490000, 2890000, 31, 'Chuột công thái học cho hiệu suất làm việc, cuộn MagSpeed và cảm biến độ chính xác cao.', 'https://images.unsplash.com/photo-1527814050087-3793815479db?auto=format&fit=crop&w=1100&q=85', '["https://images.unsplash.com/photo-1527814050087-3793815479db?auto=format&fit=crop&w=1100&q=85"]', '{"Cảm biến":"8.000 DPI","Kết nối":"Bluetooth / Logi Bolt","Pin":"Sạc USB-C","Nút":"7 nút tùy chỉnh","Tương thích":"Windows / macOS / Linux"}', 4.8, 95, 'Bán chạy', '2026-01-08 00:00:00'),
    (9, 'wearable', 'apple-watch-series-10', 'Apple Watch Series 10', 'APL-AW-S10', 'Apple', 10990000, 11990000, 11, 'Đồng hồ thông minh theo dõi sức khỏe, hoạt động và thông báo trong hệ sinh thái Apple.', 'https://images.unsplash.com/photo-1523275335684-37898b6baf30?auto=format&fit=crop&w=1100&q=85', '["https://images.unsplash.com/photo-1523275335684-37898b6baf30?auto=format&fit=crop&w=1100&q=85"]', '{"Màn hình":"OLED góc rộng","Chất liệu":"Nhôm","Chống nước":"50m","Kết nối":"GPS, Bluetooth, Wi-Fi","Tương thích":"iPhone"}', 4.7, 71, 'Chính hãng', '2026-01-09 00:00:00'),
    (10, 'accessory', 'anker-prime-power-bank', 'Anker Prime Power Bank 27.650mAh', 'ANK-PRIME-27650', 'Anker', 2990000, 3490000, 26, 'Pin dự phòng dung lượng lớn, hỗ trợ sạc nhanh cho laptop và thiết bị di động.', 'https://images.unsplash.com/photo-1609091839311-d5365f9ff1c5?auto=format&fit=crop&w=1100&q=85', '["https://images.unsplash.com/photo-1609091839311-d5365f9ff1c5?auto=format&fit=crop&w=1100&q=85"]', '{"Dung lượng":"27.650mAh","Công suất":"Tối đa 250W","Cổng":"USB-C / USB-A","Màn hình":"Hiển thị trạng thái","Bảo hành":"18 tháng"}', 4.8, 56, 'Công suất cao', '2026-01-10 00:00:00'),
    (11, 'keyboard', 'key-q1max-ansi', 'Keychron Q1 Max – phiên bản ANSI', 'KEY-Q1MAX-ANSI', 'Keychron', 4990000, NULL, 5, 'Bàn phím cơ custom khung nhôm, kết nối không dây và trải nghiệm gõ cao cấp.', 'https://images.unsplash.com/photo-1587829741301-dc798b83add3?auto=format&fit=crop&w=1100&q=85', '["https://images.unsplash.com/photo-1587829741301-dc798b83add3?auto=format&fit=crop&w=1100&q=85"]', '{"Layout":"75%","Kết nối":"2.4GHz, Bluetooth, USB-C","Vỏ":"Nhôm CNC","Keycap":"PBT Double-shot","Tương thích":"Windows / macOS"}', 0, 0, NULL, '2026-01-11 00:00:00'),
    (12, 'mouse', 'log-mxm3s-gr', 'Logitech MX Master 3S – Graphite', 'LOG-MXM3S-GR', 'Logitech', 2390000, NULL, 6, 'Chuột công thái học cho hiệu suất làm việc, cuộn MagSpeed và cảm biến độ chính xác cao.', 'https://images.unsplash.com/photo-1527814050087-3793815479db?auto=format&fit=crop&w=1100&q=85', '["https://images.unsplash.com/photo-1527814050087-3793815479db?auto=format&fit=crop&w=1100&q=85"]', '{"Cảm biến":"8.000 DPI","Kết nối":"Bluetooth / Logi Bolt","Pin":"Sạc USB-C","Nút":"7 nút tùy chỉnh","Tương thích":"Windows / macOS / Linux"}', 0, 0, NULL, '2026-01-12 00:00:00'),
    (13, 'power-bank', 'ank-prime-cable', 'Anker Prime Power Bank – bản kèm cáp', 'ANK-PRIME-CABLE', 'Anker', 3190000, NULL, 7, 'Pin dự phòng dung lượng lớn, hỗ trợ sạc nhanh cho laptop và thiết bị di động.', 'https://images.unsplash.com/photo-1609091839311-d5365f9ff1c5?auto=format&fit=crop&w=1100&q=85', '["https://images.unsplash.com/photo-1609091839311-d5365f9ff1c5?auto=format&fit=crop&w=1100&q=85"]', '{"Dung lượng":"27.650mAh","Công suất":"Tối đa 250W","Cổng":"USB-C / USB-A","Màn hình":"Hiển thị trạng thái","Bảo hành":"18 tháng"}', 0, 0, NULL, '2026-01-13 00:00:00'),
    (14, 'gaming', 'asu-rog-g16-1tb', 'ASUS ROG Zephyrus G16 – bản 1TB', 'ASU-ROG-G16-1TB', 'ASUS', 62990000, NULL, 8, 'Laptop gaming cao cấp với thiết kế mỏng nhẹ, màn hình OLED và hiệu năng đồ họa mạnh cho công việc sáng tạo.', 'https://images.unsplash.com/photo-1593642632823-8f785ba67e45?auto=format&fit=crop&w=1100&q=85', '["https://images.unsplash.com/photo-1593642632823-8f785ba67e45?auto=format&fit=crop&w=1100&q=85","https://images.unsplash.com/photo-1588872657578-7efd1f1555ed?auto=format&fit=crop&w=1100&q=85"]', '{"Bộ xử lý":"Intel Core Ultra 9","GPU":"NVIDIA GeForce RTX 4070","Bộ nhớ":"32GB DDR5","Ổ cứng":"1TB SSD","Màn hình":"16 inch OLED 240Hz"}', 0, 0, NULL, '2026-01-14 00:00:00'),
    (15, 'workstation', 'del-u2723qe-office', 'Dell UltraSharp U2723QE – bộ văn phòng', 'DEL-U2723QE-OFFICE', 'Dell', 14290000, NULL, 9, 'Màn hình 4K phục vụ thiết kế và làm việc chuyên nghiệp, hỗ trợ kết nối đa dạng.', 'https://images.unsplash.com/photo-1527443224154-c4a3942d3acf?auto=format&fit=crop&w=1100&q=85', '["https://images.unsplash.com/photo-1527443224154-c4a3942d3acf?auto=format&fit=crop&w=1100&q=85"]', '{"Kích thước":"27 inch","Độ phân giải":"4K UHD","Tấm nền":"IPS Black","Kết nối":"USB-C, HDMI, DisplayPort","Bảo hành":"36 tháng"}', 0, 0, NULL, '2026-01-15 00:00:00'),
    (16, 'mobile-audio', 'sny-wh1000xm5-blk', 'Sony WH-1000XM5 – bản đen', 'SNY-WH1000XM5-BLK', 'Sony', 7290000, NULL, 0, 'Tai nghe chống ồn chủ động, âm thanh chi tiết và thiết kế thoải mái cho làm việc, di chuyển.', 'https://images.unsplash.com/photo-1505740420928-5e560c06d30e?auto=format&fit=crop&w=1100&q=85', '["https://images.unsplash.com/photo-1505740420928-5e560c06d30e?auto=format&fit=crop&w=1100&q=85"]', '{"Loại":"Over-ear không dây","Chống ồn":"Active Noise Cancelling","Kết nối":"Bluetooth 5.2","Thời lượng pin":"Tối đa 30 giờ","Sạc":"USB-C"}', 0, 0, NULL, '2026-01-16 00:00:00');

INSERT INTO users (full_name, email, password_hash, role, enabled) VALUES
    ('Quản trị viên demo', 'admin@novamart.example', '$2a$12$NoZxqJFj4/a7ZtDkTgbpSuG2wC5hi5R9Dafpz2oxRgA47WTgt7VBy', 'ADMIN', 0),
    ('Khách mẫu 1', 'customer1@novamart.example', '$2a$12$7Us6x9XybmAvq95i6RdKoOjphc1FXu0vd6W/6nb7o/4d0oDqtEc4K', 'CUSTOMER', 0),
    ('Khách mẫu 2', 'customer2@novamart.example', '$2a$12$HuI/K7XLxqIab3DClRgW4u2EPufQZC8HsK6UMRu6Ct3pBrMzuGZ6y', 'CUSTOMER', 0),
    ('Khách mẫu 3', 'customer3@novamart.example', '$2a$12$JGHLvTqpSc/moAOzePjeJ.E3D1PsFSemJzsj4MbQtUFn7pdlJJ65u', 'CUSTOMER', 0),
    ('Khách mẫu 4', 'customer4@novamart.example', '$2a$12$hGtFFJlXbUJqheVFKaF5bOaIQVrOjpRh6XrqANmq4fFkU15MKE.um', 'CUSTOMER', 0),
    ('Khách mẫu 5', 'customer5@novamart.example', '$2a$12$MgVmxZ9TAEXezOA4xFu9mu4vueuRo17wR4aeqeId0VqBcFwqUCGKO', 'CUSTOMER', 0),
    ('Khách mẫu 6', 'customer6@novamart.example', '$2a$12$2IKxjO1od7k03wNYf9CFpuNrMGkiNXGH64Og.ZFozsufRTqVWaIjK', 'CUSTOMER', 0),
    ('Khách mẫu 7', 'customer7@novamart.example', '$2a$12$w1lFfcCg6knrp01eTM7KeOph9VMQQfeqPl/vbhv3MpqQsxYJPwV0i', 'CUSTOMER', 0),
    ('Khách mẫu 8', 'customer8@novamart.example', '$2a$12$UdzRgBeKT0H4rKS3SyzKkuxqxUp8ebpVv0zR4GsO.yWo5D4XFFKzO', 'CUSTOMER', 0),
    ('Khách mẫu 9', 'customer9@novamart.example', '$2a$12$BLjwnUWmz1kOaRTcyiLC3uSzH8V1ghNCdeZGrZTGWfa6asZEaPLby', 'CUSTOMER', 0),
    ('Khách mẫu 10', 'customer10@novamart.example', '$2a$12$veRt3J0WO6qqHiIpeMq0Z.AJlvgfl987TrUSOekglYEayzAIYnEiq', 'CUSTOMER', 0),
    ('Khách mẫu 11', 'customer11@novamart.example', '$2a$12$JL9HAdSx6G2qxhrczYnv4OlUrDEetfuLjzX3Qadt1akBtE7PslNqG', 'CUSTOMER', 0);

-- Add only facts shared by the exact model represented by each seed SKU.
UPDATE products
SET specs = JSON_INSERT(specs, '$."Hệ điều hành"', 'macOS', '$."Bluetooth"', 'Bluetooth 5.3',
    '$."Cổng kết nối"', '3 × Thunderbolt 5 (USB-C, DisplayPort), HDMI, SDXC, MagSafe 3, 3.5 mm')
WHERE sku = 'APL-MBP14-M4P' AND name = 'MacBook Pro 14 M4 Pro';

UPDATE products
SET specs = JSON_INSERT(specs, '$."Hệ điều hành"', 'iOS', '$."Bluetooth"', 'Bluetooth 5.3',
    '$."Cổng kết nối"', 'USB-C, USB 3 tối đa 10 Gb/s')
WHERE sku = 'APL-IP16PM-256' AND name = 'iPhone 16 Pro Max 256GB';

UPDATE products
SET specs = JSON_INSERT(specs, '$."Tần số quét"', '60 Hz ở 3840 × 2160')
WHERE sku = 'DEL-U2723QE' AND name = 'Dell UltraSharp U2723QE';

UPDATE products
SET specs = JSON_INSERT(specs, '$."Bluetooth"', 'Bluetooth 5.1')
WHERE sku = 'KEY-Q1MAX' AND name = 'Keychron Q1 Max';

SET @pc_accessed_on = '2026-12-05';
SET @pc_mac = JSON_OBJECT('publisher','Apple','model','MacBook Pro 14-inch M4 Pro (2024)',
    'url','https://support.apple.com/en-in/121553','accessedOn',@pc_accessed_on);
SET @pc_iphone = JSON_OBJECT('publisher','Apple','model','iPhone 16 Pro Max',
    'url','https://support.apple.com/en-us/121032','accessedOn',@pc_accessed_on);
SET @pc_watch = JSON_OBJECT('publisher','Apple','model','Apple Watch Series 10',
    'url','https://support.apple.com/en-ie/118490','accessedOn',@pc_accessed_on);
SET @pc_logitech = JSON_OBJECT('publisher','Logitech','model','MX Master 3S',
    'url','https://www.logitech.com/en-us/shop/p/mx-master-3s','accessedOn',@pc_accessed_on);
SET @pc_keyboard = JSON_OBJECT('publisher','Keychron','model','Q1 Max',
    'url','https://www.keychron.com/products/keychron-q1-max-qmk-via-wireless-custom-mechanical-keyboard','accessedOn',@pc_accessed_on);
SET @pc_dell = JSON_OBJECT('publisher','Dell','model','UltraSharp U2723QE',
    'url','https://www.dell.com/en-us/shop/dell-ultrasharp-27-4k-usb-c-hub-monitor-u2723qe/apd/210-bdpf/','accessedOn',@pc_accessed_on);
SET @pc_sony_mac = JSON_OBJECT('publisher','Sony','model','WH-1000XM5 — ghép nối macOS',
    'url','https://helpguide.sony.net/mdr/wh1000xm5/v1/en/contents/TP1000536739.html','accessedOn',@pc_accessed_on);
SET @pc_sony_iphone = JSON_OBJECT('publisher','Sony','model','WH-1000XM5 — ghép nối iPhone',
    'url','https://helpguide.sony.net/mdr/wh1000xm5/v1/en/contents/TP1000534731.html','accessedOn',@pc_accessed_on);
SET @pc_apple_bluetooth = JSON_OBJECT('publisher','Apple','model','Hướng dẫn ghép phụ kiện Bluetooth với iPhone',
    'url','https://support.apple.com/en-gb/105108','accessedOn',@pc_accessed_on);
SET @pc_samsung = JSON_OBJECT('publisher','Samsung','model','Galaxy S25 Ultra',
    'url','https://images.samsung.com/is/content/samsung/assets/us/business/mobile/phones/galaxy-s25/02052025/S25_Series_B2B_Spec_Sheet_HRc.pdf','accessedOn',@pc_accessed_on);

INSERT INTO product_compatibility (device_product_id, accessory_product_id, accessory_kind,
        compatibility_status, reason, conditions, evidence)
SELECT d.id, a.id, verified.kind, verified.status, verified.reason, verified.conditions, verified.evidence
FROM (
    SELECT 'APL-MBP14-M4P' AS device_sku, 'LOG-MXM3S' AS accessory_sku, 'mouse' AS kind,
        'compatible' AS status, 'MX Master 3S hỗ trợ macOS qua Bluetooth Low Energy.' AS reason,
        JSON_ARRAY() AS conditions,
        JSON_ARRAY(CAST(@pc_mac AS JSON), CAST(@pc_logitech AS JSON)) AS evidence
    UNION ALL SELECT 'APL-MBP14-M4P', 'KEY-Q1MAX', 'keyboard', 'compatible',
        'Q1 Max hỗ trợ macOS qua Bluetooth 5.1.',
        JSON_ARRAY(), JSON_ARRAY(CAST(@pc_mac AS JSON), CAST(@pc_keyboard AS JSON))
    UNION ALL SELECT 'APL-MBP14-M4P', 'DEL-U2723QE', 'monitor', 'conditional',
        'MacBook xuất hình qua HDMI và Dell nhận HDMI, với mức 3840 × 2160 ở 60 Hz của màn hình.',
        JSON_ARRAY('Dùng cáp HDMI hỗ trợ 4K 60 Hz và chọn đầu vào HDMI trên màn hình.'),
        JSON_ARRAY(CAST(@pc_mac AS JSON), CAST(@pc_dell AS JSON))
    UNION ALL SELECT 'APL-MBP14-M4P', 'SNY-WH1000XM5', 'headphones', 'compatible',
        'Sony hướng dẫn ghép WH-1000XM5 với máy Mac qua Bluetooth cho âm thanh cơ bản.',
        JSON_ARRAY(), JSON_ARRAY(CAST(@pc_mac AS JSON), CAST(@pc_sony_mac AS JSON))
    UNION ALL SELECT 'APL-IP16PM-256', 'APL-AW-S10', 'watch', 'conditional',
        'iPhone 16 Pro Max đáp ứng nhóm model Apple hỗ trợ cho Series 10.',
        JSON_ARRAY('Tối thiểu iOS 18 với watchOS 11. Đối chiếu yêu cầu iOS nếu đồng hồ đã cập nhật watchOS mới hơn.'),
        JSON_ARRAY(CAST(@pc_iphone AS JSON), CAST(@pc_watch AS JSON))
    UNION ALL SELECT 'APL-IP16PM-256', 'SNY-WH1000XM5', 'headphones', 'conditional',
        'Apple và Sony có hướng dẫn ghép tai nghe Bluetooth với iPhone cho âm thanh cơ bản.',
        JSON_ARRAY('Ghép Bluetooth và kiểm tra phát âm thanh trên iOS hiện tại. Các tính năng nâng cao cần đối chiếu riêng.'),
        JSON_ARRAY(CAST(@pc_iphone AS JSON), CAST(@pc_apple_bluetooth AS JSON), CAST(@pc_sony_iphone AS JSON))
    UNION ALL SELECT 'SAM-S25U-256', 'APL-AW-S10', 'watch', 'incompatible',
        'Apple Watch Series 10 yêu cầu iPhone được hỗ trợ để ghép nối. Galaxy S25 Ultra dùng Android.',
        JSON_ARRAY(), JSON_ARRAY(CAST(@pc_samsung AS JSON), CAST(@pc_watch AS JSON))
) AS verified
JOIN products d ON d.sku = verified.device_sku
JOIN products a ON a.sku = verified.accessory_sku;

COMMIT;
