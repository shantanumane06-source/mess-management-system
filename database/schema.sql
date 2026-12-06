-- ============================================================================
-- Smart Mess Management System - MySQL 8.0 Database Schema
-- ============================================================================

CREATE DATABASE IF NOT EXISTS smart_mess_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE smart_mess_db;

-- 1. Users table (Owner & Staff authentication)
CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(120) UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role ENUM('OWNER', 'STAFF') NOT NULL DEFAULT 'OWNER',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- 2. Customers table
CREATE TABLE IF NOT EXISTS customers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_code VARCHAR(20) NOT NULL UNIQUE,
    full_name VARCHAR(120) NOT NULL,
    gender ENUM('MALE', 'FEMALE', 'OTHER') NOT NULL,
    country_code VARCHAR(8) NOT NULL DEFAULT '+91',
    mobile_number VARCHAR(15) NOT NULL,
    full_mobile VARCHAR(25) NOT NULL,
    price_per_tiffin DECIMAL(10, 2) NOT NULL,
    advance_balance DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    joining_date DATE NOT NULL,
    status ENUM('ACTIVE', 'INACTIVE') NOT NULL DEFAULT 'ACTIVE',
    address VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_customers_full_mobile UNIQUE (full_mobile),
    INDEX idx_customers_status (status),
    INDEX idx_customers_name (full_name),
    INDEX idx_customers_mobile (mobile_number)
) ENGINE=InnoDB;

-- 3. Attendance table (Unique per customer + date + meal session)
CREATE TABLE IF NOT EXISTS attendance (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id BIGINT NOT NULL,
    attendance_date DATE NOT NULL,
    meal_session ENUM('LUNCH', 'DINNER') NOT NULL,
    status ENUM('PRESENT', 'ABSENT') NOT NULL,
    marked_by VARCHAR(50) NOT NULL,
    remarks VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_attendance_customer FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE CASCADE,
    CONSTRAINT uk_attendance_customer_date_session UNIQUE (customer_id, attendance_date, meal_session),
    INDEX idx_attendance_date_session (attendance_date, meal_session),
    INDEX idx_attendance_customer_date (customer_id, attendance_date)
) ENGINE=InnoDB;

-- 5. Monthly Bills table (Created before payments so payments can reference monthly_bill_id)
CREATE TABLE IF NOT EXISTS monthly_bills (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    bill_number VARCHAR(30) NOT NULL UNIQUE,
    customer_id BIGINT NOT NULL,
    billing_year INT NOT NULL,
    billing_month INT NOT NULL,
    total_lunch_tiffins INT NOT NULL DEFAULT 0,
    total_dinner_tiffins INT NOT NULL DEFAULT 0,
    total_tiffins INT NOT NULL DEFAULT 0,
    price_per_tiffin_snapshot DECIMAL(10, 2) NOT NULL,
    gross_amount DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    advance_applied DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    other_payments DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    amount_due DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    status ENUM('DRAFT', 'APPROVED', 'PARTIALLY_PAID', 'PAID') NOT NULL DEFAULT 'DRAFT',
    approved_at TIMESTAMP NULL,
    approved_by VARCHAR(50) NULL,
    generated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_bills_customer FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE RESTRICT,
    CONSTRAINT uk_bill_customer_period UNIQUE (customer_id, billing_year, billing_month),
    INDEX idx_bills_period (billing_year, billing_month),
    INDEX idx_bills_status (status)
) ENGINE=InnoDB;

-- 6. Bill Items table (Stores historical line-item breakdown & price snapshot)
CREATE TABLE IF NOT EXISTS bill_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    monthly_bill_id BIGINT NOT NULL,
    item_description VARCHAR(150) NOT NULL,
    meal_session ENUM('LUNCH', 'DINNER') NOT NULL,
    quantity INT NOT NULL DEFAULT 0,
    unit_price DECIMAL(10, 2) NOT NULL,
    line_total DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    CONSTRAINT fk_bill_items_bill FOREIGN KEY (monthly_bill_id) REFERENCES monthly_bills(id) ON DELETE CASCADE,
    INDEX idx_bill_items_bill (monthly_bill_id)
) ENGINE=InnoDB;

-- 4. Payments table (Separate ledger of all payments & advance applications)
CREATE TABLE IF NOT EXISTS payments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    receipt_number VARCHAR(30) NOT NULL UNIQUE,
    customer_id BIGINT NOT NULL,
    monthly_bill_id BIGINT NULL,
    amount DECIMAL(12, 2) NOT NULL,
    payment_type ENUM('BILL_PAYMENT', 'ADVANCE_DEPOSIT', 'ADVANCE_APPLIED') NOT NULL,
    payment_method ENUM('CASH', 'UPI', 'BANK_TRANSFER', 'ADVANCE_CREDIT') NOT NULL,
    reference_number VARCHAR(100),
    payment_date DATE NOT NULL,
    notes VARCHAR(500),
    recorded_by VARCHAR(50) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_payments_customer FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE RESTRICT,
    CONSTRAINT fk_payments_bill FOREIGN KEY (monthly_bill_id) REFERENCES monthly_bills(id) ON DELETE SET NULL,
    INDEX idx_payments_customer (customer_id),
    INDEX idx_payments_date (payment_date),
    INDEX idx_payments_type (payment_type)
) ENGINE=InnoDB;

-- 7. WhatsApp Notifications table
CREATE TABLE IF NOT EXISTS whatsapp_notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id BIGINT NOT NULL,
    monthly_bill_id BIGINT NOT NULL,
    recipient_number VARCHAR(25) NOT NULL,
    template_name VARCHAR(100) NOT NULL,
    message_body TEXT NOT NULL,
    status ENUM('PENDING', 'SENT', 'DELIVERED', 'FAILED') NOT NULL DEFAULT 'PENDING',
    provider_message_id VARCHAR(150),
    error_message VARCHAR(500),
    retry_count INT NOT NULL DEFAULT 0,
    sent_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_wa_customer FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE CASCADE,
    CONSTRAINT fk_wa_bill FOREIGN KEY (monthly_bill_id) REFERENCES monthly_bills(id) ON DELETE CASCADE,
    INDEX idx_wa_bill (monthly_bill_id),
    INDEX idx_wa_status (status)
) ENGINE=InnoDB;

-- 8. Audit Logs table (Tracks attendance corrections, bill approvals, customer updates)
CREATE TABLE IF NOT EXISTS audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    entity_type VARCHAR(50) NOT NULL,
    entity_id BIGINT NOT NULL,
    action VARCHAR(60) NOT NULL,
    old_value TEXT,
    new_value TEXT,
    performed_by VARCHAR(50) NOT NULL,
    details VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_audit_entity (entity_type, entity_id),
    INDEX idx_audit_created (created_at)
) ENGINE=InnoDB;

-- 9. Application Settings table (Mess Info & WhatsApp Business API settings)
CREATE TABLE IF NOT EXISTS app_settings (
    setting_key VARCHAR(80) PRIMARY KEY,
    setting_value VARCHAR(1000) NOT NULL,
    description VARCHAR(255),
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;
