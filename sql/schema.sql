-- ============================================================================
-- DonorNexa — Smart Emergency Blood-Donor Coordination Portal
-- Database Schema Definition (MySQL 8.0 / InnoDB / utf8mb4)
-- Strictly 3NF Normalized, Foreign Key Constraints, and Indexes
-- ============================================================================

CREATE DATABASE IF NOT EXISTS `donornexa_db`
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE `donornexa_db`;

-- Disable foreign key checks during schema rebuild
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------------------------------------------------------
-- 1. Table: system_settings
-- Stores platform-level dynamic operational parameters (e.g. cooldown period)
-- ----------------------------------------------------------------------------
DROP TABLE IF EXISTS `system_settings`;
CREATE TABLE `system_settings` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `setting_key` VARCHAR(100) NOT NULL,
    `setting_value` VARCHAR(255) NOT NULL,
    `description` VARCHAR(255) DEFAULT NULL,
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT `uk_settings_key` UNIQUE (`setting_key`),
    INDEX `idx_settings_key` (`setting_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 2. Table: provinces
-- Geographic administrative territories of Pakistan
-- ----------------------------------------------------------------------------
DROP TABLE IF EXISTS `provinces`;
CREATE TABLE `provinces` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `name` VARCHAR(100) NOT NULL,
    CONSTRAINT `uk_provinces_name` UNIQUE (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 3. Table: cities
-- Cities mapped to respective provinces
-- ----------------------------------------------------------------------------
DROP TABLE IF EXISTS `cities`;
CREATE TABLE `cities` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `name` VARCHAR(100) NOT NULL,
    `province_id` BIGINT NOT NULL,
    CONSTRAINT `uk_cities_name_province` UNIQUE (`name`, `province_id`),
    CONSTRAINT `fk_cities_province` FOREIGN KEY (`province_id`)
        REFERENCES `provinces` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
    INDEX `idx_cities_province_id` (`province_id`),
    INDEX `idx_cities_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 4. Table: users
-- Core authentication and principal account records
-- ----------------------------------------------------------------------------
DROP TABLE IF EXISTS `users`;
CREATE TABLE `users` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `full_name` VARCHAR(120) NOT NULL,
    `email` VARCHAR(120) NOT NULL,
    `password` VARCHAR(255) NOT NULL,
    `phone_number` VARCHAR(20) NOT NULL,
    `role` ENUM('ADMIN', 'DONOR', 'HOSPITAL') NOT NULL,
    `account_status` ENUM('ACTIVE', 'SUSPENDED', 'INACTIVE') NOT NULL DEFAULT 'ACTIVE',
    `is_enabled` BOOLEAN NOT NULL DEFAULT TRUE,
    `email_verified` BOOLEAN NOT NULL DEFAULT FALSE,
    `last_login` DATETIME DEFAULT NULL,
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT `uk_users_email` UNIQUE (`email`),
    CONSTRAINT `uk_users_phone` UNIQUE (`phone_number`),
    INDEX `idx_users_role` (`role`),
    INDEX `idx_users_status` (`account_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 5. Table: hospitals
-- Healthcare institutions submitting emergency blood requests
-- ----------------------------------------------------------------------------
DROP TABLE IF EXISTS `hospitals`;
CREATE TABLE `hospitals` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id` BIGINT NOT NULL,
    `hospital_name` VARCHAR(150) NOT NULL,
    `license_number` VARCHAR(60) NOT NULL,
    `licence_file` VARCHAR(255) DEFAULT NULL,
    `address` VARCHAR(255) NOT NULL,
    `city_id` BIGINT NOT NULL,
    `contact_person_name` VARCHAR(120) NOT NULL,
    `contact_person_phone` VARCHAR(20) NOT NULL,
    `verification_status` ENUM('PENDING', 'VERIFIED', 'REJECTED') NOT NULL DEFAULT 'PENDING',
    `verification_date` DATETIME DEFAULT NULL,
    `rejection_reason` VARCHAR(500) DEFAULT NULL,
    `trust_score` INT NOT NULL DEFAULT 100,
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT `uk_hospitals_user` UNIQUE (`user_id`),
    CONSTRAINT `uk_hospitals_license` UNIQUE (`license_number`),
    CONSTRAINT `fk_hospitals_user` FOREIGN KEY (`user_id`)
        REFERENCES `users` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT `fk_hospitals_city` FOREIGN KEY (`city_id`)
        REFERENCES `cities` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
    INDEX `idx_hospitals_status` (`verification_status`),
    INDEX `idx_hospitals_city_id` (`city_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 6. Table: donors
-- Voluntary blood donors with health parameters and availability
-- ----------------------------------------------------------------------------
DROP TABLE IF EXISTS `donors`;
CREATE TABLE `donors` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id` BIGINT NOT NULL,
    `blood_group` ENUM('A_POSITIVE', 'A_NEGATIVE', 'B_POSITIVE', 'B_NEGATIVE', 'AB_POSITIVE', 'AB_NEGATIVE', 'O_POSITIVE', 'O_NEGATIVE') NOT NULL,
    `gender` ENUM('MALE', 'FEMALE', 'OTHER') NOT NULL,
    `date_of_birth` DATE NOT NULL,
    `weight` DECIMAL(5,2) NOT NULL,
    `city_id` BIGINT NOT NULL,
    `residential_address` VARCHAR(255) DEFAULT NULL,
    `availability` ENUM('AVAILABLE', 'UNAVAILABLE', 'ON_COOLDOWN') NOT NULL DEFAULT 'AVAILABLE',
    `verification_status` ENUM('PENDING', 'VERIFIED', 'REJECTED') NOT NULL DEFAULT 'PENDING',
    `last_donation_date` DATE DEFAULT NULL,
    `donation_count` INT NOT NULL DEFAULT 0,
    `photo` VARCHAR(255) DEFAULT NULL,
    `rejection_reason` VARCHAR(500) DEFAULT NULL,
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT `uk_donors_user` UNIQUE (`user_id`),
    CONSTRAINT `fk_donors_user` FOREIGN KEY (`user_id`)
        REFERENCES `users` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT `fk_donors_city` FOREIGN KEY (`city_id`)
        REFERENCES `cities` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
    INDEX `idx_donors_blood_group` (`blood_group`),
    INDEX `idx_donors_availability` (`availability`),
    INDEX `idx_donors_city_id` (`city_id`),
    INDEX `idx_donors_verification` (`verification_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 7. Table: blood_requests
-- Hospital emergency blood requisition demands
-- ----------------------------------------------------------------------------
DROP TABLE IF EXISTS `blood_requests`;
CREATE TABLE `blood_requests` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `hospital_id` BIGINT NOT NULL,
    `patient_name` VARCHAR(120) NOT NULL,
    `patient_contact` VARCHAR(20) DEFAULT NULL,
    `blood_group` ENUM('A_POSITIVE', 'A_NEGATIVE', 'B_POSITIVE', 'B_NEGATIVE', 'AB_POSITIVE', 'AB_NEGATIVE', 'O_POSITIVE', 'O_NEGATIVE') NOT NULL,
    `units_required` INT NOT NULL,
    `units_fulfilled` INT NOT NULL DEFAULT 0,
    `units_reserved` INT NOT NULL DEFAULT 0,
    `urgency` ENUM('NORMAL', 'URGENT', 'CRITICAL') NOT NULL DEFAULT 'NORMAL',
    `status` ENUM('PENDING', 'APPROVED', 'OPEN', 'FULFILLED', 'CANCELLED', 'EXPIRED', 'REJECTED') NOT NULL DEFAULT 'PENDING',
    `required_by` DATETIME NOT NULL,
    `medical_notes` TEXT DEFAULT NULL,
    `rejection_reason` VARCHAR(500) DEFAULT NULL,
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT `fk_blood_requests_hospital` FOREIGN KEY (`hospital_id`)
        REFERENCES `hospitals` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
    INDEX `idx_blood_requests_hospital` (`hospital_id`),
    INDEX `idx_blood_requests_status` (`status`),
    INDEX `idx_blood_requests_blood_group` (`blood_group`),
    INDEX `idx_blood_requests_urgency` (`urgency`),
    INDEX `idx_blood_requests_required_by` (`required_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 8. Table: request_matches
-- Individual donor match notifications for specific requisitions
-- ----------------------------------------------------------------------------
DROP TABLE IF EXISTS `request_matches`;
CREATE TABLE `request_matches` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `blood_request_id` BIGINT NOT NULL,
    `donor_id` BIGINT NOT NULL,
    `match_score` INT NOT NULL DEFAULT 100,
    `status` ENUM('NOTIFIED', 'ACCEPTED', 'DECLINED', 'NO_RESPONSE', 'CANCELLED', 'FULFILLED') NOT NULL DEFAULT 'NOTIFIED',
    `notified_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `responded_at` DATETIME DEFAULT NULL,
    `decline_reason` VARCHAR(255) DEFAULT NULL,
    CONSTRAINT `uk_matches_request_donor` UNIQUE (`blood_request_id`, `donor_id`),
    CONSTRAINT `fk_matches_blood_request` FOREIGN KEY (`blood_request_id`)
        REFERENCES `blood_requests` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT `fk_matches_donor` FOREIGN KEY (`donor_id`)
        REFERENCES `donors` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
    INDEX `idx_matches_request_id` (`blood_request_id`),
    INDEX `idx_matches_donor_id` (`donor_id`),
    INDEX `idx_matches_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 9. Table: donations
-- Completed donation transactions
-- ----------------------------------------------------------------------------
DROP TABLE IF EXISTS `donations`;
CREATE TABLE `donations` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `donor_id` BIGINT NOT NULL,
    `hospital_id` BIGINT NOT NULL,
    `blood_request_id` BIGINT DEFAULT NULL,
    `donation_date` DATE NOT NULL,
    `units_donated` INT NOT NULL DEFAULT 1,
    `notes` TEXT DEFAULT NULL,
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT `fk_donations_donor` FOREIGN KEY (`donor_id`)
        REFERENCES `donors` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT `fk_donations_hospital` FOREIGN KEY (`hospital_id`)
        REFERENCES `hospitals` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT `fk_donations_request` FOREIGN KEY (`blood_request_id`)
        REFERENCES `blood_requests` (`id`) ON DELETE SET NULL ON UPDATE CASCADE,
    INDEX `idx_donations_donor_id` (`donor_id`),
    INDEX `idx_donations_hospital_id` (`hospital_id`),
    INDEX `idx_donations_date` (`donation_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 10. Table: blood_inventory
-- Aggregate blood stocks tracked per hospital and blood group
-- ----------------------------------------------------------------------------
DROP TABLE IF EXISTS `blood_inventory`;
CREATE TABLE `blood_inventory` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `hospital_id` BIGINT NOT NULL,
    `blood_group` ENUM('A_POSITIVE', 'A_NEGATIVE', 'B_POSITIVE', 'B_NEGATIVE', 'AB_POSITIVE', 'AB_NEGATIVE', 'O_POSITIVE', 'O_NEGATIVE') NOT NULL,
    `available_units` INT NOT NULL DEFAULT 0,
    `reserved_units` INT NOT NULL DEFAULT 0,
    `collection_date` DATE DEFAULT NULL,
    `expiry_date` DATE DEFAULT NULL,
    `inventory_status` VARCHAR(20) DEFAULT 'NORMAL',
    `last_updated` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT `uk_blood_inventory_hospital_group` UNIQUE (`hospital_id`, `blood_group`),
    CONSTRAINT `fk_blood_inventory_hospital` FOREIGN KEY (`hospital_id`)
        REFERENCES `hospitals` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
    INDEX `idx_inventory_hospital_id` (`hospital_id`),
    INDEX `idx_inventory_blood_group` (`blood_group`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 11. Table: blood_stock_entries
-- Itemized blood stock units with shelf-life tracking
-- ----------------------------------------------------------------------------
DROP TABLE IF EXISTS `blood_stock_entries`;
CREATE TABLE `blood_stock_entries` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `hospital_id` BIGINT NOT NULL,
    `blood_group` ENUM('A_POSITIVE', 'A_NEGATIVE', 'B_POSITIVE', 'B_NEGATIVE', 'AB_POSITIVE', 'AB_NEGATIVE', 'O_POSITIVE', 'O_NEGATIVE') NOT NULL,
    `units` INT NOT NULL,
    `collection_date` DATE NOT NULL,
    `expiry_date` DATE NOT NULL,
    `entry_type` VARCHAR(25) NOT NULL,
    `status` VARCHAR(20) NOT NULL,
    `donation_id` BIGINT DEFAULT NULL,
    `blood_request_id` BIGINT DEFAULT NULL,
    `notes` VARCHAR(1000) DEFAULT NULL,
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT `fk_stock_hospital` FOREIGN KEY (`hospital_id`)
        REFERENCES `hospitals` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT `fk_stock_donation` FOREIGN KEY (`donation_id`)
        REFERENCES `donations` (`id`) ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT `fk_stock_blood_request` FOREIGN KEY (`blood_request_id`)
        REFERENCES `blood_requests` (`id`) ON DELETE SET NULL ON UPDATE CASCADE,
    INDEX `idx_stock_hospital_id` (`hospital_id`),
    INDEX `idx_stock_blood_group` (`blood_group`),
    INDEX `idx_stock_status` (`status`),
    INDEX `idx_stock_expiry_date` (`expiry_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 12. Table: conversations
-- Messaging channels between donors and hospitals
-- ----------------------------------------------------------------------------
DROP TABLE IF EXISTS `conversations`;
CREATE TABLE `conversations` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `donor_id` BIGINT NOT NULL,
    `hospital_id` BIGINT NOT NULL,
    `blood_request_id` BIGINT NOT NULL,
    `status` VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    `last_message_at` DATETIME DEFAULT NULL,
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT `uk_conversations_donor_hospital_request` UNIQUE (`donor_id`, `hospital_id`, `blood_request_id`),
    CONSTRAINT `fk_conversations_donor` FOREIGN KEY (`donor_id`)
        REFERENCES `donors` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT `fk_conversations_hospital` FOREIGN KEY (`hospital_id`)
        REFERENCES `hospitals` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT `fk_conversations_blood_request` FOREIGN KEY (`blood_request_id`)
        REFERENCES `blood_requests` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
    INDEX `idx_conversations_donor_id` (`donor_id`),
    INDEX `idx_conversations_hospital_id` (`hospital_id`),
    INDEX `idx_conversations_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 13. Table: messages
-- Individual messages exchanged within a conversation
-- ----------------------------------------------------------------------------
DROP TABLE IF EXISTS `messages`;
CREATE TABLE `messages` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `conversation_id` BIGINT NOT NULL,
    `sender_id` BIGINT NOT NULL,
    `recipient_id` BIGINT NOT NULL,
    `content` VARCHAR(2000) NOT NULL,
    `is_read` BOOLEAN NOT NULL DEFAULT FALSE,
    `read_at` DATETIME DEFAULT NULL,
    `sent_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT `fk_messages_conversation` FOREIGN KEY (`conversation_id`)
        REFERENCES `conversations` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT `fk_messages_sender` FOREIGN KEY (`sender_id`)
        REFERENCES `users` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT `fk_messages_recipient` FOREIGN KEY (`recipient_id`)
        REFERENCES `users` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
    INDEX `idx_messages_conversation_id` (`conversation_id`),
    INDEX `idx_messages_sender_id` (`sender_id`),
    INDEX `idx_messages_recipient_id` (`recipient_id`),
    INDEX `idx_messages_is_read` (`is_read`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 14. Table: notifications
-- In-app asynchronous user alerts and push notices
-- ----------------------------------------------------------------------------
DROP TABLE IF EXISTS `notifications`;
CREATE TABLE `notifications` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id` BIGINT NOT NULL,
    `title` VARCHAR(150) NOT NULL,
    `message` TEXT NOT NULL,
    `type` VARCHAR(50) NOT NULL,
    `is_read` BOOLEAN NOT NULL DEFAULT FALSE,
    `read_at` DATETIME DEFAULT NULL,
    `action_url` VARCHAR(255) DEFAULT NULL,
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT `fk_notifications_user` FOREIGN KEY (`user_id`)
        REFERENCES `users` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
    INDEX `idx_notifications_user_id` (`user_id`),
    INDEX `idx_notifications_is_read` (`is_read`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 15. Table: audit_logs
-- Immutable security and governance audit trail
-- ----------------------------------------------------------------------------
DROP TABLE IF EXISTS `audit_logs`;
CREATE TABLE `audit_logs` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `username` VARCHAR(120) NOT NULL,
    `action` VARCHAR(50) NOT NULL,
    `entity_name` VARCHAR(100) NOT NULL,
    `entity_id` BIGINT DEFAULT NULL,
    `details` TEXT DEFAULT NULL,
    `old_value` TEXT DEFAULT NULL,
    `new_value` TEXT DEFAULT NULL,
    `ip_address` VARCHAR(45) DEFAULT NULL,
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_audit_logs_username` (`username`),
    INDEX `idx_audit_logs_action` (`action`),
    INDEX `idx_audit_logs_entity` (`entity_name`, `entity_id`),
    INDEX `idx_audit_logs_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Re-enable foreign key checks
SET FOREIGN_KEY_CHECKS = 1;
