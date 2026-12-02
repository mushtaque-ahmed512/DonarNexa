# DonorNexa — Requirement Traceability Matrix (RTM)

**Course:** Web Engineering — Complex Engineering Problem (CEP)  
**System Name:** DonorNexa — Smart Emergency Blood-Donor Coordination Portal  
**Document Code:** CEP-RTM-001  
**Inspection & Baseline Date:** November 2026

---

## 1. Traceability Overview

This matrix traces every functional requirement from the official 7-page CEP specification (`23SW_WE_CEP_PHP_Project.pdf`) to its implementing architectural layer, Java classes, templates, and current status in the DonorNexa codebase.

Status Legends:
- **VERIFIED:** Implemented, covered by automated tests, and functioning correctly.
- **PARTIAL:** Core logic exists but requires specific enhancements to meet 100% of the CEP specification.
- **PLANNED:** Identified during Phase 0 inspection and scheduled for implementation in the next phases.

---

## 2. Requirement Traceability Matrix

| Req ID | Requirement Description | Architecture / Layer | Java Classes & Artifacts | Frontend Templates / Assets | Status | Action Planned |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **FR-PUB-01** | Landing page with platform overview | Controller / View | `HomeController` | `templates/public/home.html` | **VERIFIED** | None. Complete. |
| **FR-PUB-02** | Live platform counters via AJAX | API Controller / Service | `PublicMetricsController`, `BloodRequestService`, `DonorService` | `home.html`, Fetch API JS | **PLANNED** | Implement `/api/public/stats` endpoint and live JS fetch. |
| **FR-PUB-03** | Public Emergency Board with countdown timer | API Controller / DTO | `PublicEmergencyController`, `PublicEmergencyDTO` | `home.html`, countdown JS widget | **PLANNED** | Implement `/api/public/emergencies` and public live board. |
| **FR-PUB-04** | Dual registration routes with validation | Controller / DTO | `AuthController`, `DonorRegistrationRequest`, `HospitalRegistrationRequest` | `templates/auth/donor-register.html`, `hospital-register.html` | **VERIFIED** | Add multipart file upload for photo and licence PDF. |
| **FR-AUTH-01** | Role-Based Access Control (3 roles) | Security Config | `SecurityConfig`, `RoleBasedSuccessHandler` | Common header & role guards | **VERIFIED** | 100% enforced across all routes. |
| **FR-AUTH-02** | BCrypt password encryption | Security Config / Service | `SecurityConfig`, `AuthService` | Login forms | **VERIFIED** | Verified with cost factor 10. |
| **FR-AUTH-03** | Session timeout & cookie security | Config / Properties | `application.properties`, `SecurityConfig` | N/A | **VERIFIED** | 30m inactivity timeout, HttpOnly, Lax cookies. |
| **FR-AUTH-04** | CSRF Protection | Security Config | Spring Security CSRF token | Hidden form inputs, Fetch CSRF headers | **VERIFIED** | Protected across all POST endpoints. |
| **FR-DNR-01** | Donor profile management | Controller / Service | `DonorController`, `DonorProfileService`, `Donor` | `templates/donor/profile.html`, `edit-profile.html` | **VERIFIED** | Complete demographic tracking. |
| **FR-DNR-02** | Donor profile photo upload (JPG/PNG, max 2MB) | Entity / Controller / Service | `Donor.photo`, `FileUploadService`, `DonorProfileController` | `templates/donor/profile.html`, `edit-profile.html` | **PLANNED** | Add `photo` column, upload handler, and MIME validation. |
| **FR-DNR-03** | Availability toggle (ON / OFF) | Controller / Service | `DonorController`, `DonorService` | `templates/donor/availability.html` | **VERIFIED** | One-click AJAX and form toggle verified. |
| **FR-DNR-04** | 90-day cooldown & eligible-again date | Service / Entity | `DonorEligibilityService`, `Donor` | `templates/donor/dashboard.html` | **VERIFIED** | Configurable via Admin settings. |
| **FR-DNR-05** | Match reception & notification | Controller / Service | `DonorMatchController`, `DonorMatchingService` | `templates/donor/matches.html` | **VERIFIED** | Match cards and score indicators working. |
| **FR-DNR-06** | Accept / Decline with optional reason | Controller / Service | `DonorMatchController`, `DonorMatchingService` | `templates/donor/matches.html` | **VERIFIED** | Response tracking and notes implemented. |
| **FR-DNR-07** | Donation badges (1st, 5th, 10th) | Entity / Service | `BadgeService`, `DonationRepository` | `templates/donor/profile.html`, dashboard | **PLANNED** | Implement milestone badge computation and visual chips. |
| **FR-HSP-01** | Hospital registration & licence PDF | Entity / Service | `Hospital.licenceFile`, `HospitalRegistrationRequest` | `templates/auth/hospital-register.html` | **PLANNED** | Add licence file upload field and validation. |
| **FR-HSP-02** | Institutional verification workflow | Controller / Service | `AdminHospitalController`, `HospitalVerificationService` | `templates/admin/verification.html` | **VERIFIED** | Pending, Verified, and Rejected states complete. |
| **FR-HSP-03** | Emergency blood request creation | Controller / Service | `HospitalBloodRequestController`, `BloodRequestService` | `templates/hospital/create-blood-request.html` | **VERIFIED** | Complete clinical field set. |
| **FR-HSP-04** | Contact privacy & unmasking on accept | Controller / Service / Entity | `HospitalMatchCoordinationController`, `AuditLog` | `templates/hospital/matches.html` | **PARTIAL** | UI masking works; add explicit contact reveal audit log. |
| **FR-HSP-05** | Donation confirmation & inventory update | Controller / Service | `HospitalDonationService`, `HospitalInventoryService` | `templates/hospital/record-donation.html` | **VERIFIED** | Atomic transaction increments inventory stock. |
| **FR-ENG-01** | Full ABO/Rh Compatibility Engine | Service | `BloodCompatibilityService` | Matched requests badge | **VERIFIED** | Data-driven matrix covering all 8 blood groups. |
| **FR-ENG-02** | Donor Eligibility Rule Engine | Service | `DonorEligibilityService` | Profile status badge | **VERIFIED** | Checks age, weight, active account, and cooldown. |
| **FR-ENG-03** | Weighted Matching & Ranking Algorithm | Service / DTO | `DonorMatchingService`, `DonorMatchDTO` | Match ranking table | **VERIFIED** | Exact group, city, freshness, and response weights. |
| **FR-ENG-04** | Pessimistic locking / Concurrency safety | Repository / Service | `BloodRequestRepository`, `DonorMatchingService` | Response action | **PLANNED** | Add `@Lock(LockModeType.PESSIMISTIC_WRITE)` on request acceptance. |
| **FR-ENG-05** | Scheduled Auto-Expiry (Asia/Karachi) | Config / Scheduled Task | `AutoExpiryScheduler`, `BloodRequestService` | UI status tag | **PLANNED** | Add `@EnableScheduling` and auto-expiry cron job. |
| **FR-ENG-06** | Anti-Misuse: 3 Critical limit & Trust Score | Service / Entity | `Hospital.trustScore`, `HospitalBloodRequestService` | Hospital dashboard | **PLANNED** | Add `trustScore` and enforce max 3 open critical requests. |
| **FR-ENG-07** | Comprehensive Audit Trail | Service / Entity | `AuditLog`, `AuditLogRepository`, `AdminAuditLogService` | `templates/admin/audit-logs.html` | **VERIFIED** | Immutable audit tracking for state changes. |
| **FR-DB-01** | Normalized 3NF Database & SQL Scripts | Database Artifacts | `sql/schema.sql`, `seed.sql`, `views.sql`, `triggers.sql` | MySQL 8.0 DDL/DML | **PLANNED** | Generate full standalone SQL script suite. |
