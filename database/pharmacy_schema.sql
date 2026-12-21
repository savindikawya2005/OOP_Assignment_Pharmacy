-- PharmaCare Pharmacy Management System
-- Full MySQL Database Schema (matches Pharmacy_Full_ER_Diagram)
-- Import this single file in phpMyAdmin (XAMPP) or MySQL Workbench.

CREATE DATABASE IF NOT EXISTS pharmacy_user;
USE pharmacy_user;

-- 1. Users (Staff accounts)
CREATE TABLE IF NOT EXISTS users (
    user_id INT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    username VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(64) NOT NULL,
    role ENUM('ADMIN', 'PHARMACIST', 'CASHIER') NOT NULL,
    active TINYINT(1) NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_login DATETIME NULL
);

-- 2. Suppliers
CREATE TABLE IF NOT EXISTS suppliers (
    supplier_id INT AUTO_INCREMENT PRIMARY KEY,
    supplier_name VARCHAR(100) NOT NULL,
    contact_person VARCHAR(100) NOT NULL,
    phone VARCHAR(20) NOT NULL UNIQUE,
    email VARCHAR(100) NULL,
    address VARCHAR(200) NULL
);

-- 3. Medicines (Inventory)
CREATE TABLE IF NOT EXISTS medicines (
    medicine_id INT AUTO_INCREMENT PRIMARY KEY,
    supplier_id INT NOT NULL,
    medicine_name VARCHAR(100) NOT NULL,
    category VARCHAR(50) NOT NULL,
    batch_no VARCHAR(40) NOT NULL UNIQUE,
    unit_price DECIMAL(10, 2) NOT NULL,
    stock_qty INT NOT NULL DEFAULT 0,
    expiry_date DATE NOT NULL,
    requires_rx TINYINT(1) NOT NULL DEFAULT 0,
    CONSTRAINT fk_med_supplier FOREIGN KEY (supplier_id)
        REFERENCES suppliers(supplier_id)
        ON DELETE RESTRICT ON UPDATE CASCADE
);

-- 4. Customers (Patients)
CREATE TABLE IF NOT EXISTS customers (
    customer_id INT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    phone VARCHAR(20) NOT NULL UNIQUE,
    email VARCHAR(100) NULL,
    address VARCHAR(200) NULL
);

