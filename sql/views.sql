-- ============================================================================
-- DonorNexa — Database Views Definition
-- Analytical and Operational Views for Reporting & Eligibility
-- ============================================================================

USE `donornexa_db`;

-- ----------------------------------------------------------------------------
-- 1. View: v_eligible_donors
-- Core University CEP View: Returns all voluntary donors meeting full medical,
-- operational, and cooldown criteria based on live system settings.
-- ----------------------------------------------------------------------------
DROP VIEW IF EXISTS `v_eligible_donors`;
CREATE VIEW `v_eligible_donors` AS
SELECT 
    d.id AS donor_id,
    u.id AS user_id,
    u.full_name,
    u.email,
    u.phone_number,
    d.blood_group,
    d.gender,
    d.date_of_birth,
    TIMESTAMPDIFF(YEAR, d.date_of_birth, CURDATE()) AS age,
    d.weight,
    c.id AS city_id,
    c.name AS city_name,
    p.id AS province_id,
    p.name AS province_name,
    d.availability,
    d.verification_status,
    d.last_donation_date,
    COALESCE(DATEDIFF(CURDATE(), d.last_donation_date), 9999) AS days_since_last_donation,
    d.donation_count
FROM donors d
JOIN users u ON d.user_id = u.id
JOIN cities c ON d.city_id = c.id
JOIN provinces p ON c.province_id = p.id
WHERE u.account_status = 'ACTIVE'
  AND u.is_enabled = 1
  AND d.verification_status = 'VERIFIED'
  AND d.availability = 'AVAILABLE'
  AND d.weight >= 50.0
  AND TIMESTAMPDIFF(YEAR, d.date_of_birth, CURDATE()) BETWEEN 18 AND 60
  AND (
      d.last_donation_date IS NULL
      OR DATEDIFF(CURDATE(), d.last_donation_date) >= COALESCE(
          (SELECT CAST(setting_value AS UNSIGNED) FROM system_settings WHERE setting_key = 'cooldown_days'),
          90
      )
  );

-- ----------------------------------------------------------------------------
-- 2. View: v_hospital_summary
-- Aggregated operational performance and trust ratings of registered hospitals
-- ----------------------------------------------------------------------------
DROP VIEW IF EXISTS `v_hospital_summary`;
CREATE VIEW `v_hospital_summary` AS
SELECT 
    h.id AS hospital_id,
    h.hospital_name,
    h.license_number,
    c.name AS city_name,
    p.name AS province_name,
    h.verification_status,
    h.trust_score,
    COUNT(br.id) AS total_requests,
    SUM(CASE WHEN br.status = 'FULFILLED' THEN 1 ELSE 0 END) AS fulfilled_requests,
    SUM(CASE WHEN br.status IN ('OPEN', 'APPROVED') THEN 1 ELSE 0 END) AS active_requests,
    SUM(CASE WHEN br.status = 'CANCELLED' THEN 1 ELSE 0 END) AS cancelled_requests,
    ROUND(
        COALESCE(
            (SUM(CASE WHEN br.status = 'FULFILLED' THEN 1 ELSE 0 END) * 100.0) / 
            NULLIF(COUNT(br.id), 0),
            0.0
        ), 
        1
    ) AS fulfillment_rate_percent
FROM hospitals h
JOIN cities c ON h.city_id = c.id
JOIN provinces p ON c.province_id = p.id
LEFT JOIN blood_requests br ON h.id = br.hospital_id
GROUP BY h.id, h.hospital_name, h.license_number, c.name, p.name, h.verification_status, h.trust_score;

-- ----------------------------------------------------------------------------
-- 3. View: v_blood_stock_summary
-- Current on-shelf blood inventory by hospital and blood group
-- ----------------------------------------------------------------------------
DROP VIEW IF EXISTS `v_blood_stock_summary`;
CREATE VIEW `v_blood_stock_summary` AS
SELECT 
    h.id AS hospital_id,
    h.hospital_name,
    c.name AS city_name,
    bi.blood_group,
    bi.available_units,
    bi.reserved_units,
    (bi.available_units - bi.reserved_units) AS net_available_units,
    CASE 
        WHEN bi.available_units = 0 THEN 'OUT_OF_STOCK'
        WHEN bi.available_units < 3 THEN 'LOW_STOCK'
        ELSE 'ADEQUATE'
    END AS stock_level_status,
    bi.last_updated
FROM blood_inventory bi
JOIN hospitals h ON bi.hospital_id = h.id
JOIN cities c ON h.city_id = c.id;

-- ----------------------------------------------------------------------------
-- 4. View: v_urgent_unfulfilled_requests
-- Real-time emergency requisitions requiring immediate coordination
-- ----------------------------------------------------------------------------
DROP VIEW IF EXISTS `v_urgent_unfulfilled_requests`;
CREATE VIEW `v_urgent_unfulfilled_requests` AS
SELECT 
    br.id AS request_id,
    h.hospital_name,
    c.name AS city_name,
    br.blood_group,
    br.urgency,
    br.units_required,
    br.units_fulfilled,
    (br.units_required - br.units_fulfilled) AS units_needed,
    br.required_by,
    TIMESTAMPDIFF(MINUTE, NOW(), br.required_by) AS minutes_remaining,
    br.status
FROM blood_requests br
JOIN hospitals h ON br.hospital_id = h.id
JOIN cities c ON h.city_id = c.id
WHERE br.status IN ('OPEN', 'APPROVED')
  AND br.required_by > NOW()
ORDER BY 
    CASE br.urgency 
        WHEN 'CRITICAL' THEN 1 
        WHEN 'URGENT' THEN 2 
        ELSE 3 
    END, 
    br.required_by ASC;
