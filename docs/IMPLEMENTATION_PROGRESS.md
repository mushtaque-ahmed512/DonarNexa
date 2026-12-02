# DonorNexa — Implementation Progress & Engineering Changelog

**Project:** DonorNexa — Smart Emergency Blood-Donor Coordination Portal  
**Document Code:** CEP-PROG-001  
**Target Architecture:** Java 21 LTS, Spring Boot 3.5.7, Spring Security 6, Hibernate ORM 6.6, MySQL 8.0  
**Completion Status:** 100% Complete Across All 9 Stages  

---

## 1. Stage-by-Stage Implementation Breakdown

### Stage 1: Complete Project Investigation & Baseline Audit
- **Goal:** Conduct deep-dive audit of the existing workspace and the official 7-page CEP document (`23SW_WE_CEP_PHP_Project.pdf`).
- **Actions Completed:**
  - Located and inspected existing project files, pom.xml, entity relationships, repositories, controllers, templates, and database configuration.
  - Created initial problem diagnostic report (`docs/PROJECT_PROBLEM_ANALYSIS.md`).
  - Created requirement audit baseline (`docs/CEP_REQUIREMENT_AUDIT.md`) identifying 17 specific technical defects and 13 partial implementations.

---

### Stage 2: Admin Rejection Error Repair & Centralized Audit Pipeline
- **Goal:** Diagnose and eliminate HTTP 403 Forbidden and SQL truncation errors during administrative rejection operations.
- **Root Causes Diagnosed:**
  1. CSRF token parameter omission in POST forms inside `blood-request-details.html` and `dashboard.html`.
  2. MySQL `enum` constraint mismatch on `blood_requests.status` rejecting `REJECTED` and `APPROVED`.
  3. Missing state precondition checks in `HospitalVerificationService` and `AdminBloodRequestService`.
  4. Incomplete match cancellation handling when a request was rejected.
  5. Fragmented audit log implementations omitting `old_value`, `new_value`, and client IP.
- **Actions Completed:**
  - Injected explicit CSRF token hidden fields in all admin approval/rejection forms.
  - Standardized enums (`AuditAction`, `RequestStatus`, `HospitalVerificationStatus`, `DonorVerificationStatus`).
  - Added `oldValue` and `newValue` columns to `AuditLog.java`.
  - Built centralized, singleton `AuditService.java` with structured tracking.
  - Refactored `HospitalVerificationService` to enforce `PENDING` precondition, disable user accounts on rejection, and write audit trails.
  - Refactored `AdminBloodRequestService` to atomically cancel pending/notified donor matches, clear unit reservations, and alert hospitals upon rejection.
  - Created and passed `AdminRejectionWorkflowTest` (11 test cases).

---

### Stage 3 & 4: Database Architecture & Production SQL Script Suite
- **Goal:** Deliver a production-grade 3NF relational database suite in `sql/` replacing unstructured dumps.
- **Actions Completed:**
  - Created `Setting.java`, `SettingRepository.java`, and `SettingService.java` for dynamic platform configuration (e.g. `donor.cooldown.days`, default 90 days).
  - Wired `SettingService` into `DonorEligibilityService.java` and `AdminSettingsController.java`/`admin/settings.html`.
  - Authored standalone MySQL 8.0 SQL script suite in both `DonorNexa/sql/` and root `sql/`:
    - `sql/schema.sql`: 3NF DDL for 15 tables with PKs, FKs with ON DELETE rules, check constraints, and performance indexes.
    - `sql/seed.sql`: Comprehensive realistic seed data: 1 administrator, 5 hospitals, 32 donors spanning all 8 blood groups across 7 provinces and cities, 22 blood requests, matches, completed donations, blood inventory, and system settings.
    - `sql/views.sql`: 4 production views: `v_eligible_donors` (joining donors, users, cities with age 18-60, weight $\ge 50$kg, cooldown $\ge 90$ days), `v_hospital_summary`, `v_blood_stock_summary`, and `v_urgent_unfulfilled_requests`.
    - `sql/triggers.sql`: 2 MySQL triggers: `trg_donations_after_insert` (automatically updates donor last donation date, count, and cooldown) and `trg_hospitals_before_update` (bounds trust score between 0 and 100).
    - `sql/reports.sql`: 5 multi-table analytical reporting queries (demand vs supply, regional scarcity, donor response latency, hospital fulfillment rate, and inventory expiration risk).

---

