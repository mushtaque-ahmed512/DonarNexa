-- ============================================================================
-- DonorNexa — Comprehensive Seed Data
-- 1 Admin, 5 Verified Hospitals, 32 Donors across all 8 Blood Groups,
-- 22 Blood Requests, Matches, Donations, Inventory, and Settings.
-- ============================================================================

USE `donornexa_db`;

SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------------------------------------------------------
-- 1. System Settings
-- ----------------------------------------------------------------------------
INSERT INTO `system_settings` (`id`, `setting_key`, `setting_value`, `description`, `updated_at`) VALUES
(1, 'cooldown_days', '90', 'Minimum cooldown interval (in days) required between whole-blood donations', NOW())
ON DUPLICATE KEY UPDATE `setting_value` = VALUES(`setting_value`);

-- ----------------------------------------------------------------------------
-- 2. Provinces
-- ----------------------------------------------------------------------------
INSERT INTO `provinces` (`id`, `name`) VALUES
(1, 'Sindh'),
(2, 'Punjab'),
(3, 'Khyber Pakhtunkhwa'),
(4, 'Balochistan'),
(5, 'Islamabad Capital Territory')
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`);

-- ----------------------------------------------------------------------------
-- 3. Cities
-- ----------------------------------------------------------------------------
INSERT INTO `cities` (`id`, `name`, `province_id`) VALUES
(1, 'Karachi', 1),
(2, 'Hyderabad', 1),
(3, 'Sukkur', 1),
(4, 'Jamshoro', 1),
(5, 'Lahore', 2),
(6, 'Rawalpindi', 2),
(7, 'Multan', 2),
(8, 'Faisalabad', 2),
(9, 'Peshawar', 3),
(10, 'Quetta', 4),
(11, 'Islamabad', 5)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`);

-- ----------------------------------------------------------------------------
-- 4. Users (Admin, 5 Hospitals, 32 Donors)
-- Password for all seed users is 'admin123' / '$2a$10$JXWDcIPJMYBjhSgyY2VNV.2EcfBxE5lZxHMC1ChrJwHLj3bsa98Pi'
-- ----------------------------------------------------------------------------
INSERT INTO `users` (`id`, `full_name`, `email`, `password`, `phone_number`, `role`, `account_status`, `is_enabled`, `email_verified`, `created_at`) VALUES
(1, 'System Administrator', 'admin@donornexa.com', '$2a$10$JXWDcIPJMYBjhSgyY2VNV.2EcfBxE5lZxHMC1ChrJwHLj3bsa98Pi', '03000000000', 'ADMIN', 'ACTIVE', 1, 1, NOW()),
(2, 'Aga Khan University Hospital', 'akuh@donornexa.com', '$2a$10$JXWDcIPJMYBjhSgyY2VNV.2EcfBxE5lZxHMC1ChrJwHLj3bsa98Pi', '03001110001', 'HOSPITAL', 'ACTIVE', 1, 1, NOW()),
(3, 'Liaquat National Hospital', 'lnh@donornexa.com', '$2a$10$JXWDcIPJMYBjhSgyY2VNV.2EcfBxE5lZxHMC1ChrJwHLj3bsa98Pi', '03001110002', 'HOSPITAL', 'ACTIVE', 1, 1, NOW()),
(4, 'Dr. Ruth K.M. Pfau Civil Hospital', 'civil@donornexa.com', '$2a$10$JXWDcIPJMYBjhSgyY2VNV.2EcfBxE5lZxHMC1ChrJwHLj3bsa98Pi', '03001110003', 'HOSPITAL', 'ACTIVE', 1, 1, NOW()),
(5, 'Shaukat Khanum Memorial Hospital', 'skmh@donornexa.com', '$2a$10$JXWDcIPJMYBjhSgyY2VNV.2EcfBxE5lZxHMC1ChrJwHLj3bsa98Pi', '03001110004', 'HOSPITAL', 'ACTIVE', 1, 1, NOW()),
(6, 'Pakistan Institute of Medical Sciences', 'pims@donornexa.com', '$2a$10$JXWDcIPJMYBjhSgyY2VNV.2EcfBxE5lZxHMC1ChrJwHLj3bsa98Pi', '03001110005', 'HOSPITAL', 'ACTIVE', 1, 1, NOW()),

