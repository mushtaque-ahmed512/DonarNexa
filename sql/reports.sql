-- ============================================================================
-- DonorNexa — Analytical Reports & Management Queries
-- Complex Multi-Table JOINs, Aggregates, Grouping, and KPI Metrics
-- ============================================================================

USE `donornexa_db`;

-- ----------------------------------------------------------------------------
-- Report 1: Blood Group Demand vs. Voluntary Donor Supply & Fulfillment Rate
-- Evaluates which blood types suffer from structural supply bottlenecks.
-- ----------------------------------------------------------------------------
SELECT 
    bg.blood_group,
    COALESCE(d_stats.total_registered_donors, 0) AS registered_donors,
    COALESCE(d_stats.active_available_donors, 0) AS active_available_donors,
    COALESCE(req_stats.total_requests, 0) AS total_emergency_requests,
    COALESCE(req_stats.units_demanded, 0) AS units_demanded,
    COALESCE(req_stats.units_fulfilled, 0) AS units_fulfilled,
    ROUND(
        COALESCE(
            (req_stats.units_fulfilled * 100.0) / NULLIF(req_stats.units_demanded, 0),
            0.0
        ),
        1
    ) AS demand_fulfillment_rate_percent
FROM (
    SELECT 'A_POSITIVE' AS blood_group UNION ALL
    SELECT 'A_NEGATIVE' UNION ALL
    SELECT 'B_POSITIVE' UNION ALL
    SELECT 'B_NEGATIVE' UNION ALL
    SELECT 'AB_POSITIVE' UNION ALL
    SELECT 'AB_NEGATIVE' UNION ALL
    SELECT 'O_POSITIVE' UNION ALL
    SELECT 'O_NEGATIVE'
) bg
LEFT JOIN (
    SELECT 
        blood_group,
        COUNT(*) AS total_registered_donors,
        SUM(CASE WHEN availability = 'AVAILABLE' AND verification_status = 'VERIFIED' THEN 1 ELSE 0 END) AS active_available_donors
    FROM donors
    GROUP BY blood_group
) d_stats ON bg.blood_group = d_stats.blood_group
LEFT JOIN (
    SELECT 
        blood_group,
        COUNT(*) AS total_requests,
        SUM(units_required) AS units_demanded,
        SUM(units_fulfilled) AS units_fulfilled
    FROM blood_requests
    GROUP BY blood_group
) req_stats ON bg.blood_group = req_stats.blood_group
ORDER BY units_demanded DESC;

-- ----------------------------------------------------------------------------
-- Report 2: Hospital Emergency Coordination Performance & Trust Score Audit
-- Ranks hospitals by emergency handling speed, fulfillment volume, and reliability.
-- ----------------------------------------------------------------------------
SELECT 
    h.id AS hospital_id,
    h.hospital_name,
    c.name AS city,
    h.trust_score,
    COUNT(br.id) AS total_requests_created,
    SUM(CASE WHEN br.urgency = 'CRITICAL' THEN 1 ELSE 0 END) AS critical_requests,
    SUM(CASE WHEN br.status = 'FULFILLED' THEN 1 ELSE 0 END) AS fulfilled_count,
    SUM(CASE WHEN br.status = 'CANCELLED' THEN 1 ELSE 0 END) AS cancelled_count,
    SUM(CASE WHEN br.status = 'EXPIRED' THEN 1 ELSE 0 END) AS expired_count,
    ROUND(
        COALESCE(
            (SUM(CASE WHEN br.status = 'FULFILLED' THEN 1 ELSE 0 END) * 100.0) / NULLIF(COUNT(br.id), 0),
            0.0
        ),
        1
    ) AS request_success_rate_percent
FROM hospitals h
JOIN cities c ON h.city_id = c.id
LEFT JOIN blood_requests br ON h.id = br.hospital_id
GROUP BY h.id, h.hospital_name, c.name, h.trust_score
ORDER BY h.trust_score DESC, total_requests_created DESC;

-- ----------------------------------------------------------------------------
-- Report 3: Critical Blood Shortage & Inventory Deficit Analysis
-- Identifies hospitals with unmet emergency blood demand exceeding inventory.
-- ----------------------------------------------------------------------------
SELECT 
    h.hospital_name,
    c.name AS city_name,
    req.blood_group,
    req.pending_units_demanded,
    COALESCE(inv.available_units, 0) AS on_hand_inventory_units,
    (req.pending_units_demanded - COALESCE(inv.available_units, 0)) AS net_units_shortage
FROM (
    SELECT 
        hospital_id,
        blood_group,
        SUM(units_required - units_fulfilled) AS pending_units_demanded
    FROM blood_requests
    WHERE status IN ('OPEN', 'APPROVED')
    GROUP BY hospital_id, blood_group
) req
JOIN hospitals h ON req.hospital_id = h.id
JOIN cities c ON h.city_id = c.id
LEFT JOIN blood_inventory inv ON req.hospital_id = inv.hospital_id AND req.blood_group = inv.blood_group
WHERE (req.pending_units_demanded - COALESCE(inv.available_units, 0)) > 0
ORDER BY net_units_shortage DESC;

-- ----------------------------------------------------------------------------
-- Report 4: Geographic Donor Density and Immediate Availability by Province & City
-- Maps prospective volunteer donor coverage across geographic zones.
-- ----------------------------------------------------------------------------
SELECT 
    p.name AS province,
    c.name AS city,
    COUNT(d.id) AS total_registered_donors,
    SUM(CASE WHEN d.availability = 'AVAILABLE' AND d.verification_status = 'VERIFIED' THEN 1 ELSE 0 END) AS ready_to_donate_now,
    SUM(CASE WHEN d.availability = 'ON_COOLDOWN' THEN 1 ELSE 0 END) AS currently_on_cooldown,
    SUM(CASE WHEN d.blood_group IN ('O_NEGATIVE', 'O_POSITIVE') THEN 1 ELSE 0 END) AS universal_type_donors
FROM provinces p
JOIN cities c ON p.id = c.province_id
LEFT JOIN donors d ON c.id = d.city_id
GROUP BY p.name, c.name
ORDER BY p.name ASC, ready_to_donate_now DESC;

-- ----------------------------------------------------------------------------
-- Report 5: Donor Loyalty & Gamification Milestone Distribution
-- Tracks donor engagement across Bronze (1+), Silver (5+), and Gold (10+) tiers.
-- ----------------------------------------------------------------------------
SELECT 
    CASE 
        WHEN d.donation_count >= 10 THEN 'GOLD (10+ Lifetime Donations)'
        WHEN d.donation_count >= 5  THEN 'SILVER (5–9 Lifetime Donations)'
        WHEN d.donation_count >= 1  THEN 'BRONZE (1–4 Lifetime Donations)'
        ELSE 'REGISTERED (0 Donations Yet)'
    END AS milestone_tier,
    COUNT(*) AS donor_count,
    ROUND(COUNT(*) * 100.0 / (SELECT COUNT(*) FROM donors), 1) AS percent_of_donor_base,
    SUM(d.donation_count) AS total_units_contributed_by_tier
FROM donors d
GROUP BY 
    CASE 
        WHEN d.donation_count >= 10 THEN 'GOLD (10+ Lifetime Donations)'
        WHEN d.donation_count >= 5  THEN 'SILVER (5–9 Lifetime Donations)'
        WHEN d.donation_count >= 1  THEN 'BRONZE (1–4 Lifetime Donations)'
        ELSE 'REGISTERED (0 Donations Yet)'
    END
ORDER BY MIN(d.donation_count) DESC;
