CREATE TABLE product_compatibility (
    device_product_id BIGINT NOT NULL,
    accessory_product_id BIGINT NOT NULL,
    accessory_kind VARCHAR(24) NOT NULL,
    compatibility_status VARCHAR(16) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    conditions JSON NOT NULL,
    evidence JSON NOT NULL,
    PRIMARY KEY (device_product_id, accessory_product_id),
    CONSTRAINT fk_pc_device FOREIGN KEY (device_product_id) REFERENCES products(id) ON DELETE CASCADE,
    CONSTRAINT fk_pc_accessory FOREIGN KEY (accessory_product_id) REFERENCES products(id) ON DELETE CASCADE,
    CONSTRAINT ck_pc_distinct_products CHECK (device_product_id <> accessory_product_id),
    CONSTRAINT ck_pc_kind CHECK (accessory_kind IN ('mouse','keyboard','monitor','headphones','watch','power')),
    CONSTRAINT ck_pc_status CHECK (compatibility_status IN ('compatible','conditional','incompatible','unknown')),
    CONSTRAINT ck_pc_conditions CHECK (JSON_TYPE(conditions) = 'ARRAY'
        AND (compatibility_status <> 'conditional' OR JSON_LENGTH(conditions) > 0)),
    CONSTRAINT ck_pc_evidence CHECK (JSON_TYPE(evidence) = 'ARRAY'
        AND (compatibility_status = 'unknown' OR JSON_LENGTH(evidence) > 0))
) ENGINE=InnoDB DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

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
