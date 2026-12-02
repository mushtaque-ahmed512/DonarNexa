# DonorNexa — Existing Project Audit & Codebase Inspection Report

**Project Name:** DonorNexa — Smart Emergency Blood-Donor Coordination Portal  
**Course:** Web Engineering — Complex Engineering Problem (CEP)  
**Inspection Date:** November 2026  
**Auditor:** Senior Software Architect & University Project Mentor  
**Scope:** Complete Codebase Inspection against Official 7-Page CEP Specification (`23SW_WE_CEP_PHP_Project.pdf`)

---

## 1. Executive Summary

A comprehensive inspection of the existing DonorNexa application was conducted across the source code, database architecture, security controls, Thymeleaf templates, stylesheets, JavaScript, and the automated test suite.

### Key Metrics
- **Source Files:** 157 Java classes
- **Test Files:** 24 Test classes
- **Test Suite Results:** 363 tests executed, **363 passed, 0 failures, 0 errors**
- **Frontend Templates:** 63 Thymeleaf HTML templates across `admin`, `donor`, `hospital`, `auth`, `public`, `error`, and `fragments`
- **Static Assets:** 4 custom stylesheets (`style.css`, `messaging.css`, `notifications.css`, `donornexa.css`/`dashboard.css`), 1 JavaScript module (`location-dropdown.js`)
- **Technology Stack:** Java 21, Spring Boot 3.5.7, Spring Security 6, Spring Data JPA, Hibernate 6.6, MySQL 8 / H2 Test DB, Thymeleaf, Bootstrap 5.3.8, Bootstrap Icons 1.11.3

---

## 2. Detailed Audit by CEP Requirement Module

### 2.1 Public / Guest Module (CEP §4.1)
- **Implemented:**
  - Landing page routing (`HomeController.java` -> `public/home.html`).
  - Navigation bar with role-specific login/register dropdowns.
  - Subsystem access cards for Donors, Hospitals, and Administrators.
  - Pakistan geographic city/province cascading dropdowns via `LocationController.java` (`/api/locations/provinces`, `/api/locations/cities?provinceId=...`).
- **Gaps & Deficiencies:**
  - **Live AJAX Statistics Missing:** The landing page does not dynamically fetch active blood requests, total registered donors, and fulfilled units via JavaScript Fetch/AJAX.
  - **Public Active Emergencies Board Missing:** CEP requires a public board displaying blood group, city, urgency level, and countdown timer (without revealing patient names or contact numbers). This board is absent on `home.html`.

### 2.2 Authentication & Authorization Module (CEP §4.2, §4.3, §8, §22)
- **Implemented:**
  - Form-based Spring Security 6 configuration in `SecurityConfig.java`.
  - BCrypt password hashing (`BCryptPasswordEncoder`).
  - Role-Based Access Control (`ROLE_ADMIN`, `ROLE_HOSPITAL`, `ROLE_DONOR`).
  - Split registration endpoints for donors (`/register/donor`) and hospitals (`/register/hospital`).
  - Session timeout of 30 minutes with `HttpOnly` and `SameSite=Lax` cookies.
  - Custom `RoleBasedSuccessHandler` redirecting users to `/admin/dashboard`, `/hospital/dashboard`, or `/donor/dashboard`.
  - First-login password change interceptor for default system administrators.
- **Gaps & Deficiencies:**
  - Hospital licence upload is currently a plain registration number text input rather than a validated PDF file upload.

### 2.3 Donor Module (CEP §4.2, §10)
- **Implemented:**
  - Donor profile management, editing, blood group, date of birth, weight, city association.
  - Availability toggle (`isAvailable = true/false`) in `DonorController.java`.
  - 90-day cooldown eligibility engine in `DonorEligibilityService.java`.
  - Matching inbox and request response interface (`DonorMatchController.java`).
  - Two-column responsive coordination chat (`/donor/messages`).
  - Donation history view (`donation-history.html`).
- **Gaps & Deficiencies:**
  - **Profile Photo Upload Missing:** The `Donor` entity lacks a `photo` field; no multipart upload handler exists for JPG/PNG validation (max 2MB, MIME check, unique filename generation).
  - **Donation Badges Missing:** While badge packages exist, badges (1st donation, 5th donation, 10th donation) are not explicitly evaluated or rendered on the donor dashboard/profile.

