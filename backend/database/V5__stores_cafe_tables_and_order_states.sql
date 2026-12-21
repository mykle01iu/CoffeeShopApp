-- Stage 4: store/table catalog and additive checkout references. Existing orders are not assigned a store/table.

CREATE TABLE `stores` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `code` varchar(30) NOT NULL,
  `name` varchar(120) NOT NULL,
  `address` varchar(500) NOT NULL,
  `phone` varchar(16) NULL,
  `opening_time` time NULL,
  `closing_time` time NULL,
  `is_open` bit(1) NOT NULL DEFAULT b'1',
  `available` bit(1) NOT NULL DEFAULT b'1',
  `created_at` datetime(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_stores_code` (`code`),
  KEY `idx_stores_available_open` (`available`, `is_open`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `cafe_tables` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `store_id` bigint NOT NULL,
  `table_number` varchar(30) NOT NULL,
  `table_name` varchar(100) NULL,
  `capacity` int NOT NULL,
  `qr_code` varchar(100) NOT NULL,
  `available` bit(1) NOT NULL DEFAULT b'1',
  `service_status` varchar(20) NOT NULL DEFAULT 'AVAILABLE',
  `created_at` datetime(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_cafe_tables_store_number` (`store_id`, `table_number`),
  UNIQUE KEY `uk_cafe_tables_qr_code` (`qr_code`),
  KEY `idx_cafe_tables_store_status` (`store_id`, `available`, `service_status`),
  CONSTRAINT `fk_cafe_tables_store` FOREIGN KEY (`store_id`) REFERENCES `stores` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

ALTER TABLE `orders`
  ADD COLUMN `store_name` varchar(120) NULL,
  ADD COLUMN `table_id` bigint NULL,
  ADD KEY `idx_orders_table_status` (`table_id`, `status`),
  ADD CONSTRAINT `fk_orders_store` FOREIGN KEY (`store_id`) REFERENCES `stores` (`id`) ON DELETE RESTRICT,
  ADD CONSTRAINT `fk_orders_table` FOREIGN KEY (`table_id`) REFERENCES `cafe_tables` (`id`) ON DELETE RESTRICT;

-- Existing status values and fulfillment snapshots are left untouched; old orders are never assigned a store/table.
