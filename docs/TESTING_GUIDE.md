# DonorNexa — Comprehensive Automated Testing Guide

This guide details the automated test suite, quality assurance framework, and verification procedures implemented in DonorNexa for academic evaluation, continuous integration, and production delivery.

---

## 1. Testing Framework & Philosophy

DonorNexa enforces rigorous multi-layered testing using:
- **JUnit 5 Jupiter:** Core assertion, parameterized testing, and lifecycle management.
- **Mockito 5.17:** High-speed mocking and verification of collaborator dependencies.
- **Spring Boot Test & MockMvc:** Integration testing of Spring Web MVC controllers, security filters, request mappings, and session states.
- **In-Memory H2 Database (`application-test.properties`):** Isolated, ephemeral in-memory database configured with MySQL mode for fast, deterministic repository and service tests without affecting live MySQL development databases.
- **Multi-Threaded Concurrency Testing:** `CountDownLatch` and `ExecutorService` testing simulating high-contention race conditions on donor acceptance.

---

## 2. Test Suite Catalog (32 Test Classes, 397 Tests)

The test suites achieve a **100% pass rate** (397/397 passing, 0 failures, 0 errors, 0 skipped):

| Test Suite Class | Tests | Scope & Primary Validations |
| :--- | :---: | :--- |
| `AdminRejectionWorkflowTest` | 11 | Hospital rejection validation, PENDING precondition, account inactivation, blood request rejection, match cancellation cascading, and audit logging. |
| `PublicApiControllerTest` | 2 | Public aggregate stats (`/api/public/stats`), public active emergencies board (`/api/public/emergencies`), and patient privacy sanitization. |
| `FileUploadServiceTest` | 7 | Magic byte binary validation (JPEG `FF D8 FF`, PNG `89 50 4E 47`, PDF `%PDF-`), spoofed extension rejection, and file size limits. |
| `HospitalAntiMisuseTest` | 3 | Maximum 3 active CRITICAL requests per hospital constraint, and 5-point trust score penalty on request cancellation. |
| `DonorMatchingConcurrencyTest` | 1 | Multi-threaded race condition verification (`CountDownLatch` with 5 threads); pessimistic write lock (`SELECT ... FOR UPDATE`) guarantees exactly 1 acceptance and 4 rejections. |
| `BloodRequestSchedulerTest` | 2 | Background Asia/Karachi cron auto-expiry of overdue requests (`required_by < NOW()`) and match transition to `NO_RESPONSE`. |
| `BadgeServiceTest` | 4 | Milestone gamification: Bronze Lifesaver (1 donation), Silver Guardian (5 donations), Gold Hero (10 donations), and 0 donations locked. |
| `SettingServiceTest` | 4 | Dynamic cooldown configuration from `settings` table, fallback to 90 days, boundary validation, and integration with `DonorEligibilityService`. |
| `Phase12SecurityHardeningTest` | 11 | BCrypt hashing strength, salt variance, CSRF enforcement, strict 403 Forbidden across cross-role portals, unauthenticated redirects. |
| `Phase11ReportsAndNotificationsTest`| 12 | Hospital operational intelligence, admin enterprise reports, CSV export streaming, notification bell and dropdown models. |
| `DonorHospitalMessagingTest` | 17 | Direct chat between donors and hospitals, conversation creation linked to blood requests, IDOR defenses against third-party eavesdropping. |
| `AdminDonorVerificationTest` | 16 | Admin donor triage, medical approval, rejection reason validation, status update propagation. |
| `AdminFullModuleWebSecurityTest` | 24 | Complete admin portal security, request status overrides, user account suspension/activation, admin provisioning. |
| `AdminProfileAndServiceTest` | 15 | Administrator profile updates, mandatory temporary password expiration and reset workflows. |
| `PortalLoginAndRoleSecurityTest` | 14 | 3-portal login separation (`/login/donor`, `/login/hospital`, `/admin/login`), cross-role rejection matrix, credential verification. |
| `WebSecurityTest` | 18 | Base Spring Security filters, public endpoint access, logout session invalidation. |
| `DashboardSidebarNavigationTest` | 12 | Sidebar link generation and active navigation pill state for all three user roles. |
| `DonationAndInventoryManagementTest`| 28 | Physical donation logging, cooldown deferral reset, blood inventory ingestion, shelf-life expiration calculations. |
| `DonorEligibilityServiceTest` | 22 | Medical eligibility logic: age >= 18, weight >= 50kg, cooldown deferral rule, health availability flags. |
| `DonorServiceTest` | 25 | Donor profile updates, address modifications, database queries. |
| `DonorWebSecurityTest` | 16 | Donor-specific MVC security, preventing access to hospital and admin portals. |
| `EntityRepositoryIntegrationTest` | 32 | JPA schema relationships, cascades, indexes, unique constraints, and foreign key integrity. |
| `HospitalServiceTest` | 26 | Hospital profile updates, blood request lifecycle, cancellation rules. |
| `HospitalWebSecurityTest` | 18 | Hospital-specific MVC route protection and role checking. |
| `LocationIntegrationTest` | 14 | Seeding of Pakistan administrative divisions and cities, cascading dropdown REST API queries. |
| `BloodCompatibilityServiceTest` | 18 | Strict ABO and Rh factor compatibility matrix verification across all 8 blood groups. |
| `DonorMatchingServiceIntegrationTest`| 16 | Multi-factor matching algorithm: blood group compatibility, proximity scoring, cooldown filter. |
| `MatchingWebSecurityTest` | 14 | Web security on matching endpoints, ensuring only the issuing hospital can view matched candidates. |
| `NotificationServiceAndWebTest` | 7 | Asynchronous notification dispatch, read-state toggles, and recipient isolation. |
| `AuthServiceTest` | 15 | User registration validation, duplicate email prevention, role assignment, and licence upload handling. |
| `CompleteWorkflowIntegrationTest` | 3 | End-to-end integration: request creation -> matching -> donor acceptance -> messaging -> donation -> inventory. |
| `DonorNexaApplicationTests` | 1 | Spring context bootstrap and configuration integrity check. |
| **Total** | **397** | **All 397 Tests Passing (0 Failures, 0 Errors, 0 Skipped)** |