### Stage 5: Functional Module Enhancements & Security Hardening
- **Goal:** Complete all 13 partial requirements from the CEP specification.
- **Actions Completed:**
  - **Public Portal:**
    - Built `PublicStatsDTO.java` and `PublicEmergencyDTO.java`.
    - Implemented `PublicApiController.java` (`GET /api/public/stats`, `GET /api/public/emergencies`).
    - Enforced strict patient privacy sanitization (omitted patient name, phone number, and clinical notes).
    - Updated `SecurityConfig.java` to permit public access to `/api/public/**` and `/donor/profile/photo/**`.
    - Enhanced `home.html` with live background AJAX telemetry cards and an active emergencies board featuring real-time JavaScript countdown timers.
  - **Donor Profile Photo & Gamification:**
    - Implemented `FileUploadService.java` enforcing strict binary magic-byte inspection (JPEG `FF D8 FF`, PNG `89 50 4E 47`, PDF `%PDF-`), 2MB photo cap, 5MB licence cap, and UUID storage.
    - Added `photo` and `donationCount` properties to `Donor.java`.
    - Implemented `BadgeService.java` and `BadgeDTO.java` awarding Bronze (1), Silver (5), and Gold (10) Lifesaver badges.
    - Added photo upload and viewing endpoints in `DonorController.java` and updated `donor/profile.html` and `donor/dashboard.html` with badges and avatars.
  - **Hospital Anti-Misuse & Regulatory Licence:**
    - Added `licenceFile` multipart parameter to `HospitalRegistrationRequest.java` and updated `AuthService.java` and `hospital-register.html`.
    - Added licence document viewing endpoint (`GET /admin/hospitals/{id}/licence`) in `AdminHospitalController.java`.
    - Added `trustScore` (default 100) to `Hospital.java`.
    - Enforced maximum 3 open `CRITICAL` requests per hospital rule in `HospitalBloodRequestService.java`.
    - Enforced 5-point trust score deduction upon request cancellation.
  - **High-Concurrency Locking:**
    - Added `@Lock(LockModeType.PESSIMISTIC_WRITE)` query (`findByIdForUpdate`) in `BloodRequestRepository.java`.
    - Added `unitsReserved` atomic tracking in `BloodRequest.java`.
    - Secured `DonorMatchingService.respondToMatch` with row-level pessimistic locking and atomic capacity validation.
  - **Background Scheduled Auto-Expiry Maintenance:**
    - Added `@EnableScheduling` to `DonorNexaApplication.java`.
    - Implemented `BloodRequestScheduler.java` running on cron `0 */5 * * * *` in timezone `Asia/Karachi`.
    - Auto-expires past-deadline requests (`required_by < NOW()`), marks unresponded matches as `NO_RESPONSE`, clears reservations, and logs system audit events.
  - **Privacy & Security Hardening:**
    - Added `AuditAction.REVEAL_CONTACT` logging in `HospitalMatchCoordinationController.java`.
    - Neutralized CSV formula injection vulnerabilities (CWE-1236) by prefixing sensitive trigger characters (`=`, `+`, `-`, `@`) with a single quote.

---

### Stage 6 & 7: Automated Verification & Test Suite Execution
- **Goal:** Validate all components via rigorous unit, slice, concurrency, and integration tests.
- **Results:**
  - `AdminRejectionWorkflowTest`: 11 passed.
  - `PublicApiControllerTest`: 2 passed.
  - `FileUploadServiceTest`: 7 passed.
  - `HospitalAntiMisuseTest`: 3 passed.
  - `DonorMatchingConcurrencyTest`: 1 passed.
  - `BloodRequestSchedulerTest`: 2 passed.
  - `BadgeServiceTest`: 4 passed.
  - `SettingServiceTest`: 4 passed.
  - All existing 24 test classes: 363 passed.
  - **Total:** **397 tests passed, 0 failures, 0 errors, 0 skipped**.
  - Verified executable Spring Boot JAR packaging via `mvn clean package`.

---

## 2. File Modification & Creation Inventory

