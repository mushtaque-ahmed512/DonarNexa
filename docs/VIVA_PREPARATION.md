# DonorNexa — Comprehensive Viva Defense Preparation Guide

**Project:** DonorNexa — Smart Emergency Blood-Donor Coordination Portal  
**Document Code:** CEP-VIVA-001  
**Target Audience:** Undergraduate Software Engineering Students defending CEP in Viva / Oral Examination  
**Technology Stack:** Java 21 LTS, Spring Boot 3.5.7, Spring Security 6, Spring Data JPA / Hibernate 6.6, MySQL 8.0, Thymeleaf 3, Bootstrap 5.3  

---

## 1. Core Architectural & Technology Justification

### Q1: Why did you choose Java 21 and Spring Boot 3 instead of PHP as originally described in the CEP outline?
**Model Answer:**  
Our supervisor approved Java 21 and Spring Boot 3 because an emergency blood coordination system is a life-critical application requiring:
1. **Compile-Time Type Safety:** Java catches type mismatches, null dereferences, and entity mapping bugs at build time rather than at runtime in emergency situations.
2. **Enterprise Concurrency Model:** Java provides true multi-threaded memory models, enabling pessimistic database row locking (`SELECT ... FOR UPDATE`), atomic thread-safe counters, and background asynchronous scheduling natively inside the JVM. In contrast, standard PHP runs as a shared-nothing, single-threaded script per HTTP request where background scheduling requires external Linux crontabs and concurrency control is harder to enforce reliably.
3. **Robust Security Ecosystem:** Spring Security 6 provides industrial-strength defense against OWASP Top 10 vulnerabilities, session fixation, CSRF synchronization, and role-based access control out of the box.
4. **ORM and Transaction Boundaries:** Hibernate 6.6 and Spring Data JPA provide declarative transaction management (`@Transactional`) ensuring atomic rollbacks across multi-table operations (e.g., donating blood, incrementing inventory, and updating donor cooldowns simultaneously).

---

### Q2: How does the PHP architecture map to your Spring Boot implementation?
**Model Answer:**  
Every architectural concept from the PHP syllabus has a direct 1-to-1 equivalent:
- `$_POST`, `$_GET`, `$_FILES` $\rightarrow$ Spring MVC `@RequestParam`, `@ModelAttribute`, and `MultipartFile`.
- PDO Prepared Statements $\rightarrow$ Spring Data JPA repository query methods and JPQL parameterized queries.
- PDO Transactions (`beginTransaction()`, `commit()`, `rollback()`) $\rightarrow$ Declarative `@Transactional` annotations.
- `SELECT ... FOR UPDATE` $\rightarrow$ `@Lock(LockModeType.PESSIMISTIC_WRITE)`.
- `password_hash()` $\rightarrow$ Spring Security `BCryptPasswordEncoder` (strength 12).
- PHP Sessions (`$_SESSION`) $\rightarrow$ Spring Security `HttpSession` with `HttpOnly` and `SameSite=Lax` cookies.
- PHP `include` / `require` layout templates $\rightarrow$ Thymeleaf 3 layout fragments (`th:replace`, `th:fragment`).
- Linux Cron Jobs $\rightarrow$ Spring `@EnableScheduling` + `@Scheduled` running in `Asia/Karachi`.

---

## 2. Concurrency, Locking & Race Condition Defense

### Q3: How do you prevent over-allocation if multiple donors accept an emergency request for 1 unit at the exact same millisecond?
**Model Answer:**  
We prevent race conditions through a two-tiered defensive strategy:
1. **Pessimistic Database Write Locking:** In `DonorMatchingService.respondToMatch()`, we retrieve the `BloodRequest` using `bloodRequestRepository.findByIdForUpdate(requestId)`, which executes a SQL `SELECT ... FOR UPDATE`. This instructs MySQL to acquire an exclusive row-level lock, forcing any concurrent transaction attempting to read or update that same request to wait until the first transaction commits.
2. **Atomic Capacity Check & Reservation:** Under the protection of the pessimistic lock, we verify:
   $$\text{unitsFulfilled} + \text{unitsReserved} < \text{unitsRequired}$$
   If capacity remains, we increment `unitsReserved` by 1 and mark the match `ACCEPTED`. If capacity has already been met, the service immediately throws a `RequestConflictException`, rejecting the second donor gracefully and informing them that the requirement is already covered.
