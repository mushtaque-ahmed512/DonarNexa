# DonorNexa — Smart Emergency Blood-Donor Coordination Portal

> **Tagline:** Connecting Donors. Bridging Lives. Saving Hope.  
> **Course:** Web Engineering — Complex Engineering Problem (CEP)  
> **Department:** Department of Software Engineering  
> **Architecture:** Spring Boot 3 Modular Monolith  
> **Design Theme:** Professional Red & White Medical UI  
> **Automated Tests:** 397 Passing Tests (0 Failures, 0 Errors, 0 Skipped)  

---

## 1. Project Introduction

**DonorNexa** is an enterprise-grade emergency blood-donor coordination platform designed to bridge the life-critical gap between healthcare institutions facing urgent blood shortages and medically eligible voluntary blood donors. By replacing slow, fragmented manual phone trees and unverified social media requests with an automated, geo-aware, real-time matching engine, DonorNexa accelerates emergency blood procurement from hours to minutes.

---

## 2. Approved Technology Stack & PHP-to-Java Mapping

Per faculty and supervisor approval, the application is implemented using **Java 21 LTS** and **Spring Boot 3.5.7** instead of PHP, delivering enterprise-level type safety, declarative transaction management, robust multi-threaded concurrency controls, and industrial-grade security.

### PHP-to-Java Technology Mapping

| Course Syllabus Concept (PHP / Apache) | DonorNexa Implementation (Java 21 / Spring Boot 3) | Purpose & Benefit in DonorNexa |
| :--- | :--- | :--- |
| `$_POST`, `$_GET`, `$_FILES` | Spring MVC `@RequestParam`, `@ModelAttribute`, `MultipartFile` | Parameter binding, Jakarta `@Valid` DTO validation, and multi-tier magic-byte file validation. |
| PDO Prepared Statements | Spring Data JPA Repositories & JPQL Parameterized Queries | Automatic SQL injection immunity and compile-time query validation. |
| PDO Transactions (`beginTransaction`, `commit`, `rollback`) | Declarative `@Transactional` Annotations | Atomic multi-table updates (donations, inventory, cooldown timers) with automatic rollback on errors. |
| `SELECT ... FOR UPDATE` | `@Lock(LockModeType.PESSIMISTIC_WRITE)` | True row-level database locking during concurrent donor match acceptance to eliminate race conditions. |
| `password_hash()` / `password_verify()` | Spring Security `BCryptPasswordEncoder` (Strength 12) | Cryptographically salted hashes ($2a$) resistant to dictionary and brute-force attacks. |
| PHP Sessions (`$_SESSION`) | Spring Security `HttpSession` Management | Session fixation defense, role-isolated contexts, `HttpOnly`, and `SameSite=Lax` cookies. |
| PHP Layout `include` / `require` | Thymeleaf 3 Layout Fragments (`th:replace`, `th:fragment`) | Reusable server-side components with automatic context-aware HTML escaping preventing XSS. |
| Linux Cron Job | Spring `@EnableScheduling` + `@Scheduled` | Built-in background maintenance daemon running in `Asia/Karachi` for request auto-expiry. |
| Apache Web Server | Embedded High-Performance Apache Tomcat 10.1 | Embedded, self-contained server requiring zero external web server configuration. |

---

## 3. Key Platform Capabilities