### 2.4 Hospital Module (CEP §4.3, §7, §15)
- **Implemented:**
  - Hospital registration, profile management, and dashboard overview.
  - Verification workflow (`PENDING`, `VERIFIED`, `REJECTED`) managed by administrator.
  - Blood request creation (`CreateBloodRequestDTO.java`, `HospitalBloodRequestController.java`).
  - Hospital match coordination view (`HospitalMatchCoordinationController.java`).
  - Direct messaging with matched donors (`/hospital/messages`).
  - Donation recording and hospital-specific blood inventory management (`HospitalInventoryService.java`).
- **Gaps & Deficiencies:**
  - **Licence Document PDF Upload Missing:** The `Hospital` entity lacks `licence_file`.
  - **Trust Score & Anti-Misuse Incomplete:** The `Hospital` entity lacks `trust_score`. The rule that a hospital cannot maintain more than 3 simultaneous open `CRITICAL` blood requests is not enforced in `HospitalBloodRequestService.java`.
  - Trust score penalty on repeated cancellations is not implemented in the service layer.

### 2.5 Blood Compatibility & Matching Engine (CEP §5, §9, §11)
- **Implemented:**
  - Data-driven ABO/Rh compatibility service in `BloodCompatibilityService.java` covering all 8 blood groups (O-, O+, A-, A+, B-, B+, AB-, AB+).
  - Configurable ranking score algorithm in `DonorMatchingService.java`:
    - Exact blood group bonus (+30)
    - Compatible group (+10)
    - Same-city bonus (+40)
    - Cooldown freshness / days since last donation (+0 to +20)
    - Historical acceptance response rate (+0 to +10)
  - Critical urgency automatic donor pool expansion.
- **Gaps & Deficiencies:**
  - **Pessimistic Locking / Concurrency Protection Incomplete:** `DonorMatchingService.respondToMatch` updates `RequestMatch` but does not acquire a database lock (`SELECT ... FOR UPDATE` / `PESSIMISTIC_WRITE`) on the parent `BloodRequest` to prevent race conditions when multiple donors accept simultaneously for the last remaining unit.

### 2.6 Auto-Expiry & Scheduled Maintenance (CEP §5, §13)
- **Gaps & Deficiencies:**
  - **No Scheduling Configured:** Spring `@EnableScheduling` is not enabled, and no scheduled cron/rate tasks exist to automatically transition expired blood requests (`required_by < NOW()`) to `EXPIRED` or unresponded matches to `NO_RESPONSE` using the `Asia/Karachi` timezone.

### 2.7 Privacy Control & Audit Logging (CEP §5, §14, §19)
- **Implemented:**
  - Audit logging system in `AuditLog.java`, `AuditLogRepository.java`, and `AdminAuditLogService.java`.
  - Donor phone masking helper present in UI templates.
- **Gaps & Deficiencies:**
  - Explicit audit log recording when a hospital clicks to reveal/view donor contact details upon acceptance is not consistently triggered in a dedicated reveal endpoint.

### 2.8 Database Artifacts (CEP §7, §20)
- **Implemented:**
  - JPA entities generate tables automatically via `ddl-auto=update`.
  - Normalized 3NF design across all 14 entities.
- **Gaps & Deficiencies:**
  - **Missing SQL Script Files:** The repository lacks the required `sql/` directory containing:
    1. `schema.sql` (DDL with constraints, indexes, foreign keys, ON DELETE rules).
    2. `seed.sql` (DML with at least 30 donors, 5 hospitals, 20 blood requests).
    3. `views.sql` (At least one SQL VIEW such as `v_eligible_donors`).
    4. `triggers.sql` (At least one SQL TRIGGER such as updating `donor.last_donation_date`).
    5. `reports.sql` (Complex multi-table JOINs and GROUP BY aggregate analytical queries).

---

## 3. Summary of Codebase Strengths

1. **Robust Modular Monolith Architecture:** Clear separation of concerns with distinct layers (Controllers -> Services -> Repositories -> Entities).
2. **Comprehensive Test Suite:** 363 tests verifying web security, service operations, and workflow integration with zero failures.
3. **Enterprise UI/UX Design System:** Consistent Red and White theme (`--dn-red: #b5122b`), accessible typography, and responsive two-column layouts.
4. **Strong Security Foundation:** BCrypt hashing, strict role checks, session timeout controls, and CSRF protection across all forms.

---

## 4. Next Phase Action Items
- Proceed to implement the missing CEP specifications incrementally according to the Phase-by-Phase Implementation Plan.
