# DonorNexa — Comprehensive Requirement Analysis Document

**Course:** Web Engineering — Complex Engineering Problem (CEP)  
**System Name:** DonorNexa — Smart Emergency Blood-Donor Coordination Portal  
**Document Code:** CEP-REQ-001  
**Reference Document:** `23SW_WE_CEP_PHP_Project.pdf` (7 Pages)  
**Target Stack:** Java 21, Spring Boot 3.5.7, Spring Security 6, Spring Data JPA, Hibernate 6.6, MySQL 8, Thymeleaf, Bootstrap 5.3.8

---

## 1. Problem Statement & CEP Objective

Every year across Pakistan, patients in critical medical situations suffer or lose their lives because blood of the required group cannot be arranged in time. Current practices depend heavily on unverified social media posts, WhatsApp broadcasts, and manual telephone calls. This creates significant problems:
1. **Donor Fatigue:** The same altruistic donors are contacted repeatedly.
2. **Medical Ineligibility:** Ineligible donors are contacted due to lack of medical cooldown tracking.
3. **Privacy Vulnerability:** Personal phone numbers and sensitive patient details are leaked publicly.
4. **Coordination Chaos:** Multiple donors arrive for one patient while another patient in the same ward waits without blood.

**The DonorNexa Mission:**  
Build a secure, role-based, database-driven emergency web portal connecting verified healthcare facilities with eligible voluntary blood donors in real time. The platform must balance emergency speed with institutional verification, donor privacy with clinical urgency, and fairness in volunteer mobilization.

---

## 2. Technology Mapping: PHP / PDO Specification to Java / Spring Boot

The official university specification describes a reference implementation using PHP, PDO, and Apache. Because DonorNexa is implemented in an enterprise Java 21 / Spring Boot ecosystem, the table below documents the strict conceptual equivalence:

| PHP / PDO Specification (PDF) | Java 21 / Spring Boot Equivalent | Implementation in DonorNexa |
| :--- | :--- | :--- |
| `$_POST`, `$_GET`, `$_FILES` | Spring `@RequestParam`, `@ModelAttribute`, `MultipartFile` | `AuthController`, `HospitalBloodRequestController`, DTO bindings |
| PDO Prepared Statements (`PDO::prepare`) | Spring Data JPA Repositories & JPQL parameterized queries | `BloodRequestRepository`, `DonorRepository`, `UserRepository` |
| PDO Transactions (`beginTransaction`, `commit`, `rollback`) | Spring `@Transactional(isolation = ..., rollbackFor = ...)` | Declarative service boundaries in all service classes |
| `SELECT ... FOR UPDATE` | JPA `@Lock(LockModeType.PESSIMISTIC_WRITE)` | Concurrency safety during simultaneous donor acceptance |
| PHP `session_start()`, `$_SESSION` | Spring Security Session Management & `SecurityContextHolder` | Inactivity timeout (30m), session fixation migration, `HttpSession` |
| `password_hash()` & `password_verify()` | Spring Security `BCryptPasswordEncoder` | Cost factor 10 BCrypt hashing in `SecurityConfig` |
| `include` / `require` templating | Thymeleaf layout fragments (`th:replace`, `th:fragment`) | `templates/fragments/header.html`, `templates/fragments/sidebar.html` |
| `date('Y-m-d')`, `strtotime()` | Java 8+ `java.time.LocalDateTime`, `LocalDate`, `Period` | `DonorEligibilityService`, `Asia/Karachi` timezone management |
| `filter_var(..., FILTER_VALIDATE_EMAIL)` | Jakarta Bean Validation (`@Email`, `@Pattern`, `@NotBlank`) | Jakarta validation on all registration and request DTOs |
| `json_encode()` & Fetch API | Spring `@RestController` / `@ResponseBody` JSON endpoints | Public live metrics API, cascading location API, messaging Fetch API |

---

## 3. Detailed Functional Requirements

### 3.1 Public / Guest Subsystem
- **FR-PUB-01 (Landing Page):** Provide a responsive, accessible landing page welcoming guests, donors, and healthcare providers.
- **FR-PUB-02 (Live Platform Counters):** Display real-time figures loaded asynchronously via Fetch/AJAX:
  - Active emergency blood requests count.
  - Registered voluntary donors count.
  - Fulfilled blood units count.
- **FR-PUB-03 (Public Active Emergencies Board):** Present an emergency alert ticker displaying open requests with:
  - Blood group needed (e.g., O-, A+).
  - City of emergency.
  - Urgency level (`CRITICAL`, `URGENT`, `NORMAL`).
  - Active countdown timer until `required_by` deadline.
  - *Strict Privacy Guard:* Never display patient names, hospital wards, or contact numbers publicly.
- **FR-PUB-04 (Public Registration):** Distinct, validated onboarding routes for Donors (`/register/donor`) and Hospitals (`/register/hospital`).