-- 32 Donors (IDs 101 to 132)
(101, 'Ahmed Bilal', 'ahmed.bilal@example.com', '$2a$10$JXWDcIPJMYBjhSgyY2VNV.2EcfBxE5lZxHMC1ChrJwHLj3bsa98Pi', '03010000101', 'DONOR', 'ACTIVE', 1, 1, NOW()),
(102, 'Sara Mansoor', 'sara.mansoor@example.com', '$2a$10$JXWDcIPJMYBjhSgyY2VNV.2EcfBxE5lZxHMC1ChrJwHLj3bsa98Pi', '03010000102', 'DONOR', 'ACTIVE', 1, 1, NOW()),
(103, 'Usman Tariq', 'usman.tariq@example.com', '$2a$10$JXWDcIPJMYBjhSgyY2VNV.2EcfBxE5lZxHMC1ChrJwHLj3bsa98Pi', '03010000103', 'DONOR', 'ACTIVE', 1, 1, NOW()),
(104, 'Fatima Zahra', 'fatima.zahra@example.com', '$2a$10$JXWDcIPJMYBjhSgyY2VNV.2EcfBxE5lZxHMC1ChrJwHLj3bsa98Pi', '03010000104', 'DONOR', 'ACTIVE', 1, 1, NOW()),
(105, 'Hamza Farooq', 'hamza.farooq@example.com', '$2a$10$JXWDcIPJMYBjhSgyY2VNV.2EcfBxE5lZxHMC1ChrJwHLj3bsa98Pi', '03010000105', 'DONOR', 'ACTIVE', 1, 1, NOW()),
(106, 'Ayesha Siddiqua', 'ayesha.s@example.com', '$2a$10$JXWDcIPJMYBjhSgyY2VNV.2EcfBxE5lZxHMC1ChrJwHLj3bsa98Pi', '03010000106', 'DONOR', 'ACTIVE', 1, 1, NOW()),
(107, 'Zain Ul Abideen', 'zain.abideen@example.com', '$2a$10$JXWDcIPJMYBjhSgyY2VNV.2EcfBxE5lZxHMC1ChrJwHLj3bsa98Pi', '03010000107', 'DONOR', 'ACTIVE', 1, 1, NOW()),
(108, 'Hina Kashif', 'hina.kashif@example.com', '$2a$10$JXWDcIPJMYBjhSgyY2VNV.2EcfBxE5lZxHMC1ChrJwHLj3bsa98Pi', '03010000108', 'DONOR', 'ACTIVE', 1, 1, NOW()),
(109, 'Bilal Raza', 'bilal.raza@example.com', '$2a$10$JXWDcIPJMYBjhSgyY2VNV.2EcfBxE5lZxHMC1ChrJwHLj3bsa98Pi', '03010000109', 'DONOR', 'ACTIVE', 1, 1, NOW()),
(110, 'Maryam Nawaz', 'maryam.n@example.com', '$2a$10$JXWDcIPJMYBjhSgyY2VNV.2EcfBxE5lZxHMC1ChrJwHLj3bsa98Pi', '03010000110', 'DONOR', 'ACTIVE', 1, 1, NOW()),
(111, 'Omer Khalid', 'omer.khalid@example.com', '$2a$10$JXWDcIPJMYBjhSgyY2VNV.2EcfBxE5lZxHMC1ChrJwHLj3bsa98Pi', '03010000111', 'DONOR', 'ACTIVE', 1, 1, NOW()),
(112, 'Zoya Afzal', 'zoya.afzal@example.com', '$2a$10$JXWDcIPJMYBjhSgyY2VNV.2EcfBxE5lZxHMC1ChrJwHLj3bsa98Pi', '03010000112', 'DONOR', 'ACTIVE', 1, 1, NOW()),
(113, 'Danish Ali', 'danish.ali@example.com', '$2a$10$JXWDcIPJMYBjhSgyY2VNV.2EcfBxE5lZxHMC1ChrJwHLj3bsa98Pi', '03010000113', 'DONOR', 'ACTIVE', 1, 1, NOW()),
(114, 'Khadija Rehman', 'khadija.r@example.com', '$2a$10$JXWDcIPJMYBjhSgyY2VNV.2EcfBxE5lZxHMC1ChrJwHLj3bsa98Pi', '03010000114', 'DONOR', 'ACTIVE', 1, 1, NOW()),
(115, 'Fahad Mustafa', 'fahad.m@example.com', '$2a$10$JXWDcIPJMYBjhSgyY2VNV.2EcfBxE5lZxHMC1ChrJwHLj3bsa98Pi', '03010000115', 'DONOR', 'ACTIVE', 1, 1, NOW()),
(116, 'Sadia Iqbal', 'sadia.iqbal@example.com', '$2a$10$JXWDcIPJMYBjhSgyY2VNV.2EcfBxE5lZxHMC1ChrJwHLj3bsa98Pi', '03010000116', 'DONOR', 'ACTIVE', 1, 1, NOW()),
(117, 'Haris Rauf', 'haris.rauf@example.com', '$2a$10$JXWDcIPJMYBjhSgyY2VNV.2EcfBxE5lZxHMC1ChrJwHLj3bsa98Pi', '03010000117', 'DONOR', 'ACTIVE', 1, 1, NOW()),
(118, 'Rabia Basri', 'rabia.basri@example.com', '$2a$10$JXWDcIPJMYBjhSgyY2VNV.2EcfBxE5lZxHMC1ChrJwHLj3bsa98Pi', '03010000118', 'DONOR', 'ACTIVE', 1, 1, NOW()),
(119, 'Shahid Afridi', 'shahid.afridi@example.com', '$2a$10$JXWDcIPJMYBjhSgyY2VNV.2EcfBxE5lZxHMC1ChrJwHLj3bsa98Pi', '03010000119', 'DONOR', 'ACTIVE', 1, 1, NOW()),
(120, 'Mahnoor Baloch', 'mahnoor.b@example.com', '$2a$10$JXWDcIPJMYBjhSgyY2VNV.2EcfBxE5lZxHMC1ChrJwHLj3bsa98Pi', '03010000120', 'DONOR', 'ACTIVE', 1, 1, NOW()),
(121, 'Tariq Mehmood', 'tariq.m@example.com', '$2a$10$JXWDcIPJMYBjhSgyY2VNV.2EcfBxE5lZxHMC1ChrJwHLj3bsa98Pi', '03010000121', 'DONOR', 'ACTIVE', 1, 1, NOW()),
(122, 'Sana Mir', 'sana.mir@example.com', '$2a$10$JXWDcIPJMYBjhSgyY2VNV.2EcfBxE5lZxHMC1ChrJwHLj3bsa98Pi', '03010000122', 'DONOR', 'ACTIVE', 1, 1, NOW()),
(123, 'Waseem Akram', 'waseem.a@example.com', '$2a$10$JXWDcIPJMYBjhSgyY2VNV.2EcfBxE5lZxHMC1ChrJwHLj3bsa98Pi', '03010000123', 'DONOR', 'ACTIVE', 1, 1, NOW()),
(124, 'Bushra Ansari', 'bushra.a@example.com', '$2a$10$JXWDcIPJMYBjhSgyY2VNV.2EcfBxE5lZxHMC1ChrJwHLj3bsa98Pi', '03010000124', 'DONOR', 'ACTIVE', 1, 1, NOW()),
(125, 'Junaid Jamshed', 'junaid.j@example.com', '$2a$10$JXWDcIPJMYBjhSgyY2VNV.2EcfBxE5lZxHMC1ChrJwHLj3bsa98Pi', '03010000125', 'DONOR', 'ACTIVE', 1, 1, NOW()),
(126, 'Nadia Khan', 'nadia.khan@example.com', '$2a$10$JXWDcIPJMYBjhSgyY2VNV.2EcfBxE5lZxHMC1ChrJwHLj3bsa98Pi', '03010000126', 'DONOR', 'ACTIVE', 1, 1, NOW()),
(127, 'Imran Abbas', 'imran.abbas@example.com', '$2a$10$JXWDcIPJMYBjhSgyY2VNV.2EcfBxE5lZxHMC1ChrJwHLj3bsa98Pi', '03010000127', 'DONOR', 'ACTIVE', 1, 1, NOW()),
(128, 'Hania Amir', 'hania.amir@example.com', '$2a$10$JXWDcIPJMYBjhSgyY2VNV.2EcfBxE5lZxHMC1ChrJwHLj3bsa98Pi', '03010000128', 'DONOR', 'ACTIVE', 1, 1, NOW()),
(129, 'Kamran Akmal', 'kamran.a@example.com', '$2a$10$JXWDcIPJMYBjhSgyY2VNV.2EcfBxE5lZxHMC1ChrJwHLj3bsa98Pi', '03010000129', 'DONOR', 'ACTIVE', 1, 1, NOW()),
(130, 'Saba Qamar', 'saba.qamar@example.com', '$2a$10$JXWDcIPJMYBjhSgyY2VNV.2EcfBxE5lZxHMC1ChrJwHLj3bsa98Pi', '03010000130', 'DONOR', 'ACTIVE', 1, 1, NOW()),
(131, 'Babar Azam', 'babar.azam@example.com', '$2a$10$JXWDcIPJMYBjhSgyY2VNV.2EcfBxE5lZxHMC1ChrJwHLj3bsa98Pi', '03010000131', 'DONOR', 'ACTIVE', 1, 1, NOW()),
(132, 'Iqra Aziz', 'iqra.aziz@example.com', '$2a$10$JXWDcIPJMYBjhSgyY2VNV.2EcfBxE5lZxHMC1ChrJwHLj3bsa98Pi', '03010000132', 'DONOR', 'ACTIVE', 1, 1, NOW())
ON DUPLICATE KEY UPDATE `email` = VALUES(`email`);

