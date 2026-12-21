-- Migration: Stage 1 - Product Sizes and Toppings
-- Created: 2026-12-21
-- Description: Add support for product sizes (M, L) and toppings

ALTER TABLE `products`
  ADD COLUMN `is_new` bit(1) NOT NULL DEFAULT 0,
  ADD COLUMN `is_bestseller` bit(1) NOT NULL DEFAULT 0,
  ADD COLUMN `supports_sugar` bit(1) NOT NULL DEFAULT 0,
  ADD COLUMN `supports_ice` bit(1) NOT NULL DEFAULT 0,
  ADD COLUMN `supports_temperature` bit(1) NOT NULL DEFAULT 0;

-- Create product_sizes table
CREATE TABLE IF NOT EXISTS `product_sizes` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `product_id` bigint NOT NULL,
  `size` varchar(10) COLLATE utf8mb4_unicode_ci NOT NULL,
  `price_addition` decimal(10,2) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_product_sizes_product_size` (`product_id`, `size`),
  KEY `fk_product_sizes_product_id` (`product_id`),
  CONSTRAINT `fk_product_sizes_product_id` FOREIGN KEY (`product_id`) REFERENCES `products` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Create toppings table
CREATE TABLE IF NOT EXISTS `toppings` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `description` text COLLATE utf8mb4_unicode_ci,
  `price` decimal(10,2) NOT NULL,
  `available` bit(1) NOT NULL DEFAULT 1,
  `created_at` datetime(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_toppings_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Create product_toppings table (junction table)
CREATE TABLE IF NOT EXISTS `product_toppings` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `product_id` bigint NOT NULL,
  `topping_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_product_toppings` (`product_id`, `topping_id`),
  KEY `fk_product_toppings_topping_id` (`topping_id`),
  CONSTRAINT `fk_product_toppings_product_id` FOREIGN KEY (`product_id`) REFERENCES `products` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_product_toppings_topping_id` FOREIGN KEY (`topping_id`) REFERENCES `toppings` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
