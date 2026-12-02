-- ============================================================================
-- DonorNexa — Database Triggers Definition
-- Automated Business Logic & Consistency Enforcement in MySQL
-- ============================================================================

USE `donornexa_db`;

DROP TRIGGER IF EXISTS `trg_donations_after_insert`;

DELIMITER //

-- ----------------------------------------------------------------------------
-- Trigger: trg_donations_after_insert
-- When a donation record is logged:
-- 1. Updates donor last_donation_date to the donation date.
-- 2. Increments donor lifetime donation_count by units donated.
-- 3. Sets donor availability to ON_COOLDOWN.
-- 4. If linked to an active blood_request, increments units_fulfilled and auto-fulfills if target reached.
-- ----------------------------------------------------------------------------
CREATE TRIGGER `trg_donations_after_insert`
AFTER INSERT ON `donations`
FOR EACH ROW
BEGIN
    -- 1. Update Donor tracking fields
    UPDATE `donors`
    SET `last_donation_date` = NEW.donation_date,
        `donation_count` = `donation_count` + NEW.units_donated,
        `availability` = 'ON_COOLDOWN',
        `updated_at` = NOW()
    WHERE `id` = NEW.donor_id;

    -- 2. Update Blood Request if associated
    IF NEW.blood_request_id IS NOT NULL THEN
        UPDATE `blood_requests`
        SET `units_fulfilled` = `units_fulfilled` + NEW.units_donated,
            `status` = CASE 
                WHEN (`units_fulfilled` + NEW.units_donated) >= `units_required` THEN 'FULFILLED'
                ELSE `status`
            END,
            `updated_at` = NOW()
        WHERE `id` = NEW.blood_request_id;
    END IF;
END //

-- ----------------------------------------------------------------------------
-- Trigger: trg_hospitals_trust_score_penalty
-- Automatically prevents negative trust score when cancellations or penalties occur
-- ----------------------------------------------------------------------------
DROP TRIGGER IF EXISTS `trg_hospitals_before_update` //

CREATE TRIGGER `trg_hospitals_before_update`
BEFORE UPDATE ON `hospitals`
FOR EACH ROW
BEGIN
    IF NEW.trust_score < 0 THEN
        SET NEW.trust_score = 0;
    END IF;
    IF NEW.trust_score > 100 THEN
        SET NEW.trust_score = 100;
    END IF;
END //

DELIMITER ;