-- ----------------------------------------------------------------------------
-- 5. Hospitals
-- ----------------------------------------------------------------------------
INSERT INTO `hospitals` (`id`, `user_id`, `hospital_name`, `license_number`, `licence_file`, `address`, `city_id`, `contact_person_name`, `contact_person_phone`, `verification_status`, `verification_date`, `trust_score`, `created_at`) VALUES
(1, 2, 'Aga Khan University Hospital', 'LIC-AKUH-2024-001', 'licence_akuh.pdf', 'Stadium Road, Bahadurabad', 1, 'Dr. Asif Zafar', '03001110001', 'VERIFIED', NOW(), 100, NOW()),
(2, 3, 'Liaquat National Hospital', 'LIC-LNH-2024-002', 'licence_lnh.pdf', 'National Stadium Rd, Gulshan-e-Iqbal', 1, 'Dr. Salman Faridi', '03001110002', 'VERIFIED', NOW(), 95, NOW()),
(3, 4, 'Dr. Ruth K.M. Pfau Civil Hospital', 'LIC-CHK-2024-003', 'licence_civil.pdf', 'Mission Rd, Saddar', 1, 'Dr. Rubina Bashir', '03001110003', 'VERIFIED', NOW(), 100, NOW()),
(4, 5, 'Shaukat Khanum Memorial Hospital', 'LIC-SKMH-2024-004', 'licence_skmh.pdf', '7A Block R-3, Johar Town', 5, 'Dr. Faisal Sultan', '03001110004', 'VERIFIED', NOW(), 100, NOW()),
(5, 6, 'Pakistan Institute of Medical Sciences', 'LIC-PIMS-2024-005', 'licence_pims.pdf', 'Sector G-8/3', 11, 'Dr. Rizwan Taj', '03001110005', 'VERIFIED', NOW(), 90, NOW())
ON DUPLICATE KEY UPDATE `hospital_name` = VALUES(`hospital_name`);

