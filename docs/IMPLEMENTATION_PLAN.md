# DonorNexa — Master Implementation & Roadmap Plan

**Course:** Web Engineering — Complex Engineering Problem (CEP)  
**System Name:** DonorNexa — Smart Emergency Blood-Donor Coordination Portal  
**Document Code:** CEP-PLAN-001  
**Target Completion:** University CEP Demonstration & Viva Readiness

---

## 1. Architectural Strategy & Guiding Principles

1. **Non-Destructive Enhancement:**
   - Preserve all existing 157 Java classes, 63 Thymeleaf templates, and 363 automated tests.
   - Every addition must be backwards-compatible and build cleanly under Maven.
2. **Strict Adherence to CEP 7-Page Specification:**
   - Implement all missing features identified during Phase 0 inspection.
   - Maintain the approved Red and White branding, Java 21, and Spring Boot architecture.
3. **Viva-Ready Code & Documentation:**
   - Write clean, beginner-friendly code with descriptive JavaDocs.
   - Deliver comprehensive markdown documentation for all 11 modules and the master `VIVA_CODE_INDEX.md`.

---

## 2. Phase-by-Phase Execution Roadmap

```mermaid
flowchart TD
    P0["Phase 0: Inspection & Analysis (Complete)"] --> P1["Phase 1: Architecture, Package Organization & DB Schema"]
    P1 --> P2["Phase 2: Public Live Metrics & Emergency Countdown Board"]
    P2 --> P3["Phase 3: File Uploads & Profile Enhancements"]
    P3 --> P4["Phase 4: Concurrency Safety, Anti-Misuse & Auto-Expiry"]
    P4 --> P5["Phase 5: Gamification Badges & Privacy Reveal Audit"]
    P5 --> P6["Phase 6: Standalone MySQL Scripts (Views, Triggers, Seed)"]
    P6 --> P7["Phase 7: Comprehensive Viva Documentation & Cheat-Sheets"]
    P7 --> P8["Phase 8: Final Verification & Test Suite Execution"]
```

---

## 3. Detailed Work Breakdown by Phase

### Phase 1: Architecture, Package Organization & Database Entities
- **Scope:** Cleanly maintain the modular monolithic architecture.
- **Actions:**
  - Add optional `photo` column (VARCHAR(255)) to `Donor` entity.
  - Add `licence_file` (VARCHAR(255)) and `trust_score` (INT DEFAULT 100) to `Hospital` entity.
  - Ensure entity mappings use non-breaking defaults so all existing test records and fixtures remain completely valid.
- **Verification:** Run `mvn test-compile` to verify zero compilation errors.

### Phase 2: Public Guest Subsystem — Live Stats & Emergency Board
- **Scope:** Complete CEP §4.1 requirements.
- **Actions:**
  - Create `PublicMetricsController` (`/api/public/stats` and `/api/public/emergencies`).
  - Implement dynamic Fetch API JavaScript on `templates/public/home.html`.
  - Add the **Public Active Emergencies Board**:
    - Displays Blood Group, City, Urgency (`CRITICAL`, `URGENT`, `NORMAL`), and Real-time JS Countdown Timer.
    - Zero exposure of patient names or contact details.
- **Verification:** Unit test `PublicMetricsControllerTest` and visual check on `http://localhost:8080/`.

### Phase 3: Multipart File Uploads (Photo & Licence Document)
- **Scope:** Complete CEP §4.2 and §4.3 file handling.
- **Actions:**
  - Configure Spring Multipart upload limits (5MB per file) and local upload storage directory.
  - Create `FileUploadService` to validate file extension, MIME type (`image/jpeg`, `image/png`, `application/pdf`), and generate secure UUID filenames.
  - Integrate photo upload in Donor registration and profile edit.
  - Integrate PDF licence upload in Hospital registration.
- **Verification:** Add tests validating file extension checks, size limits, and MIME sniffing.

