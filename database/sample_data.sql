-- ============================================================================
-- Smart Mess Management System - Sample Data for MySQL 8.0
-- ============================================================================
-- Note: The Spring Boot DataSeeder also seeds sample data automatically if
-- the database is empty. You can run this script manually after schema.sql
-- if you want to populate MySQL directly.
-- Default owner password for 'owner': owner123 (BCrypt hash below)
-- Default staff password for 'staff': staff123 (BCrypt hash below)
-- ============================================================================

USE smart_mess_db;

INSERT INTO users (username, full_name, email, password_hash, role, active)
VALUES
('owner', 'Rajesh Sharma', 'owner@smartmess.in', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'OWNER', TRUE),
('staff', 'Sunil Verma', 'staff@smartmess.in', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'STAFF', TRUE)
ON DUPLICATE KEY UPDATE full_name = VALUES(full_name);

INSERT INTO app_settings (setting_key, setting_value, description)
VALUES
('mess.name', 'Annapurna Smart Mess', 'Display name on bills and receipts'),
('mess.address', '12, MG Road, Near University Gate, Pune - 411004', 'Mess address printed on PDF bills'),
('mess.phone', '+91 9876543210', 'Owner contact number'),
('mess.default_tiffin_price', '70.00', 'Default price per tiffin for new customers'),
('whatsapp.mode', 'SIMULATION', 'LIVE or SIMULATION'),
('whatsapp.api_url', 'https://graph.facebook.com/v19.0', 'Meta WhatsApp Cloud API base URL'),
('whatsapp.phone_number_id', '', 'WhatsApp Business Phone Number ID'),
('whatsapp.access_token', '', 'WhatsApp Cloud API Bearer Token'),
('whatsapp.template_name', 'mess_monthly_bill_reminder', 'Approved WhatsApp message template name'),
('whatsapp.use_template', 'false', 'Whether to send structured template payload instead of text message')
ON DUPLICATE KEY UPDATE description = VALUES(description);

INSERT INTO customers (customer_code, full_name, gender, country_code, mobile_number, full_mobile, price_per_tiffin, advance_balance, joining_date, status, address)
VALUES
('MESS-0001', 'Aarav Patel', 'MALE', '+91', '9820112233', '+919820112233', 70.00, 1500.00, DATE_SUB(CURDATE(), INTERVAL 75 DAY), 'ACTIVE', 'Room 204, Sai Residency, Pune'),
('MESS-0002', 'Priya Deshmukh', 'FEMALE', '+91', '9820223344', '+919820223344', 75.00, 2000.00, DATE_SUB(CURDATE(), INTERVAL 60 DAY), 'ACTIVE', 'Flat 12, Shanti Niketan, Pune'),
('MESS-0003', 'Rohan Kulkarni', 'MALE', '+91', '9820334455', '+919820334455', 70.00, 500.00, DATE_SUB(CURDATE(), INTERVAL 45 DAY), 'ACTIVE', 'Hostel Block B, Room 18'),
('MESS-0004', 'Sneha Joshi', 'FEMALE', '+91', '9820445566', '+919820445566', 65.00, 0.00, DATE_SUB(CURDATE(), INTERVAL 40 DAY), 'ACTIVE', 'Lane 4, Koregaon Park'),
('MESS-0005', 'Vikram Singh', 'MALE', '+91', '9820556677', '+919820556677', 80.00, 1200.00, DATE_SUB(CURDATE(), INTERVAL 35 DAY), 'ACTIVE', 'MG Road PG, 2nd Floor'),
('MESS-0006', 'Neha Gupta', 'FEMALE', '+91', '9820667788', '+919820667788', 70.00, 800.00, DATE_SUB(CURDATE(), INTERVAL 25 DAY), 'ACTIVE', 'Shivaji Nagar, Sector 3'),
('MESS-0007', 'Karan Mehta', 'MALE', '+91', '9820778899', '+919820778899', 70.00, 0.00, DATE_SUB(CURDATE(), INTERVAL 90 DAY), 'INACTIVE', 'Moved to Mumbai')
ON DUPLICATE KEY UPDATE full_name = VALUES(full_name);