-- ----------------------------------------------------------------------------
-- 6. Donors (32 voluntary donors representing all 8 blood groups across cities)
-- ----------------------------------------------------------------------------
INSERT INTO `donors` (`id`, `user_id`, `blood_group`, `gender`, `date_of_birth`, `weight`, `city_id`, `residential_address`, `availability`, `verification_status`, `last_donation_date`, `donation_count`, `created_at`) VALUES
-- O_POSITIVE (Universal Red Cell Donor for Positives)
(1, 101, 'O_POSITIVE', 'MALE', '1995-04-12', 72.5, 1, 'Gulshan-e-Iqbal Block 13', 'AVAILABLE', 'VERIFIED', '2026-05-10', 4, NOW()),
(2, 102, 'O_POSITIVE', 'FEMALE', '1998-08-23', 58.0, 1, 'Clifton Block 5', 'AVAILABLE', 'VERIFIED', NULL, 0, NOW()),
(3, 103, 'O_POSITIVE', 'MALE', '1990-11-05', 80.0, 5, 'Model Town Block C', 'AVAILABLE', 'VERIFIED', '2026-04-15', 8, NOW()),
(4, 104, 'O_POSITIVE', 'FEMALE', '2001-02-17', 54.0, 11, 'F-10/2 Street 14', 'AVAILABLE', 'VERIFIED', NULL, 0, NOW()),

-- O_NEGATIVE (Universal Red Cell Donor for ALL)
(5, 105, 'O_NEGATIVE', 'MALE', '1992-06-19', 75.0, 1, 'DHA Phase 6', 'AVAILABLE', 'VERIFIED', '2026-06-01', 6, NOW()),
(6, 106, 'O_NEGATIVE', 'FEMALE', '1996-09-30', 60.0, 2, 'Latifabad Unit 7', 'AVAILABLE', 'VERIFIED', NULL, 0, NOW()),
(7, 107, 'O_NEGATIVE', 'MALE', '1988-03-25', 82.0, 5, 'DHA Phase 5 Sector C', 'AVAILABLE', 'VERIFIED', '2026-03-20', 12, NOW()),
(8, 108, 'O_NEGATIVE', 'FEMALE', '2000-12-08', 56.5, 11, 'G-9/1', 'ON_COOLDOWN', 'VERIFIED', '2026-10-25', 2, NOW()),

-- A_POSITIVE
(9, 109, 'A_POSITIVE', 'MALE', '1994-01-14', 70.0, 1, 'North Nazimabad Block H', 'AVAILABLE', 'VERIFIED', '2026-07-12', 3, NOW()),
(10, 110, 'A_POSITIVE', 'FEMALE', '1999-05-18', 55.0, 1, 'PECHS Block 2', 'AVAILABLE', 'VERIFIED', NULL, 0, NOW()),
(11, 111, 'A_POSITIVE', 'MALE', '1991-10-09', 77.0, 5, 'Gulberg III', 'AVAILABLE', 'VERIFIED', '2026-02-10', 5, NOW()),
(12, 112, 'A_POSITIVE', 'FEMALE', '1997-07-22', 53.5, 6, 'Satellite Town', 'AVAILABLE', 'VERIFIED', NULL, 0, NOW()),

