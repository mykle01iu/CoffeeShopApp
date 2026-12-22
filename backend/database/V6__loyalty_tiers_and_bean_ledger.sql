-- Stage 5: loyalty ledger and tier policy. Does not award beans for historical orders.

CREATE TABLE `tiers` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `code` varchar(30) NOT NULL,
  `name` varchar(100) NOT NULL,
  `min_beans` bigint NOT NULL,
  `keep_beans` bigint NOT NULL,
  `earn_multiplier` decimal(8,4) NOT NULL DEFAULT 1.0000,
  `discount_percent` decimal(5,2) NOT NULL DEFAULT 0.00,
  `free_ship_per_month` int NOT NULL DEFAULT 0,
  `description` varchar(500) NULL,
  `sort_order` int NOT NULL,
  `available` bit(1) NOT NULL DEFAULT b'1',
  `created_at` datetime(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tiers_code` (`code`),
  UNIQUE KEY `uk_tiers_min_beans` (`min_beans`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Thresholds are configured; discounts, multipliers, and shipping benefits are deliberately neutral.
INSERT INTO `tiers` (`code`,`name`,`min_beans`,`keep_beans`,`earn_multiplier`,`discount_percent`,`free_ship_per_month`,`description`,`sort_order`,`available`,`created_at`,`updated_at`) VALUES
('SEED','Hạt Mầm',0,0,1.0000,0.00,0,'Default member tier',0,b'1',CURRENT_TIMESTAMP(6),CURRENT_TIMESTAMP(6)),
('SPROUT','Chồi Non',30,30,1.0000,0.00,0,'Configured threshold; benefits await policy approval',1,b'1',CURRENT_TIMESTAMP(6),CURRENT_TIMESTAMP(6)),
('GREEN_LEAF','Lá Xanh',200,200,1.0000,0.00,0,'Configured threshold; benefits await policy approval',2,b'1',CURRENT_TIMESTAMP(6),CURRENT_TIMESTAMP(6)),
('FLOWER','Hoa Gạo',600,600,1.0000,0.00,0,'Configured threshold; benefits await policy approval',3,b'1',CURRENT_TIMESTAMP(6),CURRENT_TIMESTAMP(6));

ALTER TABLE `users`
  ADD COLUMN `tier` varchar(30) NULL,
  ADD COLUMN `tier_since` datetime(6) NULL,
  ADD COLUMN `bean_balance` bigint NOT NULL DEFAULT 0,
  ADD COLUMN `tier_qualifying_beans` bigint NOT NULL DEFAULT 0;

-- Existing members start at SEED. Historical orders earn no beans during this migration.
UPDATE `users` SET `tier` = 'SEED', `tier_since` = `created_at` WHERE `tier` IS NULL;

ALTER TABLE `users`
  MODIFY COLUMN `tier` varchar(30) NOT NULL,
  MODIFY COLUMN `tier_since` datetime(6) NOT NULL,
  ADD KEY `idx_users_tier_qualifying` (`tier`, `tier_qualifying_beans`),
  ADD CONSTRAINT `fk_users_tier_code` FOREIGN KEY (`tier`) REFERENCES `tiers` (`code`) ON DELETE RESTRICT;

ALTER TABLE `orders` MODIFY COLUMN `beans_earned` bigint NOT NULL DEFAULT 0;

CREATE TABLE `bean_transactions` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `order_id` bigint NULL,
  `amount` bigint NOT NULL,
  `balance_after` bigint NOT NULL,
  `type` varchar(20) NOT NULL,
  `reference_id` varchar(100) NULL,
  `note` varchar(500) NULL,
  `performed_by` varchar(150) NOT NULL,
  `idempotency_key` varchar(140) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_bean_transactions_user_key` (`user_id`, `idempotency_key`),
  KEY `idx_bean_transactions_user_created` (`user_id`, `created_at`, `id`),
  KEY `idx_bean_transactions_order_type` (`order_id`, `type`),
  CONSTRAINT `fk_bean_transactions_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_bean_transactions_order` FOREIGN KEY (`order_id`) REFERENCES `orders` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `tier_history` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `from_tier` varchar(30) NULL,
  `to_tier` varchar(30) NOT NULL,
  `reason` varchar(150) NOT NULL,
  `changed_at` datetime(6) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_tier_history_user_changed` (`user_id`, `changed_at`, `id`),
  CONSTRAINT `fk_tier_history_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_tier_history_from` FOREIGN KEY (`from_tier`) REFERENCES `tiers` (`code`) ON DELETE RESTRICT,
  CONSTRAINT `fk_tier_history_to` FOREIGN KEY (`to_tier`) REFERENCES `tiers` (`code`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