3. **Empirical Verification:** We verified this behavior using `DonorMatchingConcurrencyTest`, where 5 concurrent threads simulated simultaneous acceptance using a `CountDownLatch`: exactly 1 thread succeeded and 4 were safely rejected.

---

### Q4: What is the difference between Pessimistic Locking and Optimistic Locking? Why choose Pessimistic here?
**Model Answer:**  
- **Optimistic Locking (`@Version`):** Assumes conflicts are rare. It allows concurrent reads and checks a version column upon commit. If another transaction committed first, Hibernate throws an `OptimisticLockException`. In high-urgency blood emergencies, optimistic locking would cause user-facing rollback exceptions and force donors to re-try.
- **Pessimistic Locking (`PESSIMISTIC_WRITE`):** Assumes high contention on critical emergency records. It acquires an immediate database-level exclusive row lock (`SELECT ... FOR UPDATE`). This guarantees strict sequential serialization of acceptance requests without throwing random concurrency conflict exceptions, ensuring predictable unit reservation.

---

## 3. Database Design, Normalization, Views & Triggers

### Q5: Explain how your database adheres to Third Normal Form (3NF).
**Model Answer:**  
Our schema adheres strictly to 3NF:
1. **1NF (Atomic Values):** Every attribute contains atomic values (e.g., blood group is a single enum value; address, city, and province are separated into individual fields). Every table has a primary key (`id`).
2. **2NF (No Partial Dependency):** All non-key attributes are fully functionally dependent on the primary key. Many-to-many relationships (such as donors to blood requests) are decomposed into composite entities (`request_matches`, `donations`, `conversations`) where each table represents a single cohesive entity.
3. **3NF (No Transitive Dependency):** Non-key columns do not depend on other non-key columns. For instance, rather than storing `city_name` and `province_name` directly in `donors` or `hospitals`, we store foreign keys referencing normalized lookup tables `cities` and `provinces`. `cities` has a foreign key to `provinces`.

---

### Q6: What database views did you create and what are their purposes?
**Model Answer:**  
We created four views in `sql/views.sql`:
1. `v_eligible_donors`: Joins `donors`, `users`, `cities`, and `provinces` and filters donors who are `VERIFIED`, `ACTIVE`, `availability = 1`, body weight $\ge 50$ kg, age between 18 and 60, and whose cooldown period has passed (last donation date is NULL or was $\ge 90$ days ago).
2. `v_hospital_summary`: Aggregates hospital metrics including Trust Score, total requests created, fulfilled requests, and current on-shelf inventory.
3. `v_blood_stock_summary`: Groups and counts available blood units across hospitals by ABO/Rh group.
4. `v_urgent_unfulfilled_requests`: Filters open requests with `CRITICAL` or `HIGH` urgency where fulfilled units are less than required units.

---

### Q7: What database triggers did you implement and why?
**Model Answer:**  
We implemented two MySQL triggers in `sql/triggers.sql`:
1. `trg_donations_after_insert`: Executes after an insert on `donations`. It automatically updates `donors.last_donation_date` with the donation timestamp, increments `donors.donation_count` by 1, and temporarily toggles `donors.availability` to 0 to prevent immediate re-matching during recovery.
2. `trg_hospitals_before_update`: Enforces domain constraints on `hospitals.trust_score`, ensuring the value cannot exceed 100 or fall below 0.

---

## 4. Security Architecture & OWASP Top 10 Hardening

### Q8: How did you fix the administrative rejection error?
**Model Answer:**  
We diagnosed the rejection error down to three root causes:
1. **CSRF Omission:** The Thymeleaf templates (`blood-request-details.html` and `dashboard.html`) omitted the CSRF token parameter inside rejection POST forms. Spring Security rejected these requests with HTTP 403 Forbidden. We added `<input type="hidden" th:name="${_csrf.parameterName}" th:value="${_csrf.token}">`.
2. **Database ENUM Mismatch:** The legacy database schema constrained `blood_requests.status` to a set of enums that did not include `REJECTED`, causing MySQL Error 1265 (Data Truncation). We standardized the status definitions across JPA and SQL.
3. **Missing State Preconditions:** Services were attempting to reject entities without checking if they were in a rejectable state (`PENDING`). We added explicit validation checks: if a hospital is already approved or rejected, the service rejects the command with a meaningful business exception (`HospitalOperationException`). We also ensured that rejecting a blood request cascades to cancel pending donor matches and clear unit reservations.

---