-- A_NEGATIVE
(13, 113, 'A_NEGATIVE', 'MALE', '1993-04-03', 73.0, 1, 'Federal B Area Block 14', 'AVAILABLE', 'VERIFIED', '2026-06-18', 2, NOW()),
(14, 114, 'A_NEGATIVE', 'FEMALE', '1995-11-29', 58.5, 2, 'Qasimabad Phase 1', 'AVAILABLE', 'VERIFIED', NULL, 0, NOW()),
(15, 115, 'A_NEGATIVE', 'MALE', '1989-08-11', 84.0, 5, 'Johar Town Phase 2', 'AVAILABLE', 'VERIFIED', '2026-05-01', 7, NOW()),
(16, 116, 'A_NEGATIVE', 'FEMALE', '2002-01-05', 52.0, 11, 'I-8/3', 'AVAILABLE', 'VERIFIED', NULL, 0, NOW()),

-- B_POSITIVE
(17, 117, 'B_POSITIVE', 'MALE', '1996-03-15', 76.0, 1, 'Malir Cantt', 'AVAILABLE', 'VERIFIED', '2026-07-04', 4, NOW()),
(18, 118, 'B_POSITIVE', 'FEMALE', '1998-10-20', 57.0, 1, 'Bahria Town Precinct 1', 'AVAILABLE', 'VERIFIED', NULL, 0, NOW()),
(19, 119, 'B_POSITIVE', 'MALE', '1987-02-14', 85.0, 5, 'Cantt Area', 'AVAILABLE', 'VERIFIED', '2026-01-20', 15, NOW()),
(20, 120, 'B_POSITIVE', 'FEMALE', '2000-06-07', 59.0, 7, 'Bosan Road', 'AVAILABLE', 'VERIFIED', NULL, 0, NOW()),

-- B_NEGATIVE
(21, 121, 'B_NEGATIVE', 'MALE', '1993-09-12', 71.0, 1, 'KDA Scheme 1', 'AVAILABLE', 'VERIFIED', '2026-06-25', 3, NOW()),
(22, 122, 'B_NEGATIVE', 'FEMALE', '1997-12-14', 54.0, 4, 'MUET Colony Jamshoro', 'AVAILABLE', 'VERIFIED', NULL, 0, NOW()),
(23, 123, 'B_NEGATIVE', 'MALE', '1990-07-08', 78.0, 5, 'Faisal Town', 'AVAILABLE', 'VERIFIED', '2026-04-10', 9, NOW()),
(24, 124, 'B_NEGATIVE', 'FEMALE', '2001-09-19', 53.0, 11, 'G-11/2', 'ON_COOLDOWN', 'VERIFIED', '2026-11-01', 1, NOW()),

-- AB_POSITIVE (Universal Plasma Donor / Recipient of All Red Cells)
(25, 125, 'AB_POSITIVE', 'MALE', '1994-08-22', 74.0, 1, 'Gulshan-e-Maymar', 'AVAILABLE', 'VERIFIED', '2026-07-28', 2, NOW()),
(26, 126, 'AB_POSITIVE', 'FEMALE', '1999-03-10', 56.0, 3, 'Military Road Sukkur', 'AVAILABLE', 'VERIFIED', NULL, 0, NOW()),
(27, 127, 'AB_POSITIVE', 'MALE', '1992-12-05', 81.0, 5, 'Wapda Town', 'AVAILABLE', 'VERIFIED', '2026-03-14', 6, NOW()),
(28, 128, 'AB_POSITIVE', 'FEMALE', '2002-04-16', 51.5, 6, 'Westridge', 'AVAILABLE', 'VERIFIED', NULL, 0, NOW()),

-- AB_NEGATIVE (Rarest Blood Group)
(29, 129, 'AB_NEGATIVE', 'MALE', '1991-05-27', 79.0, 1, 'DHA Phase 2', 'AVAILABLE', 'VERIFIED', '2026-06-11', 5, NOW()),
(30, 130, 'AB_NEGATIVE', 'FEMALE', '1996-08-01', 57.5, 1, 'Garden East', 'AVAILABLE', 'VERIFIED', NULL, 0, NOW()),
(31, 131, 'AB_NEGATIVE', 'MALE', '1995-10-15', 73.5, 5, 'Shadman', 'AVAILABLE', 'VERIFIED', '2026-05-19', 4, NOW()),
(32, 132, 'AB_NEGATIVE', 'FEMALE', '2000-11-23', 55.0, 11, 'Blue Area', 'AVAILABLE', 'VERIFIED', NULL, 0, NOW())
ON DUPLICATE KEY UPDATE `residential_address` = VALUES(`residential_address`);

