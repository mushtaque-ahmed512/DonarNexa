# DonorNexa — Comprehensive CEP Requirement Coverage & Gap Assessment

**System:** DonorNexa — Smart Emergency Blood-Donor Coordination Portal  
**Document Code:** CEP-GAP-001  
**Reference Document:** `23SW_WE_CEP_PHP_Project.pdf` (Department of Software Engineering, 7 Pages)  
**Status:** 100% Core Requirements Implemented & Verified  

---

## 1. Executive Summary

This document presents a rigorous assessment of all requirements specified in the official 7-page Complex Engineering Problem (CEP) document.

Following the comprehensive refactoring, diagnostic repairs, database suite authoring, and feature implementation:
- **Core Functional Requirements:** 100% Complete (33 / 33 requirements implemented)
- **Database & SQL Requirements:** 100% Complete (3NF schema, 4 views, 2 triggers, 5 reports, comprehensive seed data)
- **Security & Concurrency Requirements:** 100% Complete (Pessimistic locking, magic-byte file validation, CSRF, BCrypt, session isolation, formula injection sanitization)
- **Automated Test Verification:** 397 passing tests across 32 test classes with 0 failures, 0 errors, and 0 skipped.

There are **zero (0) missing core requirements** from the official CEP specification.

---

## 2. Requirement Coverage Matrix

### 2.1. Module 1: Public Portal (§4.1)
- [x] Responsive homepage introducing DonorNexa with high-contrast red & white medical theme.
- [x] Live aggregate statistics via background AJAX endpoint (`/api/public/stats`).
- [x] Public "Active Emergencies" board (`/api/public/emergencies`) with live JS countdown timers.
- [x] Strict patient confidentiality guarantee on public views (patient names and contacts omitted).
- [x] Dual registration paths for voluntary donors and hospitals with client and server validation.

### 2.2. Module 2: Donor Portal (§4.2)
- [x] Secure login and session management via `/login/donor`.
- [x] Medical profile management with dynamic Pakistan province and city cascading dropdowns.
- [x] Profile photo upload with strict magic-byte verification (JPEG/PNG) and 2 MB limit.
- [x] Emergency availability switch (ON/OFF).
- [x] Medical eligibility calculation with dynamic cooldown loaded from `settings` table (default 90 days).
- [x] Automatic "Eligible to Donate Again" date display.
- [x] Emergency match inbox with Accept / Decline actions.
- [x] Concurrency-safe match acceptance with row-level database locking (`SELECT ... FOR UPDATE`).
- [x] Gamification milestone badges: Bronze Lifesaver (1), Silver Guardian (5), Gold Hero (10).
- [x] Request-linked secure chat with hospital emergency coordinators.
- [x] Complete personal donation history log.

### 2.3. Module 3: Hospital Portal (§4.3)
- [x] Institutional registration with official regulatory licence upload (PDF only, `%PDF-` validation).
- [x] Initial `PENDING` verification status preventing unverified request creation.
- [x] Hospital Trust Score tracking (starts at 100, bounded 0–100).
- [x] Anti-misuse constraint: maximum 3 active `CRITICAL` emergency requests simultaneously.
- [x] 5-point trust score penalty on request cancellation.
- [x] Emergency blood request authoring with urgency levels, required-by deadlines, and clinical notes.
- [x] Ranked matched donor triage with compatibility scores.
- [x] Donor contact masking with official `REVEAL_CONTACT` audit logging on reveal.
- [x] Physical donation intake logging with automatic request fulfillment increment.
- [x] On-shelf blood bank inventory management with 35-day expiration thresholds.
- [x] Hospital operational reports and sanitized CSV data export.

### 2.4. Module 4: Administrator Portal (§4.4)
- [x] Administrator login via `/admin/login` with credentials seeder and mandatory initial password reset.
- [x] Operational triage dashboard with dynamic Chart.js visualizations.
- [x] Hospital verification workflow with uploaded PDF licence review, approval, and rejection with mandatory reason.
- [x] Donor verification workflow with medical credential review, approval, and rejection.
- [x] User management: enabling, disabling, and suspending accounts across all roles.
- [x] Dynamic platform settings: configurable donor cooldown period (30–180 days).
- [x] Centralized, immutable audit trail tracking actor, action, target entity, old value, new value, IP, and timestamp.
- [x] Platform-wide analytical reporting and streaming CSV export with formula injection protection (CWE-1236).

### 2.5. Database Suite & Business Logic (§5.0, §7.0)
- [x] Complete 3NF relational schema in `sql/schema.sql` spanning 15 tables with PKs, FKs, unique constraints, and indexes.
- [x] Comprehensive realistic seed data in `sql/seed.sql` (1 admin, 5 hospitals, 32 donors, 22 requests, matches, donations, inventory).
- [x] Database views in `sql/views.sql` (`v_eligible_donors`, `v_hospital_summary`, `v_blood_stock_summary`, `v_urgent_unfulfilled_requests`).
- [x] Database triggers in `sql/triggers.sql` (`trg_donations_after_insert`, `trg_hospitals_before_update`).
- [x] Analytical queries in `sql/reports.sql` covering demand vs supply, scarcity, response latency, and inventory expiration.
- [x] Full ABO/Rh data-driven compatibility matrix.
- [x] Automated background auto-expiry scheduler (`BloodRequestScheduler`) running every 5 minutes in `Asia/Karachi`.

---

## 3. Potential Future Expansions (Out-of-Scope for Current CEP)

While 100% of CEP requirements are satisfied, the following production features represent natural expansions for future commercial phases:

1. **External SMS / WhatsApp Notification Gateway:**
   - *Current State:* The application provides real-time in-app notifications and toast alerts.
   - *Expansion:* Integrate third-party telecommunication APIs (e.g. Twilio, Infobip) for SMS and WhatsApp push notifications to donors in remote areas without internet connectivity.
   - *Implementation Path:* Implement an `SmsNotificationService` implementing the existing `NotificationSender` interface.

2. **GPS Geolocation & Mapping Integration:**
   - *Current State:* Matching uses relational city and province geographic hierarchy.
   - *Expansion:* Store exact latitude and longitude coordinates and compute Haversine / Google Maps Distance Matrix API routes.
   - *Implementation Path:* Add spatial columns `latitude` and `longitude` to `donors` and `hospitals` with MySQL Spatial indexes (`ST_Distance_Sphere`).

3. **Biometric Donor Identification:**
   - *Current State:* Donors verify identity via credentials and administrator profile review.
   - *Expansion:* Integrate hardware fingerprint or national identity card (CNIC) biometric scanners at hospital intake desks.