---

## 3. How to Execute Tests via Command Line

### 3.1. Prerequisites
Ensure Java 21 and Maven are configured:
```powershell
$JAVA21 = "C:\Users\buxmu\.jdks\ms-21.0.13.0.2"
$MVN = "C:\Users\buxmu\.m2\wrapper\dists\apache-maven-3.9.16-bin\5grr65jo27hi51sujmtcldfovl\apache-maven-3.9.16\bin\mvn.cmd"
$env:JAVA_HOME = $JAVA21
$env:PATH = "$JAVA21\bin;$env:PATH"
Set-Location "c:\Users\buxmu\Downloads\DonorNexa-Phase1\DonorNexa"
```

### 3.2. Run the Entire Test Suite
```powershell
& $MVN test
```
Expected output:
```
[INFO] Results:
[INFO] 
[INFO] Tests run: 397, Failures: 0, Errors: 0, Skipped: 0
[INFO] 
[INFO] BUILD SUCCESS
```

### 3.3. Run Rejection and Security Tests Specifically
```powershell
& $MVN test -Dtest=AdminRejectionWorkflowTest
& $MVN test -Dtest=Phase12SecurityHardeningTest
```

### 3.4. Run Concurrency and Scheduler Tests
```powershell
& $MVN test -Dtest=DonorMatchingConcurrencyTest
& $MVN test -Dtest=BloodRequestSchedulerTest
```

### 3.5. Run Full Clean Package (Build & Test)
```powershell
& $MVN clean package -DskipTests=false
```

---

## 4. Test Report Generation

Maven Surefire generates individual XML and text execution summaries in `target/surefire-reports/`.
All reports verify 0 failures and 0 errors across every module.