-- ----------------------------------------------------------------------------
-- 7. Blood Requests (22 requests across all urgencies and statuses)
-- ----------------------------------------------------------------------------
INSERT INTO `blood_requests` (`id`, `hospital_id`, `patient_name`, `patient_contact`, `blood_group`, `units_required`, `units_fulfilled`, `units_reserved`, `urgency`, `status`, `required_by`, `medical_notes`, `created_at`) VALUES
-- Active Critical Emergencies (Required for Public Board & Emergency API)
(1, 1, 'Emergency ICU Patient A', '03009990001', 'O_NEGATIVE', 2, 0, 1, 'CRITICAL', 'OPEN', DATE_ADD(NOW(), INTERVAL 4 HOUR), 'Severe trauma accident victim requiring emergency transfusion', NOW()),
(2, 2, 'Cardiac Surgery Patient B', '03009990002', 'A_NEGATIVE', 3, 1, 1, 'CRITICAL', 'OPEN', DATE_ADD(NOW(), INTERVAL 6 HOUR), 'Undergoing open-heart coronary bypass', NOW()),
(3, 4, 'Oncology Patient C', '03009990003', 'B_NEGATIVE', 2, 0, 0, 'CRITICAL', 'OPEN', DATE_ADD(NOW(), INTERVAL 8 HOUR), 'Acute leukemia blast crisis requiring platelets and packed red cells', NOW()),

-- Active Urgent Requests
(4, 1, 'Obstetric Patient D', '03009990004', 'O_POSITIVE', 3, 1, 1, 'URGENT', 'OPEN', DATE_ADD(NOW(), INTERVAL 14 HOUR), 'Postpartum hemorrhage after emergency cesarean delivery', NOW()),
(5, 3, 'Thalassemia Child E', '03009990005', 'B_POSITIVE', 2, 0, 1, 'URGENT', 'OPEN', DATE_ADD(NOW(), INTERVAL 18 HOUR), 'Monthly routine transfusion schedule delayed due to shortage', NOW()),
(6, 5, 'Surgical Patient F', '03009990006', 'AB_NEGATIVE', 1, 0, 0, 'URGENT', 'OPEN', DATE_ADD(NOW(), INTERVAL 20 HOUR), 'Scheduled tumor resection surgery', NOW()),
(7, 2, 'Orthopedic Patient G', '03009990007', 'A_POSITIVE', 2, 0, 0, 'URGENT', 'OPEN', DATE_ADD(NOW(), INTERVAL 24 HOUR), 'Femur fracture reconstructive surgery', NOW()),

-- Active Normal Requests
(8, 3, 'Anemia Patient H', '03009990008', 'O_POSITIVE', 1, 0, 0, 'NORMAL', 'OPEN', DATE_ADD(NOW(), INTERVAL 48 HOUR), 'Chronic severe anemia management', NOW()),
(9, 4, 'Dialysis Patient I', '03009990009', 'AB_POSITIVE', 2, 0, 0, 'NORMAL', 'OPEN', DATE_ADD(NOW(), INTERVAL 60 HOUR), 'End-stage renal disease support', NOW()),
(10, 5, 'Pediatric Patient J', '03009990010', 'B_POSITIVE', 1, 0, 0, 'NORMAL', 'OPEN', DATE_ADD(NOW(), INTERVAL 72 HOUR), 'Pediatric surgical standby', NOW()),

-- Fulfilled Historical Requests
(11, 1, 'Recovered Patient K', '03009990011', 'O_NEGATIVE', 2, 2, 0, 'CRITICAL', 'FULFILLED', DATE_SUB(NOW(), INTERVAL 5 DAY), 'Emergency transfusion completed successfully', DATE_SUB(NOW(), INTERVAL 6 DAY)),
(12, 1, 'Trauma Patient L', '03009990012', 'A_POSITIVE', 3, 3, 0, 'URGENT', 'FULFILLED', DATE_SUB(NOW(), INTERVAL 10 DAY), 'Road accident patient fully transfused', DATE_SUB(NOW(), INTERVAL 11 DAY)),
(13, 2, 'Vascular Patient M', '03009990013', 'B_POSITIVE', 4, 4, 0, 'CRITICAL', 'FULFILLED', DATE_SUB(NOW(), INTERVAL 15 DAY), 'Aneurysm repair surgery completed', DATE_SUB(NOW(), INTERVAL 16 DAY)),
(14, 4, 'Hematology Patient N', '03009990014', 'O_POSITIVE', 2, 2, 0, 'NORMAL', 'FULFILLED', DATE_SUB(NOW(), INTERVAL 20 DAY), 'Aplastic anemia support units provided', DATE_SUB(NOW(), INTERVAL 21 DAY)),
(15, 5, 'Burn Center Patient O', '03009990015', 'AB_POSITIVE', 2, 2, 0, 'URGENT', 'FULFILLED', DATE_SUB(NOW(), INTERVAL 25 DAY), 'Skin graft operation blood reserve utilized', DATE_SUB(NOW(), INTERVAL 26 DAY)),