### Q9: How does DonorNexa protect against Insecure Direct Object References (IDOR)?
**Model Answer:**  
1. **Hospital Resource Access:** When a hospital views a blood request or donor chat, the controller validates that the authenticated hospital's ID matches `bloodRequest.getHospital().getId()`. A hospital cannot inspect another hospital's private requests.
2. **Donor Messaging Access:** A donor can only access a conversation if `conversation.getDonor().getUser().getId()` matches the authenticated user ID.
3. **Automated Verification:** `DonorHospitalMessagingTest` explicitly tests that an unauthorized hospital attempting to access another hospital's conversation receives an Access Denied / 403 Forbidden response.

---

### Q10: How do you secure file uploads against malicious code execution?
**Model Answer:**  
In `FileUploadService`, we enforce multi-tier validation:
1. **Extension Whitelisting:** Donor photos must end in `.jpg`, `.jpeg`, or `.png`; hospital licences must end in `.pdf`.
2. **MIME Verification:** `image/jpeg`, `image/png`, and `application/pdf`.
3. **Magic Byte Inspection:** File extensions can be trivially faked (e.g. renaming `malicious.exe` to `photo.jpg`). We read the first bytes of the file stream to verify the genuine binary signature:
   - JPEG: `FF D8 FF`
   - PNG: `89 50 4E 47`
   - PDF: `%PDF-` (`25 50 44 46 2D`)
4. **Size Caps:** 2 MB for photos; 5 MB for PDF licences.
5. **UUID File Renaming & Path Traversal Defense:** Uploaded files are renamed using `UUID.randomUUID().toString()` and stored outside the web root / classpath, preventing arbitrary script execution.

---

### Q11: How do you prevent CSV Formula Injection (CWE-1236)?
**Model Answer:**  
When generating CSV exports for administrators and hospitals, if a cell value begins with formula characters (`=`, `+`, `-`, `@`), spreadsheet applications like Microsoft Excel or LibreOffice Calc might interpret the cell as an executable formula (e.g., `=cmd|' /C calc'!A0`). In `AdminReportService` and `HospitalReportService`, we sanitize all exported fields by prefixing any string starting with those characters with a single apostrophe (`'`), forcing the spreadsheet software to treat the value strictly as plain text.

---

## 5. Algorithmic Matching & Medical Logic

### Q12: Explain the donor matching algorithm and scoring formula.
**Model Answer:**  
The matching algorithm in `DonorMatchingService` scores eligible donors using a multi-factor weighted formula (0–100):
1. **Medical Compatibility (Mandatory Baseline):** Must satisfy ABO/Rh blood compatibility matrix (e.g. O- is universal donor, AB+ is universal recipient). Non-compatible donors receive a score of 0 and are discarded.
2. **Geographic Proximity (Weight: 40 points):**
   - Same City: +40 points
   - Same Province, Different City: +20 points
3. **Cooldown Freshness (Weight: 30 points):**
   - First-time donors or donors whose last donation was > 180 days ago receive full 30 points.
   - Donors who recently completed their 90-day cooldown receive proportional points:
     $$\text{Points} = 30 \times \min\left(1.0, \frac{\text{daysSinceLastDonation} - 90}{90}\right)$$
4. **Donor Responsiveness (Weight: 30 points):**
   - High past acceptance rate ($\ge 80\%$): +30 points
   - Moderate acceptance rate ($50\% - 79\%$): +20 points
   - New donor baseline: +15 points
5. Candidates are sorted descending by total score, ensuring hospitals receive the fastest, most reliable donors first.

---

### Q13: What are the blood group compatibility rules?
**Model Answer:**  
- **O-:** Universal red blood cell donor. Can only receive from **O-**.
- **O+:** Can donate to O+, A+, B+, AB+. Can receive from **O-, O+**.
- **A-:** Can donate to A-, A+, AB-, AB+. Can receive from **O-, A-**.
- **A+:** Can donate to A+, AB+. Can receive from **O-, O+, A-, A+**.
- **B-:** Can donate to B-, B+, AB-, AB+. Can receive from **O-, B-**.
- **B+:** Can donate to B+, AB+. Can receive from **O-, O+, B-, B+**.
- **AB-:** Can donate to AB-, AB+. Can receive from **O-, A-, B-, AB-**.
- **AB+:** Universal recipient. Can receive from all 8 blood groups. Can only donate to **AB+**.

---