### Phase 4: Concurrency Safety, Anti-Misuse & Scheduled Auto-Expiry
- **Scope:** Complete CEP §5, §12, §13, §15.
- **Actions:**
  - **Concurrency Protection:** In `DonorMatchingService.respondToMatch`, acquire a pessimistic write lock on `BloodRequest` (`@Lock(LockModeType.PESSIMISTIC_WRITE)`) to atomically verify that allocated units do not exceed `unitsNeeded`.
  - **Anti-Misuse Rule 1:** In `HospitalBloodRequestService.createRequest`, enforce that a hospital cannot maintain more than 3 simultaneous open `CRITICAL` requests.
  - **Anti-Misuse Rule 2:** Decrement hospital `trustScore` when a hospital repeatedly cancels requests.
  - **Auto-Expiry Task:** Enable `@EnableScheduling` and create `BloodRequestAutoExpiryScheduler`:
    - Runs periodically in `Asia/Karachi` timezone.
    - Transitions requests past `required_by` to `EXPIRED`.
    - Marks unresponded matches as `NO_RESPONSE`.
- **Verification:** Add concurrency simulation tests and scheduler integration tests.

### Phase 5: Gamification Badges & Privacy Reveal Audit
- **Scope:** Complete CEP §4.2, §6, §14.
- **Actions:**
  - Create `DonationBadgeService` to calculate earned badges:
    - *Bronze Lifesaver* (1st verified donation)
    - *Silver Guardian* (5th verified donation)
    - *Gold Hero* (10th verified donation)
  - Render badges on the donor dashboard and public/private profile views.
  - Add dedicated endpoint for hospitals to unmask donor phone numbers upon acceptance, logging an explicit `AUDIT_ACTION_REVEAL_CONTACT` in `audit_logs`.
- **Verification:** Verify badge awards and inspect generated audit log entries.

### Phase 6: Standalone MySQL Database Scripts (`sql/`)
- **Scope:** Complete CEP §7 & §20 database requirements.
- **Actions:**
  - Create `sql/schema.sql`: 3NF schema with foreign keys, ON DELETE actions, unique constraints, and indexes.
  - Create `sql/seed.sql`: Realistic seed data with 30+ donors, 5+ hospitals, and 20+ blood requests across Pakistan cities.
  - Create `sql/views.sql`: MySQL VIEW `v_eligible_donors` evaluating 90-day cooldown and active status.
  - Create `sql/triggers.sql`: MySQL TRIGGER updating `donor.last_donation_date` after an approved donation insert.
  - Create `sql/reports.sql`: 5 meaningful multi-table analytical JOIN and GROUP BY queries.
- **Verification:** Execute SQL scripts against test database and verify syntax.

### Phase 7: Viva Documentation Suite & Master Code Index
- **Scope:** University CEP defense preparation.
- **Actions:**
  - Generate the master cheat-sheet: `VIVA_CODE_INDEX.md`.
  - Generate module-by-module markdown documentation:
    - `docs/01-project-overview.md`
    - `docs/02-auth-module.md`
    - `docs/03-donor-module.md`
    - `docs/04-hospital-module.md`
    - `docs/05-blood-request-module.md`
    - `docs/06-matching-module.md`
    - `docs/07-donation-module.md`
    - `docs/08-notification-module.md`
    - `docs/09-admin-module.md`
    - `docs/10-database-relationships.md` (with Mermaid ER diagram)
    - `docs/11-complete-application-flow.md`
    - `docs/MANDATORY_CONCEPT_COVERAGE.md`
    - `docs/VIVA_QUESTIONS.md`
- **Verification:** Cross-check all line numbers and class paths against actual code.

### Phase 8: Final Verification & Test Execution
- **Scope:** End-to-end quality assurance.
- **Actions:**
  - Run full Maven build (`mvn clean test`).
  - Verify all 363+ tests pass with 0 failures and 0 errors.
  - Confirm application starts and serves all endpoints cleanly.