-- Cancelled Requests (Demonstrating trust score evaluation & cancellations)
(16, 2, 'Cancelled Patient P', '03009990016', 'B_NEGATIVE', 1, 0, 0, 'NORMAL', 'CANCELLED', DATE_SUB(NOW(), INTERVAL 3 DAY), 'Patient transferred to private clinic; requisition cancelled', DATE_SUB(NOW(), INTERVAL 4 DAY)),
(17, 5, 'Cancelled Patient Q', '03009990017', 'O_POSITIVE', 2, 0, 0, 'URGENT', 'CANCELLED', DATE_SUB(NOW(), INTERVAL 8 DAY), 'Family arranged direct replacement donor', DATE_SUB(NOW(), INTERVAL 9 DAY)),

-- Expired Requests (Demonstrating background scheduler auto-expiry)
(18, 3, 'Expired Patient R', '03009990018', 'AB_NEGATIVE', 2, 0, 0, 'CRITICAL', 'EXPIRED', DATE_SUB(NOW(), INTERVAL 2 DAY), 'Requisition window passed without fulfillment', DATE_SUB(NOW(), INTERVAL 3 DAY)),
(19, 4, 'Expired Patient S', '03009990019', 'A_NEGATIVE', 1, 0, 0, 'NORMAL', 'EXPIRED', DATE_SUB(NOW(), INTERVAL 4 DAY), 'Surgery rescheduled; window elapsed', DATE_SUB(NOW(), INTERVAL 5 DAY)),

-- Pending / Rejected Requests (Demonstrating admin verification and rejection)
(20, 1, 'Test Verification Patient T', '03009990020', 'O_NEGATIVE', 2, 0, 0, 'CRITICAL', 'PENDING', DATE_ADD(NOW(), INTERVAL 12 HOUR), 'Awaiting administrative verification', NOW()),
(21, 3, 'Duplicate Patient U', '03009990021', 'B_POSITIVE', 1, 0, 0, 'NORMAL', 'REJECTED', DATE_SUB(NOW(), INTERVAL 1 DAY), 'Duplicate entry submitted in error; rejected by admin', DATE_SUB(NOW(), INTERVAL 2 DAY)),
(22, 2, 'General Medical Patient V', '03009990022', 'A_POSITIVE', 2, 1, 0, 'OPEN', 'OPEN', DATE_ADD(NOW(), INTERVAL 30 HOUR), 'Internal medicine department requirement', NOW())
ON DUPLICATE KEY UPDATE `patient_name` = VALUES(`patient_name`);

-- ----------------------------------------------------------------------------
-- 8. Request Matches
-- ----------------------------------------------------------------------------
INSERT INTO `request_matches` (`id`, `blood_request_id`, `donor_id`, `match_score`, `status`, `notified_at`, `responded_at`) VALUES
(1, 1, 5, 100, 'ACCEPTED', DATE_SUB(NOW(), INTERVAL 2 HOUR), DATE_SUB(NOW(), INTERVAL 1 HOUR)),
(2, 1, 7, 90, 'NOTIFIED', DATE_SUB(NOW(), INTERVAL 2 HOUR), NULL),
(3, 2, 13, 100, 'ACCEPTED', DATE_SUB(NOW(), INTERVAL 3 HOUR), DATE_SUB(NOW(), INTERVAL 2 HOUR)),
(4, 2, 15, 95, 'DECLINED', DATE_SUB(NOW(), INTERVAL 3 HOUR), DATE_SUB(NOW(), INTERVAL 2 HOUR)),
(5, 3, 21, 100, 'NOTIFIED', DATE_SUB(NOW(), INTERVAL 4 HOUR), NULL),
(6, 4, 1, 100, 'ACCEPTED', DATE_SUB(NOW(), INTERVAL 5 HOUR), DATE_SUB(NOW(), INTERVAL 4 HOUR)),
(7, 4, 3, 95, 'NOTIFIED', DATE_SUB(NOW(), INTERVAL 5 HOUR), NULL),
(8, 5, 17, 100, 'ACCEPTED', DATE_SUB(NOW(), INTERVAL 6 HOUR), DATE_SUB(NOW(), INTERVAL 5 HOUR)),
(9, 6, 29, 100, 'NOTIFIED', DATE_SUB(NOW(), INTERVAL 7 HOUR), NULL),
(10, 7, 9, 100, 'NOTIFIED', DATE_SUB(NOW(), INTERVAL 8 HOUR), NULL)
ON DUPLICATE KEY UPDATE `status` = VALUES(`status`);