### 3.2 Authentication & Security Subsystem
- **FR-AUTH-01 (RBAC):** Three distinct roles: `ROLE_ADMIN`, `ROLE_HOSPITAL`, `ROLE_DONOR`.
- **FR-AUTH-02 (Password Hashing):** BCrypt password encryption for all credentials.
- **FR-AUTH-03 (Session Security):** 30-minute inactivity timeout, session ID regeneration upon login, `HttpOnly` cookie flags.
- **FR-AUTH-04 (CSRF Defense):** Synchronizer Token Pattern on all mutating HTTP requests (`POST`, `PUT`, `DELETE`).
- **FR-AUTH-05 (Hospital Verification Barrier):** Unverified or rejected hospitals must be blocked from accessing blood request creation or patient coordination.

### 3.3 Donor Subsystem
- **FR-DNR-01 (Profile Management):** Maintain donor demographics (Blood Group, DOB, Weight, City, Phone).
- **FR-DNR-02 (Profile Photo Upload):** Upload JPG/PNG avatar, max 2 MB, verified MIME type, stored with a sanitized unique UUID filename.
- **FR-DNR-03 (Availability Switch):** One-click toggle between Available (`ON`) and Unavailable (`OFF`).
- **FR-DNR-04 (Eligibility Calculation):** Automatic determination of "Eligible Again Date" based on a configurable 90-day cooldown period since the last verified donation.
- **FR-DNR-05 (Matching Inbox):** View requests matched by the matching engine with details, distance tier, and response buttons.
- **FR-DNR-06 (Request Response):** Explicit `ACCEPT` or `DECLINE` (with optional decline rationale).
- **FR-DNR-07 (Donation Badges):** Gamification badges awarded upon reaching milestones:
  - *Bronze Lifesaver:* 1st verified donation.
  - *Silver Guardian:* 5th verified donation.
  - *Gold Hero:* 10th verified donation.

### 3.4 Hospital Subsystem
- **FR-HSP-01 (Institutional Registration):** Register with institution name, official registration number, contact info, and PDF licence document upload.
- **FR-HSP-02 (Verification Lifecycle):** Account remains in `PENDING` state until formally approved by an Administrator.
- **FR-HSP-03 (Emergency Request Creation):** Form to publish blood requirements:
  - Blood Group.
  - Units Needed (1 to 20 units).
  - Urgency: `CRITICAL` (< 6 hours), `URGENT` (< 24 hours), `NORMAL` (< 72 hours).
  - Required-By Date & Time (Pakistan Standard Time).
  - Ward / Room / Clinical Notes.
- **FR-HSP-04 (Matched Donor Inspection):** View ranked matched donors. Contact details remain strictly masked until a donor explicitly accepts.
- **FR-HSP-05 (Intake & Donation Confirmation):** Hospital verifies donor arrival, executes donation, confirms unit receipt, and increments hospital blood bank inventory.

### 3.5 Core Business Logic & Algorithmic Engines
- **FR-ENG-01 (ABO/Rh Blood Compatibility Matrix):** Data-driven bidirectional compatibility mapping covering all 8 human blood groups.
- **FR-ENG-02 (Donor Eligibility Rule):**
  - Age between 18 and 60 years.
  - Body weight $\ge 50$ kg.
  - Availability status = `ON`.
  - Account status = `ACTIVE`.
  - Days since last donation $\ge 90$ days (configurable by Administrator).
- **FR-ENG-03 (Matching & Ranking Scoring):**
  $$\text{Score} = \text{MatchBonus} + \text{CityBonus} + \text{FreshnessBonus} + \text{ResponseFactor}$$
  - Exact Blood Group Bonus: +30 points.
  - Compatible Blood Group: +10 points.
  - Same City Bonus: +40 points.
  - Freshness (Days since last donation, capped at 180 days): $\min(20, \lfloor\text{days} / 9\rfloor)$.
  - Historical Response Rate Factor: $10 \times (\text{Accepted Matches} / \text{Total Invited Matches})$.
- **FR-ENG-04 (Concurrency Safety & Race Condition Prevention):** Database transaction with pessimistic write locking (`SELECT ... FOR UPDATE`) during donor acceptance to ensure units are never over-allocated when multiple donors respond simultaneously.
- **FR-ENG-05 (Scheduled Auto-Expiry):** Background scheduled job running in timezone `Asia/Karachi` to transition blood requests past their deadline to `EXPIRED` and mark unresponded matches as `NO_RESPONSE`.
- **FR-ENG-06 (Anti-Misuse Guards):**
  - Maximum 3 simultaneous open `CRITICAL` blood requests per hospital.
  - Trust score penalty: repeated hospital cancellations decrement the hospital's public credibility score.
- **FR-ENG-07 (Audit Logging):** Full audit trail recording User ID, Action, Entity, Old Value, New Value, Client IP, and Timestamp for all sensitive clinical transitions.

---

## 4. Non-Functional Requirements (NFR)

1. **Performance:** Page response time under 2 seconds on local development environments; dynamic data fetched asynchronously to prevent heavy full-page reloads.
2. **Security (OWASP Top 10):** No plain-text passwords; parameterized queries via Hibernate JPA; output escaping to prevent XSS; CSRF validation; strict role separation.
3. **Usability & Accessibility:** Mobile-first layout using Bootstrap 5 and custom CSS (Flexbox & Grid); high-contrast Red & White theme; clear validation feedback.
4. **Reliability & Fault Tolerance:** Friendly error pages (400, 403, 404, 500); transaction rollback on clinical failures; audit tracking for security anomalies.