- **Multi-Portal Role Security:** Three dedicated, isolated login portals for Donors (`/login/donor`), Hospitals (`/login/hospital`), and Administrators (`/admin/login`).
- **Public Emergency Board & Live Telemetry:** Landing page features live AJAX statistics (`/api/public/stats`) and an active emergency coordination board (`/api/public/emergencies`) with real-time JavaScript countdown timers, strictly preserving patient confidentiality.
- **Multi-Criteria Matching Engine:** Algorithmic donor scoring based on ABO/Rh compatibility, geographic proximity (city/province), and medical cooldown freshness.
- **High-Concurrency Locking:** Pessimistic write locking (`SELECT ... FOR UPDATE`) prevents over-allocation when multiple donors respond simultaneously.
- **Donor Gamification & Badges:** Milestone recognition awards Bronze (1st), Silver (5th), and Gold (10th) Lifesaver badges.
- **Hospital Anti-Misuse Constraints:** Bounded Trust Scores (0–100), maximum 3 simultaneous open `CRITICAL` requests, and 5-point penalty on request cancellation.
- **Multi-Tier File Upload Security:** Binary magic-byte inspection (`FF D8 FF` for JPG, `89 50 4E 47` for PNG, `%PDF-` for PDF licences), size quotas, and randomized UUID storage.
- **Automated Background Maintenance:** Asia/Karachi scheduled job automatically marks overdue requests as `EXPIRED` and transitions unresponded matches to `NO_RESPONSE`.
- **Request-Linked Real-Time Messaging:** Secure in-app coordination chat between matched voluntary donors and hospital staff.
- **Dynamic Platform Settings:** Configurable donor recovery cooldown (default 90 days) editable via the administrator dashboard.
- **Immutable Audit Trail:** Comprehensive recording of administrative and state-changing events with actor, action enum, old value, new value, and client IP address.
- **Sanitized CSV Data Export:** Export platform intelligence with automated formula injection protection (neutralizing `=`, `+`, `-`, `@`).

---

## 4. Default Demo Credentials

All demo accounts are pre-loaded via `sql/seed.sql` and application startup seeders:

| Role | Portal Login URL | Email Address | Password | Account Status |
| :--- | :--- | :--- | :--- | :--- |
| **System Administrator** | `http://localhost:8080/admin/login` | `admin@donornexa.com` | `admin123` *(or see txt)* | Active / Verified |
| **Hospital Coordinator** | `http://localhost:8080/login/hospital` | `hospital@donornexa.com` | `password123` | Active / Verified |
| **Voluntary Donor (O-)** | `http://localhost:8080/login/donor` | `donor.active@gmail.com` | `password123` | Active / Verified |
| **Voluntary Donor (A+)** | `http://localhost:8080/login/donor` | `ahmed.khan@gmail.com` | `password123` | Active / Verified |
| **Voluntary Donor (B+)** | `http://localhost:8080/login/donor` | `bilal.tariq@gmail.com` | `password123` | Active / Verified |
| **Unverified Hospital** | `http://localhost:8080/login/hospital` | `pending.hospital@donornexa.com` | `password123` | Pending Verification |

*Note: Initial admin credentials are also recorded in `donornexa-admin-credentials.txt`.*

---

## 5. System Requirements & Prerequisites

- **Java Development Kit:** JDK 21 LTS (Oracle OpenJDK, Microsoft Build of OpenJDK, or Eclipse Temurin).
- **Build Tool:** Apache Maven 3.9+ (or included Maven wrapper `mvnw.cmd` / `mvnw`).
- **Database Server:** MySQL 8.0+ Enterprise or Community Edition.
- **Web Browser:** Any modern evergreen browser (Google Chrome, Mozilla Firefox, Microsoft Edge, Safari).

---

## 6. Database Setup Instructions

1. Open your MySQL client (MySQL Workbench, MySQL Shell, or command line).
2. Create the UTF-8 database:
   ```sql
   CREATE DATABASE IF NOT EXISTS donornexa_db 
   CHARACTER SET utf8mb4 
   COLLATE utf8mb4_unicode_ci;
   ```
3. Execute the database script suite in order from the `sql/` directory:
   ```powershell
   # In MySQL command line or Workbench:
   mysql -u root -p donornexa_db < sql/schema.sql
   mysql -u root -p donornexa_db < sql/seed.sql
   mysql -u root -p donornexa_db < sql/views.sql
   mysql -u root -p donornexa_db < sql/triggers.sql
   ```
4. Verify database creation:
   ```sql
   USE donornexa_db;
   SHOW TABLES;
   ```

---

## 7. Configuration & Running the Application

### Configure MySQL Credentials
Edit `src/main/resources/application.properties` (or set environment variables):
```properties
spring.datasource.url=jdbc:mysql://localhost:3306/donornexa_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
spring.datasource.username=root
spring.datasource.password=software@muet19
```

