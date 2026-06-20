CREATE DATABASE IF NOT EXISTS resume_maker DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE resume_maker;

CREATE TABLE IF NOT EXISTS `user` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `username` VARCHAR(50) NOT NULL UNIQUE,
    `password` VARCHAR(255) NOT NULL,
    `nickname` VARCHAR(50),
    `avatar` VARCHAR(500),
    `role` VARCHAR(20) DEFAULT 'USER',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `resume_template` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `name` VARCHAR(100) NOT NULL,
    `description` VARCHAR(500),
    `cover_image` VARCHAR(500),
    `layout_config` JSON,
    `style_config` JSON,
    `is_system` TINYINT DEFAULT 0,
    `created_by` BIGINT,
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `template_module` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `template_id` BIGINT NOT NULL,
    `module_type` VARCHAR(50) NOT NULL,
    `module_name` VARCHAR(100) NOT NULL,
    `order_index` INT DEFAULT 0,
    `config_json` JSON
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `resume` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id` BIGINT NOT NULL,
    `template_id` BIGINT,
    `name` VARCHAR(100) NOT NULL,
    `is_template` TINYINT DEFAULT 0,
    `status` VARCHAR(20) DEFAULT 'draft',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
ALTER TABLE resume ADD COLUMN style_config TEXT AFTER `name`;

CREATE TABLE IF NOT EXISTS `resume_module_data` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `resume_id` BIGINT NOT NULL,
    `module_type` VARCHAR(50),
    `module_name` VARCHAR(100),
    `order_index` INT DEFAULT 0,
    `data_json` JSON
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `resume_parse_task` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id` BIGINT NOT NULL,
    `file_url` VARCHAR(500),
    `status` VARCHAR(20) DEFAULT 'parsing',
    `result_json` JSON,
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
