-- Stage 2: additive user profile columns and owned address book.
-- Run after V2 on a disposable MySQL database first. Existing user data is retained.

ALTER TABLE `users`
  ADD COLUMN `birthday` date NULL,
  ADD COLUMN `gender` varchar(30) NULL,
  ADD COLUMN `avatar_url` varchar(500) NULL,
  ADD COLUMN `member_code` varchar(32) NULL;

-- Give existing accounts a stable, unique code derived only from their existing primary key.
UPDATE `users`
SET `member_code` = CONCAT('MM', LPAD(CAST(`id` AS CHAR), 10, '0'))
WHERE `member_code` IS NULL;

ALTER TABLE `users`
  MODIFY COLUMN `member_code` varchar(32) NOT NULL,
  ADD UNIQUE KEY `uk_users_member_code` (`member_code`);

CREATE TABLE `addresses` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `label` varchar(30) NOT NULL,
  `custom_label` varchar(100) NULL,
  `receiver_name` varchar(100) NOT NULL,
  `receiver_phone` varchar(16) NOT NULL,
  `street` varchar(255) NOT NULL,
  `ward` varchar(100) NOT NULL,
  `district` varchar(100) NOT NULL,
  `province` varchar(100) NOT NULL,
  `detail` text NULL,
  `latitude` decimal(10,7) NULL,
  `longitude` decimal(10,7) NULL,
  `is_default` bit(1) NOT NULL DEFAULT 0,
  `default_user_id` bigint GENERATED ALWAYS AS
      (CASE WHEN `is_default` = b'1' THEN `user_id` ELSE NULL END) VIRTUAL,
  `created_at` datetime(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_addresses_one_default_per_user` (`default_user_id`),
  KEY `idx_addresses_user_default` (`user_id`, `is_default`),
  CONSTRAINT `fk_addresses_user_id` FOREIGN KEY (`user_id`)
      REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