### Option 1: Running with Maven Spring Boot Plugin
```powershell
$env:JAVA_HOME = "C:\Users\buxmu\.jdks\ms-21.0.13.0.2"
& "C:\Users\buxmu\.m2\wrapper\dists\apache-maven-3.9.16-bin\5grr65jo27hi51sujmtcldfovl\apache-maven-3.9.16\bin\mvn.cmd" spring-boot:run
```

### Option 2: Running the Packaged Executable JAR
```powershell
$env:JAVA_HOME = "C:\Users\buxmu\.jdks\ms-21.0.13.0.2"
java -jar target/donornexa-0.0.1-SNAPSHOT.jar
```

Once running, access the portal in your browser:
```
http://localhost:8080/
```

---

## 8. Automated Testing & Verification

The project includes **397 automated test cases** spanning 32 test classes:
```powershell
# Execute entire test suite:
& "C:\Users\buxmu\.m2\wrapper\dists\apache-maven-3.9.16-bin\5grr65jo27hi51sujmtcldfovl\apache-maven-3.9.16\bin\mvn.cmd" test

# Execute admin rejection workflow test:
& "C:\Users\buxmu\.m2\wrapper\dists\apache-maven-3.9.16-bin\5grr65jo27hi51sujmtcldfovl\apache-maven-3.9.16\bin\mvn.cmd" test -Dtest=AdminRejectionWorkflowTest

# Execute multi-threaded concurrency test:
& "C:\Users\buxmu\.m2\wrapper\dists\apache-maven-3.9.16-bin\5grr65jo27hi51sujmtcldfovl\apache-maven-3.9.16\bin\mvn.cmd" test -Dtest=DonorMatchingConcurrencyTest
```
**Test Result:** `Tests run: 397, Failures: 0, Errors: 0, Skipped: 0` (100% Pass Rate).

---

## 9. Comprehensive Documentation Suite

Detailed architectural, technical, and operational documentation is located in `docs/`:
- [`docs/PROJECT_PROBLEM_ANALYSIS.md`](docs/PROJECT_PROBLEM_ANALYSIS.md): Comprehensive diagnostic report detailing all 17 identified defects, root causes, and verified fixes.
- [`docs/CEP_REQUIREMENT_AUDIT.md`](docs/CEP_REQUIREMENT_AUDIT.md): Complete audit verifying 100% compliance across all 33 functional and technical specifications.
- [`docs/CEP_COMPLIANCE_MATRIX.md`](docs/CEP_COMPLIANCE_MATRIX.md): Page-by-page mapping of `23SW_WE_CEP_PHP_Project.pdf` (Pages 1 to 7) to exact code files, entities, endpoints, views, and test cases.
- [`docs/DATABASE_DESIGN.md`](docs/DATABASE_DESIGN.md): Full 3NF relational model, ER diagram, table structures, constraints, views, and triggers.
- [`docs/PROJECT_ARCHITECTURE.md`](docs/PROJECT_ARCHITECTURE.md): Spring Boot 3 modular monolith architecture, Spring Security session flow, pessimistic locking strategy, and audit pipeline.
- [`docs/TESTING_GUIDE.md`](docs/TESTING_GUIDE.md): Guide to running all test suites, unit vs. integration vs. concurrency test descriptions.
- [`docs/USER_GUIDE.md`](docs/USER_GUIDE.md): Step-by-step role walkthrough for Public Visitor, Donor, Hospital, and Administrator.
- [`docs/MISSING_REQUIREMENTS.md`](docs/MISSING_REQUIREMENTS.md): Verification that 0 requirements are missing.
- [`docs/VIVA_PREPARATION.md`](docs/VIVA_PREPARATION.md): Comprehensive Viva question-and-answer guide for university defense (30+ questions & model answers).
- [`docs/IMPLEMENTATION_PROGRESS.md`](docs/IMPLEMENTATION_PROGRESS.md): Detailed changelog of all completed stages.
