# DonorNexa — Database Design & Schema Specification

**Database Management System:** MySQL 8.0 Enterprise / Community Server  
**ORM Layer:** Hibernate ORM 6.6 / Spring Data JPA  
**Character Set / Collation:** `utf8mb4` / `utf8mb4_unicode_ci`  
**Test Profile Database:** In-memory H2 with MySQL dialect simulation  
**DDL / DML Suite:** Located in `sql/schema.sql`, `sql/seed.sql`, `sql/views.sql`, `sql/triggers.sql`, `sql/reports.sql`

---

## 1. Entity-Relationship Model

```mermaid
erDiagram
    USERS ||--o| DONORS : "profiles"
    USERS ||--o| HOSPITALS : "profiles"
    USERS ||--o{ NOTIFICATIONS : "receives"
    USERS ||--o{ MESSAGES : "sends"
    USERS ||--o{ AUDIT_LOGS : "acts"
    PROVINCES ||--o{ CITIES : "contains"
    PROVINCES ||--o{ DONORS : "resides in"
    CITIES ||--o{ DONORS : "resides in"
    PROVINCES ||--o{ HOSPITALS : "located in"
    CITIES ||--o{ HOSPITALS : "located in"
    PROVINCES ||--o{ BLOOD_REQUESTS : "originates in"
    CITIES ||--o{ BLOOD_REQUESTS : "originates in"
    HOSPITALS ||--o{ BLOOD_REQUESTS : "issues"
    HOSPITALS ||--o{ BLOOD_INVENTORY : "stocks"
    HOSPITALS ||--o{ DONATIONS : "facilitates"
    DONORS ||--o{ DONATIONS : "donates"
    BLOOD_REQUESTS ||--o{ REQUEST_MATCHES : "matched with"
    DONORS ||--o{ REQUEST_MATCHES : "selected for"
    BLOOD_REQUESTS ||--o{ CONVERSATIONS : "relates to"
    CONVERSATIONS ||--o{ MESSAGES : "contains"
    SETTINGS ||--|| SETTINGS : "configures"
```

---

## 2. Table Schemas, Constraints & Indexes (3NF)

### 2.1. `users`
Central credentials and authentication entity for all platform actors.

| Column | Type | Nullable | Constraints & Description |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | NO | Primary Key, Auto-Increment |
| `email` | `VARCHAR(120)` | NO | Unique index `idx_users_email`, lowercase login |
| `password_hash` | `VARCHAR(255)` | NO | BCrypt salted hash ($2a$ / $2b$) |
| `full_name` | `VARCHAR(100)` | NO | User or representative display name |
| `phone_number` | `VARCHAR(20)` | NO | Validated contact phone number |
| `role` | `VARCHAR(20)` | NO | Enum: `DONOR`, `HOSPITAL`, `ADMIN` |
| `account_status` | `VARCHAR(25)`| NO | Enum: `ACTIVE`, `PENDING_VERIFICATION`, `SUSPENDED`, `REJECTED` |
| `enabled` | `BOOLEAN` | NO | Default `TRUE`; controls Spring Security login capability |
| `must_change_password`| `BOOLEAN` | NO | Default `FALSE`; `TRUE` for initial admin login |
| `created_at` | `DATETIME(6)` | NO | Timestamp of registration |
| `updated_at` | `DATETIME(6)` | YES | Timestamp of last modification |

---

### 2.2. `donors`
Extended voluntary blood donor medical profile.