-- 5. Prescriptions
CREATE TABLE IF NOT EXISTS prescriptions (
    prescription_id INT AUTO_INCREMENT PRIMARY KEY,
    customer_id INT NOT NULL,
    verified_by INT NULL,
    doctor_name VARCHAR(100) NOT NULL,
    issued_date DATE NOT NULL,
    status ENUM('PENDING', 'APPROVED', 'DISPENSED') NOT NULL DEFAULT 'PENDING',
    CONSTRAINT fk_rx_customer FOREIGN KEY (customer_id)
        REFERENCES customers(customer_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_rx_user FOREIGN KEY (verified_by)
        REFERENCES users(user_id)
        ON DELETE SET NULL ON UPDATE CASCADE
);

-- 6. Prescription Items
CREATE TABLE IF NOT EXISTS prescription_items (
    rx_item_id INT AUTO_INCREMENT PRIMARY KEY,
    prescription_id INT NOT NULL,
    medicine_id INT NOT NULL,
    dosage VARCHAR(80) NOT NULL,
    quantity INT NOT NULL,
    CONSTRAINT fk_rx_item_rx FOREIGN KEY (prescription_id)
        REFERENCES prescriptions(prescription_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_rx_item_med FOREIGN KEY (medicine_id)
        REFERENCES medicines(medicine_id)
        ON DELETE RESTRICT ON UPDATE CASCADE
);

-- 7. Sales (Billing & Invoices)
CREATE TABLE IF NOT EXISTS sales (
    sale_id INT AUTO_INCREMENT PRIMARY KEY,
    customer_id INT NOT NULL,
    cashier_id INT NOT NULL,
    prescription_id INT NULL,
    sale_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    total_amount DECIMAL(10, 2) NOT NULL,
    payment_method VARCHAR(30) NOT NULL,
    CONSTRAINT fk_sale_customer FOREIGN KEY (customer_id)
        REFERENCES customers(customer_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_sale_cashier FOREIGN KEY (cashier_id)
        REFERENCES users(user_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_sale_rx FOREIGN KEY (prescription_id)
        REFERENCES prescriptions(prescription_id)
        ON DELETE SET NULL ON UPDATE CASCADE
);

-- 8. Sale Items
CREATE TABLE IF NOT EXISTS sale_items (
    sale_item_id INT AUTO_INCREMENT PRIMARY KEY,
    sale_id INT NOT NULL,
    medicine_id INT NOT NULL,
    quantity INT NOT NULL,
    unit_price DECIMAL(10, 2) NOT NULL,
    subtotal DECIMAL(10, 2) NOT NULL,
    CONSTRAINT fk_sale_item_sale FOREIGN KEY (sale_id)
        REFERENCES sales(sale_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_sale_item_med FOREIGN KEY (medicine_id)
        REFERENCES medicines(medicine_id)
        ON DELETE RESTRICT ON UPDATE CASCADE
);

-- 9. Purchase Orders
CREATE TABLE IF NOT EXISTS purchase_orders (
    order_id INT AUTO_INCREMENT PRIMARY KEY,
    supplier_id INT NOT NULL,
    created_by INT NOT NULL,
    order_date DATE NOT NULL,
    total_cost DECIMAL(10, 2) NOT NULL,
    status ENUM('ORDERED', 'RECEIVED', 'CANCELLED') NOT NULL DEFAULT 'ORDERED',
    CONSTRAINT fk_po_supplier FOREIGN KEY (supplier_id)
        REFERENCES suppliers(supplier_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_po_user FOREIGN KEY (created_by)
        REFERENCES users(user_id)
        ON DELETE RESTRICT ON UPDATE CASCADE
);

-- ============================================================
-- SAMPLE DATA (Safe to run on a fresh database)
-- ============================================================

-- Starter staff accounts (SHA-256 hashes):
--   admin  / admin123   (ADMIN)
--   nimali / pharma123  (PHARMACIST)
--   kasun  / cashier123 (CASHIER)
INSERT INTO users (full_name, username, email, password_hash, role, active)
VALUES
    ('System Administrator', 'admin', 'admin@pharmacy.lk',
     '240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9', 'ADMIN', 1),
    ('Nimali Perera', 'nimali', 'nimali@pharmacy.lk',
     '1c7d7f2a7668a1de0ea8f04a0ce6ff072e14781b052c51ee506a41b05d28b5cb', 'PHARMACIST', 1),
    ('Kasun Silva', 'kasun', 'kasun@pharmacy.lk',
     'b4c94003c562bb0d89535eca77f07284fe560fd48a7cc1ed99f0a56263d616ba', 'CASHIER', 1)
ON DUPLICATE KEY UPDATE full_name = VALUES(full_name);

INSERT INTO suppliers (supplier_name, contact_person, phone, email, address)
VALUES
    ('SPC Lanka', 'Rohan Wijeratne', '0112691234', 'orders@spc.lk', 'Colombo 01'),
    ('Hemas Pharma', 'Dilshan Perera', '0114731888', 'supply@hemas.lk', 'Colombo 02'),
    ('Sunshine Healthcare', 'Kavindi Silva', '0114702400', 'sales@sunshine.lk', 'Colombo 10')
ON DUPLICATE KEY UPDATE supplier_name = VALUES(supplier_name);

INSERT INTO medicines (supplier_id, medicine_name, category, batch_no, unit_price, stock_qty, expiry_date, requires_rx)
SELECT s.supplier_id, m.medicine_name, m.category, m.batch_no, m.unit_price, m.stock_qty, m.expiry_date, m.requires_rx
FROM suppliers s
JOIN (
    SELECT '0112691234' AS sphone, 'Paracetamol 500mg' AS medicine_name, 'Tablet' AS category, 'PCM-2026-A' AS batch_no, 12.50 AS unit_price, 150 AS stock_qty, DATE_ADD(CURDATE(), INTERVAL 300 DAY) AS expiry_date, 0 AS requires_rx
    UNION ALL
    SELECT '0114731888', 'Amoxicillin 250mg', 'Capsule', 'AMX-2026-B', 28.00, 35, DATE_ADD(CURDATE(), INTERVAL 20 DAY), 1
    UNION ALL
    SELECT '0114731888', 'Cetirizine 10mg', 'Tablet', 'CET-2026-A', 18.00, 80, DATE_ADD(CURDATE(), INTERVAL 220 DAY), 0
    UNION ALL
    SELECT '0114702400', 'Salbutamol Inhaler', 'Inhaler', 'SAL-2026-A', 950.00, 10, DATE_ADD(CURDATE(), INTERVAL 360 DAY), 1
    UNION ALL
    SELECT '0112691234', 'Cough Syrup 100ml', 'Syrup', 'CSY-2026-A', 420.00, 12, DATE_ADD(CURDATE(), INTERVAL 25 DAY), 0
    UNION ALL
    SELECT '0114702400', 'Vitamin C 500mg', 'Tablet', 'VTC-2025-OLD', 25.00, 20, DATE_SUB(CURDATE(), INTERVAL 10 DAY), 0
) m ON s.phone = m.sphone
ON DUPLICATE KEY UPDATE stock_qty = VALUES(stock_qty);

INSERT INTO customers (full_name, phone, email, address)
VALUES
    ('Walk-in Customer', '0000000000', 'walkin@pharmacy.lk', 'Counter'),
    ('Kamal Jayawardena', '0771234567', 'kamal@gmail.com', '12 Kandy Road, Kelaniya'),
    ('Sanduni Fernando', '0719876543', 'sanduni@gmail.com', '45 Galle Road, Colombo 03'),
    ('Ruwan Bandara', '0764567890', 'ruwan@gmail.com', '78 Peradeniya Road, Kandy')
ON DUPLICATE KEY UPDATE full_name = VALUES(full_name);

-- Sample Prescriptions
INSERT INTO prescriptions (customer_id, verified_by, doctor_name, issued_date, status)
SELECT c.customer_id, u.user_id, 'Dr. Anura Wijesinghe', DATE_SUB(CURDATE(), INTERVAL 2 DAY), 'APPROVED'
FROM customers c, users u
WHERE c.phone = '0719876543' AND u.username = 'nimali'
  AND NOT EXISTS (SELECT 1 FROM prescriptions WHERE doctor_name = 'Dr. Anura Wijesinghe');

INSERT INTO prescriptions (customer_id, verified_by, doctor_name, issued_date, status)
SELECT c.customer_id, NULL, 'Dr. Malini Gunasekara', CURDATE(), 'PENDING'
FROM customers c
WHERE c.phone = '0771234567'
  AND NOT EXISTS (SELECT 1 FROM prescriptions WHERE doctor_name = 'Dr. Malini Gunasekara');

INSERT INTO prescription_items (prescription_id, medicine_id, dosage, quantity)
SELECT p.prescription_id, m.medicine_id, '1 capsule 3 times daily for 5 days', 15
FROM prescriptions p, medicines m
WHERE p.doctor_name = 'Dr. Anura Wijesinghe' AND m.batch_no = 'AMX-2026-B'
  AND NOT EXISTS (SELECT 1 FROM prescription_items pi WHERE pi.prescription_id = p.prescription_id);

INSERT INTO prescription_items (prescription_id, medicine_id, dosage, quantity)
SELECT p.prescription_id, m.medicine_id, '2 puffs when needed', 1
FROM prescriptions p, medicines m
WHERE p.doctor_name = 'Dr. Malini Gunasekara' AND m.batch_no = 'SAL-2026-A'
  AND NOT EXISTS (SELECT 1 FROM prescription_items pi WHERE pi.prescription_id = p.prescription_id);

-- Sample Sale
INSERT INTO sales (customer_id, cashier_id, prescription_id, sale_date, total_amount, payment_method)
SELECT c.customer_id, u.user_id, NULL, DATE_SUB(NOW(), INTERVAL 1 DAY), 305.00, 'CASH'
FROM customers c, users u
WHERE c.phone = '0771234567' AND u.username = 'kasun'
  AND NOT EXISTS (SELECT 1 FROM sales);

INSERT INTO sale_items (sale_id, medicine_id, quantity, unit_price, subtotal)
SELECT s.sale_id, m.medicine_id, 10, 12.50, 125.00
FROM sales s, medicines m
WHERE m.batch_no = 'PCM-2026-A'
  AND NOT EXISTS (SELECT 1 FROM sale_items si WHERE si.sale_id = s.sale_id AND si.medicine_id = m.medicine_id)
LIMIT 1;

INSERT INTO sale_items (sale_id, medicine_id, quantity, unit_price, subtotal)
SELECT s.sale_id, m.medicine_id, 10, 18.00, 180.00
FROM sales s, medicines m
WHERE m.batch_no = 'CET-2026-A'
  AND NOT EXISTS (SELECT 1 FROM sale_items si WHERE si.sale_id = s.sale_id AND si.medicine_id = m.medicine_id)
LIMIT 1;

-- Sample Purchase Orders
INSERT INTO purchase_orders (supplier_id, created_by, order_date, total_cost, status)
SELECT s.supplier_id, u.user_id, DATE_SUB(CURDATE(), INTERVAL 5 DAY), 12500.00, 'RECEIVED'
FROM suppliers s, users u
WHERE s.phone = '0112691234' AND u.username = 'admin'
  AND NOT EXISTS (SELECT 1 FROM purchase_orders WHERE total_cost = 12500.00);

INSERT INTO purchase_orders (supplier_id, created_by, order_date, total_cost, status)
SELECT s.supplier_id, u.user_id, CURDATE(), 18400.00, 'ORDERED'
FROM suppliers s, users u
WHERE s.phone = '0114731888' AND u.username = 'nimali'
  AND NOT EXISTS (SELECT 1 FROM purchase_orders WHERE total_cost = 18400.00);
