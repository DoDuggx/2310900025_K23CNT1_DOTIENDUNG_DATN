-- NovaMart MySQL 8 / Flyway V7. Import once into a new, empty schema.

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ai_consultations` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint DEFAULT NULL,
  `question` text NOT NULL,
  `reply` text NOT NULL,
  `provider` varchar(32) NOT NULL,
  `created_at` timestamp(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (`id`),
  KEY `fk_ai_consultations_user` (`user_id`),
  CONSTRAINT `fk_ai_consultations_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `cart_items` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `cart_id` bigint NOT NULL,
  `product_id` bigint NOT NULL,
  `quantity` int NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_cart_items_product` (`cart_id`,`product_id`),
  KEY `fk_cart_items_product` (`product_id`),
  CONSTRAINT `fk_cart_items_cart` FOREIGN KEY (`cart_id`) REFERENCES `carts` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_cart_items_product` FOREIGN KEY (`product_id`) REFERENCES `products` (`id`),
  CONSTRAINT `ck_cart_items_quantity` CHECK ((`quantity` > 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `carts` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `updated_at` timestamp(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_carts_user` (`user_id`),
  CONSTRAINT `fk_carts_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `categories` (
  `id` varchar(64) NOT NULL,
  `name` varchar(120) NOT NULL,
  `sort_order` int NOT NULL DEFAULT '0',
  `image` varchar(2048) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_categories_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `flyway_schema_history` (
  `installed_rank` int NOT NULL,
  `version` varchar(50) DEFAULT NULL,
  `description` varchar(200) NOT NULL,
  `type` varchar(20) NOT NULL,
  `script` varchar(1000) NOT NULL,
  `checksum` int DEFAULT NULL,
  `installed_by` varchar(100) NOT NULL,
  `installed_on` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `execution_time` int NOT NULL,
  `success` tinyint(1) NOT NULL,
  PRIMARY KEY (`installed_rank`),
  KEY `flyway_schema_history_s_idx` (`success`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `order_items` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `order_id` bigint NOT NULL,
  `product_id` bigint NOT NULL,
  `product_name` varchar(200) NOT NULL,
  `product_sku` varchar(64) NOT NULL,
  `unit_price` bigint NOT NULL,
  `quantity` int NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_order_items_product` (`order_id`,`product_id`),
  KEY `fk_order_items_product` (`product_id`),
  CONSTRAINT `fk_order_items_order` FOREIGN KEY (`order_id`) REFERENCES `orders` (`id`),
  CONSTRAINT `fk_order_items_product` FOREIGN KEY (`product_id`) REFERENCES `products` (`id`),
  CONSTRAINT `ck_order_items_quantity` CHECK (((`quantity` > 0) and (`unit_price` >= 0)))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `orders` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint DEFAULT NULL,
  `order_code` varchar(40) NOT NULL,
  `recipient_name` varchar(160) NOT NULL,
  `recipient_phone` varchar(24) NOT NULL,
  `recipient_email` varchar(254) NOT NULL,
  `shipping_address` varchar(500) NOT NULL,
  `note` varchar(1000) DEFAULT NULL,
  `voucher_code` varchar(64) DEFAULT NULL,
  `subtotal` bigint NOT NULL,
  `discount_amount` bigint NOT NULL DEFAULT '0',
  `shipping_fee` bigint NOT NULL DEFAULT '0',
  `total_amount` bigint NOT NULL,
  `payment_method` varchar(20) NOT NULL,
  `status` varchar(20) NOT NULL DEFAULT 'PENDING',
  `created_at` timestamp(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  `idempotency_key` varchar(128) CHARACTER SET ascii COLLATE ascii_bin DEFAULT NULL,
  `request_hash` char(64) CHARACTER SET ascii COLLATE ascii_bin DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_orders_code` (`order_code`),
  UNIQUE KEY `uq_orders_idempotency` (`user_id`,`idempotency_key`),
  KEY `ix_orders_user_created` (`user_id`,`created_at`,`id`),
  KEY `ix_orders_status_created` (`status`,`created_at`,`id`),
  CONSTRAINT `fk_orders_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE SET NULL,
  CONSTRAINT `ck_orders_amount` CHECK (((`subtotal` >= 0) and (`discount_amount` between 0 and `subtotal`) and (`shipping_fee` >= 0) and (`total_amount` = ((`subtotal` - `discount_amount`) + `shipping_fee`)))),
  CONSTRAINT `ck_orders_idempotency_pair` CHECK (((`idempotency_key` is null) = (`request_hash` is null))),
  CONSTRAINT `ck_orders_method` CHECK ((`payment_method` in (_utf8mb4'COD',_utf8mb4'BANK_TRANSFER',_utf8mb4'VNPAY',_utf8mb4'SIMULATED',_utf8mb4'SEPAY_TEST'))),
  CONSTRAINT `ck_orders_status` CHECK ((`status` in (_utf8mb4'PENDING',_utf8mb4'CONFIRMED',_utf8mb4'SHIPPING',_utf8mb4'COMPLETED',_utf8mb4'CANCELLED')))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `payments` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `order_id` bigint NOT NULL,
  `provider` varchar(32) NOT NULL,
  `transaction_ref` varchar(100) DEFAULT NULL,
  `amount` bigint NOT NULL,
  `status` varchar(20) NOT NULL DEFAULT 'PENDING',
  `paid_at` timestamp(6) NULL DEFAULT NULL,
  `created_at` timestamp(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  `sepay_transaction_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_payments_provider_ref` (`provider`,`transaction_ref`),
  UNIQUE KEY `uq_payments_sepay_transaction` (`sepay_transaction_id`),
  KEY `ix_payments_order_attempt` (`order_id`,`id`),
  CONSTRAINT `fk_payments_order` FOREIGN KEY (`order_id`) REFERENCES `orders` (`id`),
  CONSTRAINT `ck_payments_amount` CHECK ((`amount` >= 0)),
  CONSTRAINT `ck_payments_status` CHECK ((`status` in (_utf8mb4'PENDING',_utf8mb4'PAID',_utf8mb4'FAILED',_utf8mb4'EXPIRED',_utf8mb4'REFUNDED')))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `product_compatibility` (
  `device_product_id` bigint NOT NULL,
  `accessory_product_id` bigint NOT NULL,
  `accessory_kind` varchar(24) NOT NULL,
  `compatibility_status` varchar(16) NOT NULL,
  `reason` varchar(500) NOT NULL,
  `conditions` json NOT NULL,
  `evidence` json NOT NULL,
  PRIMARY KEY (`device_product_id`,`accessory_product_id`),
  KEY `fk_pc_accessory` (`accessory_product_id`),
  CONSTRAINT `fk_pc_accessory` FOREIGN KEY (`accessory_product_id`) REFERENCES `products` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_pc_device` FOREIGN KEY (`device_product_id`) REFERENCES `products` (`id`) ON DELETE CASCADE,
  CONSTRAINT `ck_pc_conditions` CHECK (((json_type(`conditions`) = _utf8mb4'ARRAY') and ((`compatibility_status` <> _utf8mb4'conditional') or (json_length(`conditions`) > 0)))),
  CONSTRAINT `ck_pc_distinct_products` CHECK ((`device_product_id` <> `accessory_product_id`)),
  CONSTRAINT `ck_pc_evidence` CHECK (((json_type(`evidence`) = _utf8mb4'ARRAY') and ((`compatibility_status` = _utf8mb4'unknown') or (json_length(`evidence`) > 0)))),
  CONSTRAINT `ck_pc_kind` CHECK ((`accessory_kind` in (_utf8mb4'mouse',_utf8mb4'keyboard',_utf8mb4'monitor',_utf8mb4'headphones',_utf8mb4'watch',_utf8mb4'power'))),
  CONSTRAINT `ck_pc_status` CHECK ((`compatibility_status` in (_utf8mb4'compatible',_utf8mb4'conditional',_utf8mb4'incompatible',_utf8mb4'unknown')))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `products` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `category_id` varchar(64) NOT NULL,
  `slug` varchar(160) NOT NULL,
  `name` varchar(200) NOT NULL,
  `sku` varchar(64) NOT NULL,
  `brand` varchar(100) NOT NULL,
  `price` bigint NOT NULL,
  `old_price` bigint DEFAULT NULL,
  `stock_qty` int NOT NULL DEFAULT '0',
  `description` text,
  `image` varchar(2048) DEFAULT NULL,
  `gallery` json NOT NULL,
  `specs` json NOT NULL,
  `rating` decimal(3,2) NOT NULL DEFAULT '0.00',
  `review_count` int NOT NULL DEFAULT '0',
  `badge` varchar(80) DEFAULT NULL,
  `active` tinyint(1) NOT NULL DEFAULT '1',
  `created_at` timestamp(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_products_slug` (`slug`),
  UNIQUE KEY `uq_products_sku` (`sku`),
  KEY `ix_products_category_active` (`category_id`,`active`),
  KEY `ix_products_brand_active` (`brand`,`active`),
  KEY `ix_products_price_active` (`price`,`active`),
  CONSTRAINT `fk_products_category` FOREIGN KEY (`category_id`) REFERENCES `categories` (`id`),
  CONSTRAINT `ck_products_gallery` CHECK ((json_type(`gallery`) = _utf8mb4'ARRAY')),
  CONSTRAINT `ck_products_price` CHECK (((`price` between 0 and 9007199254740991) and ((`old_price` is null) or ((`old_price` > `price`) and (`old_price` <= 9007199254740991))))),
  CONSTRAINT `ck_products_rating` CHECK (((`rating` between 0 and 5) and (`review_count` >= 0))),
  CONSTRAINT `ck_products_specs` CHECK ((json_type(`specs`) = _utf8mb4'OBJECT')),
  CONSTRAINT `ck_products_stock` CHECK ((`stock_qty` >= 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `users` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `full_name` varchar(160) NOT NULL,
  `email` varchar(254) NOT NULL,
  `password_hash` varchar(255) NOT NULL,
  `role` varchar(16) NOT NULL DEFAULT 'CUSTOMER',
  `enabled` tinyint(1) NOT NULL DEFAULT '1',
  `created_at` timestamp(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_users_email` (`email`),
  CONSTRAINT `ck_users_role` CHECK ((`role` in (_utf8mb4'CUSTOMER',_utf8mb4'ADMIN'))),
  CONSTRAINT `ck_users_role_canonical` CHECK (((`role` collate utf8mb4_0900_as_cs) in (_utf8mb4'CUSTOMER',_utf8mb4'ADMIN')))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;


-- Migration metadata only. V2/V5 sample rows are in SEED_SAFE.sql.
INSERT INTO flyway_schema_history (installed_rank,version,description,type,script,checksum,installed_by,execution_time,success) VALUES
(1, '1', 'create novamart schema', 'SQL', 'V1__create_novamart_schema.sql', 1781322125, 'novamart-release', 0, 1),
(2, '2', 'seed dev catalog and users', 'SQL', 'V2__seed_dev_catalog_and_users.sql', 477299312, 'novamart-release', 0, 1),
(3, '3', 'enforce canonical user role', 'SQL', 'V3__enforce_canonical_user_role.sql', -612120233, 'novamart-release', 0, 1),
(4, '4', 'order idempotency and simulated payment', 'SQL', 'V4__order_idempotency_and_simulated_payment.sql', -1973118998, 'novamart-release', 0, 1),
(5, '5', 'add verified product compatibility', 'SQL', 'V5__add_verified_product_compatibility.sql', -1681989723, 'novamart-release', 0, 1),
(6, '7', 'add sepay test payment', 'SQL', 'V7__add_sepay_test_payment.sql', -2077249889, 'novamart-release', 0, 1);