| Column | Type | Nullable | Constraints & Description |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | NO | Primary Key, Auto-Increment |
| `user_id` | `BIGINT` | NO | Unique Foreign Key -> `users(id)` ON DELETE CASCADE |
| `blood_group` | `VARCHAR(15)` | NO | Enum: `A_POSITIVE`, `A_NEGATIVE`, `B_POSITIVE`, `B_NEGATIVE`, `O_POSITIVE`, `O_NEGATIVE`, `AB_POSITIVE`, `AB_NEGATIVE` |
| `date_of_birth` | `DATE` | NO | Check: age between 18 and 60 years |
| `gender` | `VARCHAR(10)` | NO | Enum: `MALE`, `FEMALE`, `OTHER` |
| `weight` | `DOUBLE` | NO | Weight in kg (CHECK weight >= 45.0, minimum 50.0 for eligibility) |
| `last_donation_date`| `DATE` | YES | Date of last donation; determines cooldown deferral |
| `donation_count` | `INT` | NO | Default 0; tracked for gamification badges |
| `photo` | `VARCHAR(255)`| YES | UUID filename of verified profile photo |
| `availability` | `BOOLEAN` | NO | Default `TRUE`; donor's manual availability toggle |
| `verified` | `VARCHAR(20)` | NO | Default `VERIFIED` or `PENDING`; admin verification |
| `rejection_reason` | `VARCHAR(500)`| YES | Administrative remarks if verification rejected |
| `province_id` | `BIGINT` | NO | Foreign Key -> `provinces(id)` |
| `city_id` | `BIGINT` | NO | Foreign Key -> `cities(id)` |
| `complete_address` | `VARCHAR(255)`| NO | Detailed street / residential address |

---

### 2.3. `hospitals`
Extended hospital and blood bank institutional profile.

| Column | Type | Nullable | Constraints & Description |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | NO | Primary Key, Auto-Increment |
| `user_id` | `BIGINT` | NO | Unique Foreign Key -> `users(id)` ON DELETE CASCADE |
| `hospital_name` | `VARCHAR(150)`| NO | Official healthcare facility name |
| `registration_number`| `VARCHAR(60)` | NO | Unique medical registration / regulatory license |
| `licence_file` | `VARCHAR(255)`| YES | UUID filename of uploaded PDF regulatory licence |
| `trust_score` | `INT` | NO | Default 100, bounded 0-100; -5 penalty on request cancellation |
| `contact_number` | `VARCHAR(20)` | NO | Emergency coordination phone |
| `verified` | `VARCHAR(20)` | NO | Enum: `PENDING`, `VERIFIED`, `REJECTED` |
| `rejection_reason` | `VARCHAR(500)`| YES | Reason provided if hospital registration rejected |
| `province_id` | `BIGINT` | NO | Foreign Key -> `provinces(id)` |
| `city_id` | `BIGINT` | NO | Foreign Key -> `cities(id)` |
| `complete_address` | `VARCHAR(255)`| NO | Physical facility campus address |

---

### 2.4. `blood_requests`
Emergency blood requirements posted by registered and verified hospitals.

| Column | Type | Nullable | Constraints & Description |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | NO | Primary Key, Auto-Increment |
| `hospital_id` | `BIGINT` | NO | Foreign Key -> `hospitals(id)` ON DELETE CASCADE |
| `patient_name` | `VARCHAR(100)`| NO | Patient or medical record reference (masked on public views) |
| `blood_group` | `VARCHAR(15)` | NO | Required blood group enum |
| `units_needed` | `INT` | NO | Units required (1 to 20 units) |
| `fulfilled_units`| `INT` | NO | Default `0`; updated on confirmed donations |
| `units_reserved` | `INT` | NO | Default `0`; atomic unit reservation for accepted matches |
| `urgency_level` | `VARCHAR(15)` | NO | Enum: `CRITICAL`, `HIGH`, `MEDIUM`, `LOW` |
| `status` | `VARCHAR(30)` | NO | Enum: `PENDING`, `MATCHING`, `PARTIALLY_FULFILLED`, `FULFILLED`, `CANCELLED`, `EXPIRED`, `REJECTED`, `APPROVED` |
| `required_date` | `DATETIME(6)` | NO | Expected deadline date/time |
| `province_id` | `BIGINT` | NO | Destination Province FK -> `provinces(id)` |
| `city_id` | `BIGINT` | NO | Destination City FK -> `cities(id)` |
| `notes` | `TEXT` | YES | Medical diagnosis / clinical notes |
| `contact_number`| `VARCHAR(20)` | NO | Emergency desk contact number |