### Q14: How does the system handle donor medical deferral?
**Model Answer:**  
Following international WHO and Red Cross guidelines, voluntary donors must observe a cooldown period between whole blood donations to replenish iron levels. In DonorNexa:
- The cooldown period is dynamically loaded from the `settings` table (`donor.cooldown.days`, default 90 days).
- The administrator can configure this period between 30 and 180 days via `/admin/settings`.
- In `DonorEligibilityService`, if `daysSinceLastDonation < cooldownDays`, the donor is flagged ineligible, and their next eligible date is displayed on their dashboard.

---

## 6. Background Scheduling & System Architecture

### Q15: How does the auto-expiry scheduler work?
**Model Answer:**  
We implemented `BloodRequestScheduler` annotated with `@Scheduled(cron = "0 */5 * * * *", zone = "Asia/Karachi")`. Every 5 minutes:
1. It queries all blood requests where `requiredDate < LocalDateTime.now()` and status is `PENDING` or `MATCHING`.
2. It transitions expired requests to `EXPIRED`.
3. It finds all associated `request_matches` in `NOTIFIED` or `PENDING` status and updates them to `NO_RESPONSE` or `CANCELLED`.
4. It resets any unfulfilled `unitsReserved` count.
5. It logs a system audit event: `AuditAction.STATUS_CHANGE`, entity `BloodRequest`, old value `MATCHING`, new value `EXPIRED`.
6. It sends an in-app notification to the hospital coordinator notifying them of request expiration.

---

### Q16: How is donor privacy protected on public and hospital interfaces?
**Model Answer:**  
1. **Public Emergency Board:** Public visitors browsing `/` can see urgent requests, required blood groups, hospital name, city, and a countdown timer. However, patient name, contact number, and medical notes are completely omitted in `PublicEmergencyDTO`.
2. **Hospital Matching Screen:** When an emergency request is published, matched donor phone numbers and addresses are masked (e.g. `+92 300 ••••123`). Only after the donor explicitly clicks **Accept** can the hospital coordinator view the full phone number, and this action generates a formal `REVEAL_CONTACT` audit trail log recording the coordinator's identity and IP address.

---

### Q17: What anti-misuse constraints protect hospitals and donors?
**Model Answer:**  
1. **Critical Request Cap:** A hospital may have at most **3 active `CRITICAL` requests** at any one time. If a coordinator attempts to author a 4th critical request, `HospitalBloodRequestService` blocks the submission with an `AntiMisuseException`.
2. **Trust Score Penalty:** Every hospital maintains a `trust_score` (100 down to 0). If a hospital cancels an active emergency request, 5 points are deducted from their trust score, incentivizing accurate request planning.

---

### Q18: What gamification features are implemented?
**Model Answer:**  
In `BadgeService`, voluntary blood donors earn milestone badges based on verified physical donations:
- **Bronze Lifesaver:** Unlocked upon completing 1 verified donation.
- **Silver Guardian:** Unlocked upon completing 5 verified donations.
- **Gold Hero:** Unlocked upon completing 10 verified donations.
Badges are displayed on the donor dashboard and medical profile, motivating voluntary donor retention.

---

## 7. Testing, Quality Assurance & Build Verification

### Q19: What testing methodologies did you use and what was the outcome?
**Model Answer:**  
We implemented a multi-layered testing strategy spanning 32 test classes and **397 automated tests**:
1. **Unit Tests:** Testing business rules in isolation (e.g., `BloodCompatibilityServiceTest`, `BadgeServiceTest`, `SettingServiceTest`).
2. **Data JPA Slice Tests:** Testing entity mappings and repository queries with `@DataJpaTest` on an in-memory H2 database simulating MySQL.
3. **Web MVC Tests:** Testing controller routing, CSRF defense, and parameter validation with `MockMvc`.
4. **Concurrency Tests:** Testing multi-threaded race conditions with `CountDownLatch` and `ExecutorService` (`DonorMatchingConcurrencyTest`).
5. **Scheduled Task Tests:** Testing cron jobs and transaction boundaries (`BloodRequestSchedulerTest`).
6. **Result:** **397 / 397 tests pass with 0 failures, 0 errors, and 0 skipped (100% success rate)**.

---

### Q20: How do you run the tests and package the project?
**Model Answer:**  
- **Run all tests:** `mvn test`
- **Run specific test:** `mvn test -Dtest=AdminRejectionWorkflowTest`
- **Package executable JAR:** `mvn clean package -DskipTests=false`
- **Run the packaged JAR:** `java -jar target/donornexa-0.0.1-SNAPSHOT.jar`
