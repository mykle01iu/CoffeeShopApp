-- Stage 3: additive extension of existing orders/order_details. Do not drop old rows.
-- Precondition: legacy databases must already provide order_details.line_total.
-- V4 only adds option snapshot columns; it never adds or overwrites line_total.
-- Run precheck_order_checkout.sql and stop if the column is absent.

ALTER TABLE `orders`
  ADD COLUMN `order_code` varchar(40) NULL,
  ADD COLUMN `customer_name` varchar(100) NULL,
  ADD COLUMN `customer_phone` varchar(16) NULL,
  ADD COLUMN `fulfillment` varchar(20) NULL,
  ADD COLUMN `address_id` bigint NULL,
  ADD COLUMN `ship_name` varchar(100) NULL,
  ADD COLUMN `ship_phone` varchar(16) NULL,
  ADD COLUMN `ship_address` text NULL,
  ADD COLUMN `ship_note` varchar(1000) NULL,
  ADD COLUMN `note` varchar(1000) NULL,
  ADD COLUMN `table_no` varchar(30) NULL,
  ADD COLUMN `store_id` bigint NULL,
  ADD COLUMN `subtotal` decimal(15,2) NOT NULL DEFAULT 0.00,
  ADD COLUMN `shipping_fee` decimal(15,2) NOT NULL DEFAULT 0.00,
  ADD COLUMN `discount_amount` decimal(15,2) NOT NULL DEFAULT 0.00,
  ADD COLUMN `tier_discount` decimal(15,2) NOT NULL DEFAULT 0.00,
  ADD COLUMN `payment_method` varchar(20) NULL,
  ADD COLUMN `payment_status` varchar(20) NULL,
  ADD COLUMN `cancel_reason` varchar(500) NULL,
  ADD COLUMN `beans_earned` int NOT NULL DEFAULT 0,
  ADD COLUMN `idempotency_key` varchar(100) NULL,
  ADD COLUMN `request_hash` char(64) NULL,
  ADD COLUMN `rating` int NULL,
  ADD COLUMN `review_text` text NULL,
  ADD COLUMN `reviewed_at` datetime(6) NULL,
  ADD COLUMN `updated_at` datetime(6) NULL;

-- Deterministic order codes use only the pre-existing primary key.
UPDATE `orders`
SET `order_code` = CONCAT('MM-LEGACY-', `id`),
    `subtotal` = `total_amount`,
    `updated_at` = `created_at`
WHERE `order_code` IS NULL;

ALTER TABLE `orders`
  MODIFY COLUMN `order_code` varchar(40) NOT NULL,
  MODIFY COLUMN `updated_at` datetime(6) NOT NULL,
  ADD UNIQUE KEY `uk_orders_order_code` (`order_code`),
  ADD UNIQUE KEY `uk_orders_user_idempotency` (`user_id`, `idempotency_key`),
  ADD KEY `idx_orders_customer_phone` (`customer_phone`);

ALTER TABLE `order_details`
  ADD COLUMN `size` varchar(10) NULL,
  ADD COLUMN `sugar_level` int NULL,
  ADD COLUMN `ice_level` varchar(20) NULL,
  ADD COLUMN `temperature` varchar(20) NULL,
  ADD COLUMN `warm_up` bit(1) NOT NULL DEFAULT 0,
  ADD COLUMN `topping_price` decimal(15,2) NOT NULL DEFAULT 0.00,
  ADD COLUMN `note` varchar(1000) NULL;

CREATE TABLE `order_detail_toppings` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `order_detail_id` bigint NOT NULL,
  `topping_id` bigint NULL,
  `topping_name` varchar(100) NOT NULL,
  `unit_price` decimal(15,2) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_order_detail_toppings_detail` (`order_detail_id`),
  CONSTRAINT `fk_order_detail_toppings_detail` FOREIGN KEY (`order_detail_id`)
      REFERENCES `order_details` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