---

### 2.5. `request_matches`
Tracks the algorithmic matching between an emergency blood request and potential voluntary donors.

| Column | Type | Nullable | Constraints & Description |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | NO | Primary Key, Auto-Increment |
| `request_id` | `BIGINT` | NO | Foreign Key -> `blood_requests(id)` ON DELETE CASCADE |
| `donor_id` | `BIGINT` | NO | Foreign Key -> `donors(id)` ON DELETE CASCADE |
| `match_score` | `DOUBLE` | NO | Weighted score (0.0 to 100.0) |
| `status` | `VARCHAR(20)` | NO | Enum: `NOTIFIED`, `PENDING`, `ACCEPTED`, `DECLINED`, `NO_RESPONSE`, `CANCELLED`, `COMPLETED` |
| `donor_response_time`| `DATETIME(6)` | YES | Timestamp when donor responded |
| `notes` | `VARCHAR(500)`| YES | Match or triage remarks |

---

### 2.6. `donations`
Verified physical blood donations logged upon arrival and bleeding.

| Column | Type | Nullable | Constraints & Description |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | NO | Primary Key, Auto-Increment |
| `donor_id` | `BIGINT` | NO | Foreign Key -> `donors(id)` |
| `hospital_id` | `BIGINT` | NO | Foreign Key -> `hospitals(id)` |
| `blood_request_id` | `BIGINT` | YES | Foreign Key -> `blood_requests(id)` ON DELETE SET NULL |
| `blood_group` | `VARCHAR(15)` | NO | Blood group collected |
| `units` | `INT` | NO | Volume in units (typically 1 unit = 450 mL) |
| `donation_date` | `DATETIME(6)` | NO | Physical donation timestamp |
| `status` | `VARCHAR(20)` | NO | Enum: `COMPLETED`, `CANCELLED`, `SCREENING_FAILED` |
| `notes` | `VARCHAR(500)`| YES | Phlebotomy observations |

---

### 2.7. `blood_inventory`
Hospital blood bank on-shelf inventory management.

| Column | Type | Nullable | Constraints & Description |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | NO | Primary Key, Auto-Increment |
| `hospital_id` | `BIGINT` | NO | Foreign Key -> `hospitals(id)` ON DELETE CASCADE |
| `blood_group` | `VARCHAR(15)` | NO | Blood group |
| `units_available`| `INT` | NO | Current units held in storage |
| `expiration_date`| `DATE` | NO | Blood expiration threshold (35 days for whole blood) |
| `status` | `VARCHAR(20)` | NO | Enum: `AVAILABLE`, `RESERVED`, `EXPIRED`, `DISCARDED` |

---

### 2.8. `audit_logs`
Immutable administrative audit trail.

| Column | Type | Nullable | Constraints & Description |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | NO | Primary Key, Auto-Increment |
| `actor` | `VARCHAR(120)` | NO | User email or SYSTEM identifier |
| `action` | `VARCHAR(50)` | NO | Enum: `APPROVE_HOSPITAL`, `REJECT_HOSPITAL`, `STATUS_CHANGE`, `REVEAL_CONTACT`, etc. |
| `entity_name` | `VARCHAR(50)` | NO | Target entity (Hospital, BloodRequest, Donor, etc.) |
| `entity_id` | `VARCHAR(50)` | YES | ID of the target record |
| `old_value` | `VARCHAR(255)`| YES | Previous state before modification |
| `new_value` | `VARCHAR(255)`| YES | New state after modification |
| `details` | `TEXT` | YES | Contextual reason or remarks |
| `ip_address` | `VARCHAR(45)` | YES | Client IPv4 / IPv6 address |
| `timestamp` | `DATETIME(6)` | NO | Event occurrence timestamp |

