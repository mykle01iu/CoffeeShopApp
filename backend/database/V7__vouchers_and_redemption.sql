-- Stage 6: vouchers. Existing orders and loyalty ledger are preserved; no demo or production campaigns are seeded.
CREATE TABLE `vouchers` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `code` varchar(40) NOT NULL,
  `title` varchar(150) NOT NULL,
  `description` varchar(1000) NULL,
  `image_url` varchar(1000) NULL,
  `type` varchar(20) NOT NULL,
  `voucher_value` decimal(15,2) NULL,
  `max_discount` decimal(15,2) NULL,
  `min_order` decimal(15,2) NOT NULL DEFAULT 0.00,
  `start_at` datetime(6) NOT NULL,
  `end_at` datetime(6) NOT NULL,
  `usage_limit` int NULL,
  `usage_limit_per_user` int NULL,
  `bean_cost` bigint NOT NULL DEFAULT 0,
  `tier_required` varchar(30) NULL,
  `first_order_only` bit(1) NOT NULL DEFAULT b'0',
  `free_product_id` bigint NULL,
  `available` bit(1) NOT NULL DEFAULT b'1',
  `created_by` varchar(150) NULL,
  `updated_by` varchar(150) NULL,
  `created_at` datetime(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_vouchers_code` (`code`),
  KEY `idx_vouchers_active_window` (`available`,`start_at`,`end_at`),
  KEY `idx_vouchers_tier` (`tier_required`),
  CONSTRAINT `fk_vouchers_tier` FOREIGN KEY (`tier_required`) REFERENCES `tiers` (`code`) ON DELETE RESTRICT,
  CONSTRAINT `fk_vouchers_free_product` FOREIGN KEY (`free_product_id`) REFERENCES `products` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `user_vouchers` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `voucher_id` bigint NOT NULL,
  `status` varchar(20) NOT NULL,
  `source` varchar(20) NOT NULL,
  `used_order_id` bigint NULL,
  `claimed_at` datetime(6) NOT NULL,
  `used_at` datetime(6) NULL,
  `expires_at` datetime(6) NULL,
  `granted_by` varchar(150) NULL,
  `redeem_idempotency_key` varchar(140) NULL,
  `granted_by_user_id` bigint NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_vouchers_owner_voucher` (`user_id`,`voucher_id`),
  UNIQUE KEY `uk_user_voucher_redeem_key` (`redeem_idempotency_key`),
  KEY `idx_user_vouchers_wallet` (`user_id`,`status`,`claimed_at`),
  KEY `idx_user_vouchers_expiry` (`status`,`expires_at`),
  KEY `idx_user_vouchers_used_order` (`used_order_id`),
  CONSTRAINT `fk_user_vouchers_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_user_vouchers_voucher` FOREIGN KEY (`voucher_id`) REFERENCES `vouchers` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_user_vouchers_order` FOREIGN KEY (`used_order_id`) REFERENCES `orders` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_user_vouchers_grant_user` FOREIGN KEY (`granted_by_user_id`) REFERENCES `users` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

ALTER TABLE `orders`
  ADD COLUMN `user_voucher_id` bigint NULL,
  ADD COLUMN `voucher_code` varchar(40) NULL,
  ADD COLUMN `voucher_title` varchar(150) NULL,
  ADD COLUMN `voucher_type` varchar(20) NULL,
  ADD KEY `idx_orders_user_voucher` (`user_voucher_id`),
  ADD CONSTRAINT `fk_orders_user_voucher` FOREIGN KEY (`user_voucher_id`) REFERENCES `user_vouchers` (`id`) ON DELETE RESTRICT;

CREATE TABLE `voucher_usages` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_voucher_id` bigint NOT NULL,
  `order_id` bigint NOT NULL,
  `discount_amount` decimal(15,2) NOT NULL,
  `status` varchar(20) NOT NULL,
  `used_at` datetime(6) NOT NULL,
  `restored_at` datetime(6) NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_voucher_usages_order` (`user_voucher_id`,`order_id`),
  KEY `idx_voucher_usages_order_status` (`order_id`,`status`),
  CONSTRAINT `fk_voucher_usages_user_voucher` FOREIGN KEY (`user_voucher_id`) REFERENCES `user_vouchers` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_voucher_usages_order` FOREIGN KEY (`order_id`) REFERENCES `orders` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `voucher_audit_logs` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `voucher_id` bigint NOT NULL,
  `action` varchar(30) NOT NULL,
  `actor` varchar(150) NOT NULL,
  `detail` varchar(1000) NULL,
  `created_at` datetime(6) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_voucher_audit_voucher_created` (`voucher_id`,`created_at`),
  CONSTRAINT `fk_voucher_audit_voucher` FOREIGN KEY (`voucher_id`) REFERENCES `vouchers` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