-- ----------------------------------------------------------------------------
-- 9. Completed Donations
-- ----------------------------------------------------------------------------
INSERT INTO `donations` (`id`, `donor_id`, `hospital_id`, `blood_request_id`, `donation_date`, `units_donated`, `notes`, `created_at`) VALUES
(1, 5, 1, 11, '2026-06-01', 1, 'Emergency trauma donation successfully collected', DATE_SUB(NOW(), INTERVAL 5 DAY)),
(2, 7, 1, 11, '2026-03-20', 1, 'Routine second unit fulfillment', DATE_SUB(NOW(), INTERVAL 5 DAY)),
(3, 9, 1, 12, '2026-07-12', 1, 'Trauma patient donation', DATE_SUB(NOW(), INTERVAL 10 DAY)),
(4, 11, 1, 12, '2026-02-10', 1, 'Second unit fulfilled', DATE_SUB(NOW(), INTERVAL 10 DAY)),
(5, 15, 1, 12, '2026-05-01', 1, 'Compatible A- donor unit', DATE_SUB(NOW(), INTERVAL 10 DAY)),
(6, 17, 2, 13, '2026-07-04', 1, 'Vascular surgical support unit', DATE_SUB(NOW(), INTERVAL 15 DAY)),
(7, 19, 2, 13, '2026-01-20', 1, 'Experienced donor contribution', DATE_SUB(NOW(), INTERVAL 15 DAY)),
(8, 1, 4, 14, '2026-05-10', 1, 'Routine whole-blood unit', DATE_SUB(NOW(), INTERVAL 20 DAY)),
(9, 3, 4, 14, '2026-04-15', 1, 'Second unit complete', DATE_SUB(NOW(), INTERVAL 20 DAY)),
(10, 25, 5, 15, '2026-07-28', 1, 'AB positive unit for burn center', DATE_SUB(NOW(), INTERVAL 25 DAY)),
(11, 27, 5, 15, '2026-03-14', 1, 'Second unit for burn center', DATE_SUB(NOW(), INTERVAL 25 DAY))
ON DUPLICATE KEY UPDATE `units_donated` = VALUES(`units_donated`);

-- ----------------------------------------------------------------------------
-- 10. Blood Inventory
-- ----------------------------------------------------------------------------
INSERT INTO `blood_inventory` (`id`, `hospital_id`, `blood_group`, `available_units`, `reserved_units`, `inventory_status`, `last_updated`, `created_at`) VALUES
-- Aga Khan University Hospital
(1, 1, 'O_POSITIVE', 8, 1, 'ADEQUATE', NOW(), NOW()),
(2, 1, 'O_NEGATIVE', 2, 1, 'LOW_STOCK', NOW(), NOW()),
(3, 1, 'A_POSITIVE', 5, 0, 'ADEQUATE', NOW(), NOW()),
(4, 1, 'A_NEGATIVE', 1, 0, 'LOW_STOCK', NOW(), NOW()),
(5, 1, 'B_POSITIVE', 6, 0, 'ADEQUATE', NOW(), NOW()),
(6, 1, 'B_NEGATIVE', 2, 0, 'LOW_STOCK', NOW(), NOW()),
(7, 1, 'AB_POSITIVE', 4, 0, 'ADEQUATE', NOW(), NOW()),
(8, 1, 'AB_NEGATIVE', 0, 0, 'OUT_OF_STOCK', NOW(), NOW()),

-- Liaquat National Hospital
(9, 2, 'O_POSITIVE', 4, 0, 'ADEQUATE', NOW(), NOW()),
(10, 2, 'O_NEGATIVE', 1, 0, 'LOW_STOCK', NOW(), NOW()),
(11, 2, 'A_POSITIVE', 6, 1, 'ADEQUATE', NOW(), NOW()),
(12, 2, 'A_NEGATIVE', 1, 1, 'LOW_STOCK', NOW(), NOW()),
(13, 2, 'B_POSITIVE', 5, 0, 'ADEQUATE', NOW(), NOW()),
(14, 2, 'B_NEGATIVE', 0, 0, 'OUT_OF_STOCK', NOW(), NOW()),
(15, 2, 'AB_POSITIVE', 3, 0, 'ADEQUATE', NOW(), NOW()),
(16, 2, 'AB_NEGATIVE', 1, 0, 'LOW_STOCK', NOW(), NOW()),

-- Civil Hospital Karachi
(17, 3, 'O_POSITIVE', 3, 0, 'ADEQUATE', NOW(), NOW()),
(18, 3, 'O_NEGATIVE', 0, 0, 'OUT_OF_STOCK', NOW(), NOW()),
(19, 3, 'A_POSITIVE', 4, 0, 'ADEQUATE', NOW(), NOW()),
(20, 3, 'B_POSITIVE', 2, 1, 'LOW_STOCK', NOW(), NOW())
ON DUPLICATE KEY UPDATE `available_units` = VALUES(`available_units`);

SET FOREIGN_KEY_CHECKS = 1;