---

### 2.9. `settings`
Dynamic platform configuration parameters.

| Column | Type | Nullable | Constraints & Description |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | NO | Primary Key, Auto-Increment |
| `key_name` | `VARCHAR(50)` | NO | Unique key name (e.g. `donor.cooldown.days`) |
| `value` | `VARCHAR(255)`| NO | Configuration value (e.g. `90`) |
| `description` | `VARCHAR(255)`| YES | Human-readable explanation of setting |
| `created_at` | `DATETIME(6)` | NO | Creation timestamp |
| `updated_at` | `DATETIME(6)` | YES | Update timestamp |

---

## 3. Database Views (`sql/views.sql`)

### 3.1. `v_eligible_donors`
A comprehensive view identifying active, verified voluntary donors who meet all medical criteria:
- Age between 18 and 60 years.
- Body weight $\ge 50$ kg.
- Availability toggle is `TRUE`.
- User account status is `ACTIVE` and `enabled = 1`.
- Cooldown period has elapsed (last donation is NULL or was $\ge 90$ days ago).

```sql
CREATE OR REPLACE VIEW v_eligible_donors AS
SELECT 
    d.id AS donor_id,
    u.id AS user_id,
    u.full_name,
    u.email,
    u.phone_number,
    d.blood_group,
    d.gender,
    d.weight,
    TIMESTAMPDIFF(YEAR, d.date_of_birth, CURDATE()) AS age,
    d.last_donation_date,
    COALESCE(DATEDIFF(CURDATE(), d.last_donation_date), 999) AS days_since_last_donation,
    d.donation_count,
    c.name AS city_name,
    p.name AS province_name
FROM donors d
JOIN users u ON d.user_id = u.id
JOIN cities c ON d.city_id = c.id
JOIN provinces p ON d.province_id = p.id
WHERE u.enabled = 1
  AND u.account_status = 'ACTIVE'
  AND d.availability = 1
  AND d.verified = 'VERIFIED'
  AND d.weight >= 50.0
  AND TIMESTAMPDIFF(YEAR, d.date_of_birth, CURDATE()) BETWEEN 18 AND 60
  AND (d.last_donation_date IS NULL OR DATEDIFF(CURDATE(), d.last_donation_date) >= 90);
```

### 3.2. `v_hospital_summary`
Aggregates hospital performance: trust score, open emergency requests, total fulfilled units, and current active inventory.

### 3.3. `v_blood_stock_summary`
Summarizes available blood units grouped by hospital and ABO/Rh blood group.

### 3.4. `v_urgent_unfulfilled_requests`
Lists open `CRITICAL` and `HIGH` urgency requests with remaining unfulfilled units and countdown hours.

---

## 4. MySQL Triggers (`sql/triggers.sql`)

### 4.1. `trg_donations_after_insert`
Fires automatically after every confirmed donation row insert:
- Updates `donors.last_donation_date` to `NEW.donation_date`.
- Increments `donors.donation_count` by 1.
- Temporarily toggles `donors.availability` to `0` (enforcing medical recovery cooldown).

### 4.2. `trg_hospitals_before_update`
Enforces bounded validation on `hospitals.trust_score`:
- Prevents trust score from exceeding 100.
- Prevents trust score from falling below 0.

---

## 5. Analytical Reports (`sql/reports.sql`)

1. **Monthly Blood Demand vs Supply:** Time-series aggregation comparing requested units against fulfilled donations per month.
2. **City-Wise Blood Scarcity Index:** Identifies geographic regions with the largest deficit between required and available units.
3. **Donor Response Latency & Acceptance Rate:** Evaluates donor responsiveness from notification time to acceptance.
4. **Hospital Emergency Request Volume & Fulfillment Rate:** Measures institutional emergency reliability and completion percentages.
5. **Blood Inventory Expiration Risk Analysis:** Flags on-shelf inventory approaching the 35-day whole blood expiration threshold.