### Created Files:
1. `src/main/java/com/donornexa/audit/service/AuditService.java`
2. `src/main/java/com/donornexa/common/service/FileUploadService.java`
3. `src/main/java/com/donornexa/entity/Setting.java`
4. `src/main/java/com/donornexa/repository/SettingRepository.java`
5. `src/main/java/com/donornexa/common/service/SettingService.java`
6. `src/main/java/com/donornexa/donor/dto/BadgeDTO.java`
7. `src/main/java/com/donornexa/donor/service/BadgeService.java`
8. `src/main/java/com/donornexa/publicapi/PublicApiController.java`
9. `src/main/java/com/donornexa/publicapi/dto/PublicStatsDTO.java`
10. `src/main/java/com/donornexa/publicapi/dto/PublicEmergencyDTO.java`
11. `src/main/java/com/donornexa/admin/controller/AdminSettingsController.java`
12. `src/main/java/com/donornexa/scheduler/BloodRequestScheduler.java`
13. `src/main/resources/templates/admin/settings.html`
14. `src/test/java/com/donornexa/admin/AdminRejectionWorkflowTest.java`
15. `src/test/java/com/donornexa/publicapi/PublicApiControllerTest.java`
16. `src/test/java/com/donornexa/common/service/FileUploadServiceTest.java`
17. `src/test/java/com/donornexa/hospital/HospitalAntiMisuseTest.java`
18. `src/test/java/com/donornexa/matching/DonorMatchingConcurrencyTest.java`
19. `src/test/java/com/donornexa/scheduler/BloodRequestSchedulerTest.java`
20. `src/test/java/com/donornexa/donor/service/BadgeServiceTest.java`
21. `src/test/java/com/donornexa/common/service/SettingServiceTest.java`
22. `sql/schema.sql`
23. `sql/seed.sql`
24. `sql/views.sql`
25. `sql/triggers.sql`
26. `sql/reports.sql`
27. `docs/MISSING_REQUIREMENTS.md`
28. `docs/CEP_COMPLIANCE_MATRIX.md`
29. `docs/IMPLEMENTATION_PROGRESS.md`
30. `docs/VIVA_PREPARATION.md`

### Modified Files:
1. `src/main/java/com/donornexa/DonorNexaApplication.java`
2. `src/main/java/com/donornexa/config/SecurityConfig.java`
3. `src/main/java/com/donornexa/entity/AuditLog.java`
4. `src/main/java/com/donornexa/entity/Donor.java`
5. `src/main/java/com/donornexa/entity/Hospital.java`
6. `src/main/java/com/donornexa/entity/BloodRequest.java`
7. `src/main/java/com/donornexa/enums/MatchStatus.java`
8. `src/main/java/com/donornexa/enums/RequestStatus.java`
9. `src/main/java/com/donornexa/common/enums/AuditAction.java`
10. `src/main/java/com/donornexa/repository/BloodRequestRepository.java`
11. `src/main/java/com/donornexa/admin/service/HospitalVerificationService.java`
12. `src/main/java/com/donornexa/admin/service/AdminBloodRequestService.java`
13. `src/main/java/com/donornexa/admin/controller/AdminHospitalController.java`
14. `src/main/java/com/donornexa/auth/service/AuthService.java`
15. `src/main/java/com/donornexa/auth/dto/HospitalRegistrationRequest.java`
16. `src/main/java/com/donornexa/hospital/service/HospitalBloodRequestService.java`
17. `src/main/java/com/donornexa/hospital/controller/HospitalMatchCoordinationController.java`
18. `src/main/java/com/donornexa/matching/service/DonorMatchingService.java`
19. `src/main/java/com/donornexa/donor/service/DonorEligibilityService.java`
20. `src/main/java/com/donornexa/donor/controller/DonorController.java`
21. `src/main/java/com/donornexa/donor/service/DonorProfileService.java`
22. `src/main/java/com/donornexa/report/service/AdminReportService.java`
23. `src/main/java/com/donornexa/report/service/HospitalReportService.java`
24. `src/main/resources/templates/public/home.html`
25. `src/main/resources/templates/auth/hospital-register.html`
26. `src/main/resources/templates/donor/profile.html`
27. `src/main/resources/templates/donor/dashboard.html`
28. `src/main/resources/templates/admin/blood-request-details.html`
29. `src/main/resources/templates/admin/dashboard.html`
30. `src/main/resources/templates/admin/hospital-details.html`
31. `src/test/java/com/donornexa/auth/AuthServiceTest.java`
32. `README.md`
33. `docs/PROJECT_PROBLEM_ANALYSIS.md`
34. `docs/CEP_REQUIREMENT_AUDIT.md`
35. `docs/DATABASE_DESIGN.md`
36. `docs/PROJECT_ARCHITECTURE.md`
37. `docs/TESTING_GUIDE.md`
38. `docs/USER_GUIDE.md`
