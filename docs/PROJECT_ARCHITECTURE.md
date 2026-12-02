# DonorNexa — Project Architecture & System Design

**Project Name:** DonorNexa  
**Tagline:** Connecting Donors. Bridging Lives. Saving Hope.  
**System Type:** Smart Emergency Blood-Donor Coordination Portal  
**Course:** Web Engineering — Complex Engineering Problem (CEP)  
**Architecture Pattern:** Modular Monolithic Architecture  
**Frontend Theme:** Red and White UI Theme  

---

## 1. Architectural Overview

DonorNexa is architected as an enterprise-grade **Modular Monolithic Application** built on Java 21 and Spring Boot 3.5.7. It unifies high-performance backend domain logic with responsive server-side rendered Thymeleaf views and targeted RESTful JSON APIs for asynchronous interactions.

```mermaid
graph TD
    subgraph Client Layer
        Browser["Desktop & Mobile Browsers (Bootstrap 5.3, Vanilla JS, Fetch API)"]
    end

    subgraph Security Layer
        Filter["Spring Security 6 Filter Chain (CSRF, BCrypt, Role-Based Isolation)"]
        PortalFilter["Portal Authentication & Role Mismatch Defense Filter"]
    end

    subgraph Presentation Layer
        MVC["Thymeleaf MVC Controllers (Web Views)"]
        REST["REST API Controllers (JSON Endpoints: /api/public/**)"]
        Advice["Global Controller & Exception Advice"]
    end

    subgraph Service & Domain Layer
        AuthSvc["Auth & Security Services"]
        DonorSvc["Donor & Eligibility Services"]
        HospSvc["Hospital & Inventory Services"]
        MatchEngine["Matching & Compatibility Engine (Pessimistic Locking)"]
        CommSvc["Messaging & Notification Services"]
        AdminSvc["Admin Verification & Audit Services"]
        ReportSvc["Hospital & Admin Report Services (CSV Sanitization)"]
        UploadSvc["FileUploadService (Magic Byte Verification)"]
        SchedulerSvc["BloodRequestScheduler (@Scheduled Asia/Karachi)"]
        SettingSvc["SettingService (Dynamic Cooldown)"]
        BadgeSvc["BadgeService (Milestone Gamification)"]
    end

    subgraph Persistence Layer
        SpringData["Spring Data JPA & Hibernate 6.6 ORM"]
        Hikari["HikariCP Connection Pool"]
    end

    subgraph Storage Layer
        MySQL[("MySQL 8.0 Enterprise Database")]
        H2[("H2 In-Memory Database (Test Profile)")]
        DiskStorage[("Secure File Storage: uploads/photos, uploads/licences")]
    end

    Browser --> Filter
    Filter --> PortalFilter
    PortalFilter --> MVC
    PortalFilter --> REST
    MVC --> Advice
    MVC --> AuthSvc & DonorSvc & HospSvc & MatchEngine & CommSvc & AdminSvc & ReportSvc & UploadSvc & SettingSvc & BadgeSvc
    REST --> CommSvc & MatchEngine & DonorSvc & ReportSvc
    AuthSvc & DonorSvc & HospSvc & MatchEngine & CommSvc & AdminSvc & ReportSvc & SettingSvc & BadgeSvc --> SpringData
    UploadSvc --> DiskStorage
    SchedulerSvc --> SpringData
    SpringData --> Hikari
    Hikari --> MySQL
    Hikari -.-> H2
```

---

## 2. Technology Stack & PHP-to-Java Architectural Mapping

The university CEP specification (`23SW_WE_CEP_PHP_Project.pdf`) initially describes a traditional PHP application. With faculty approval, DonorNexa utilizes **Java 21 LTS** and **Spring Boot 3.5.7**, providing strong compile-time type safety, transactional consistency, thread safety, and production-grade security.

| Traditional PHP Concept | Spring Boot / Java 21 Equivalent | Architectural Advantage in DonorNexa |
| :--- | :--- | :--- |
| `$_POST`, `$_GET` handling | Spring MVC `@RequestParam`, `@ModelAttribute`, `@RequestBody` | Automatic type binding, DTO validation with Jakarta `@Valid`, and prevention of parameter tampering. |
| `$_FILES` file upload | Spring MVC `MultipartFile` + `FileUploadService` | Binary magic-byte inspection (`FF D8 FF`, `89 50 4E 47`, `%PDF-`), size caps, and UUID file renaming. |
| PDO Prepared Statements | Spring Data JPA Repositories & JPQL | Compile-time query verification, automatic parameter sanitization, and elimination of SQL injection. |
| PDO Transactions (`beginTransaction`, `commit`) | Spring `@Transactional` annotation | Declarative atomic transaction boundaries with automated rollback on unchecked exceptions. |
| `SELECT ... FOR UPDATE` | `@Lock(LockModeType.PESSIMISTIC_WRITE)` | True row-level database locking during concurrent donor match acceptance to eliminate race conditions. |
| `password_hash()` / `password_verify()` | Spring Security `BCryptPasswordEncoder` | Work factor 12 cryptographic salting and hashing resistant to brute-force attacks. |
| PHP `session_start()` / `$_SESSION` | Spring Security Session Management | Session fixation protection, `HttpOnly`, `SameSite=Lax`, and role-isolated security contexts. |
| Manual layout `include`/`require` | Thymeleaf 3 Layout Dialect & `th:replace` fragments | Component reusability, server-side context injection, and strict output escaping preventing XSS. |
| Linux Cron Job | Spring `@EnableScheduling` + `@Scheduled` | Built-in JVM scheduler running in timezone `Asia/Karachi` without external OS-level crontab dependencies. |

---

## 3. Concurrency & Unit Allocation Model

In high-urgency blood donation scenarios, multiple donors may click "Accept" simultaneously for a limited number of required units. 

### Pessimistic Locking Strategy
To prevent over-allocation, `DonorMatchingService.respondToMatch` utilizes pessimistic write locking:
1. When a donor accepts a match, the service issues `bloodRequestRepository.findByIdForUpdate(requestId)`, executing a database row-level lock (`SELECT ... FOR UPDATE`).
2. The service checks the current atomic capacity:
   $$\text{unitsFulfilled} + \text{unitsReserved} < \text{unitsRequired}$$
3. If units remain available, the match is marked `ACCEPTED`, `unitsReserved` is incremented by 1, and the lock is released upon transaction commit.
4. If the required units are already reserved or fulfilled, the acceptance is gracefully rejected with `RequestConflictException`, and the donor is notified that the quota has already been met.
5. This behavior is empirically proven by `DonorMatchingConcurrencyTest`, where 5 concurrent threads compete for 1 remaining unit: exactly 1 thread succeeds and 4 are safely rejected.

---

## 4. Centralized Audit Pipeline

All state-changing operations across the system route through a unified, centralized `AuditService`:
- **Actor:** Logged-in user's email or `SYSTEM`.
- **Action:** Strongly-typed `AuditAction` enum (`APPROVE_HOSPITAL`, `REJECT_HOSPITAL`, `STATUS_CHANGE`, `REVEAL_CONTACT`, `SETTINGS_UPDATE`, etc.).
- **Entity Identification:** Entity name and ID.
- **Delta Tracking:** Both `old_value` and `new_value` are recorded for regulatory compliance.
- **Client Metadata:** Client IPv4/IPv6 address and timestamp.

---

## 5. Multi-Tier File Upload Security

The application strictly verifies all incoming donor photos and hospital licences via `FileUploadService`:
1. **Extension Whitelist:** Only `.jpg`, `.jpeg`, `.png` for donor photos; only `.pdf` for hospital licences.
2. **MIME Verification:** `image/jpeg`, `image/png`, `application/pdf`.
3. **Magic Byte Signature Inspection:**
   - JPEG: `FF D8 FF`
   - PNG: `89 50 4E 47`
   - PDF: `25 50 44 46 2D` (`%PDF-`)
4. **Size Caps:** 2 MB for donor photos; 5 MB for hospital licences.
5. **Path Traversal Defense:** Filenames are transformed to random UUIDs (`UUID.randomUUID().toString() + ext`) and stored in isolated directories outside the classpath.

---

## 6. Automated Background Scheduling

The system runs an automated background scheduler (`BloodRequestScheduler`) enabled via `@EnableScheduling`:
- **Execution Interval:** Every 5 minutes (`0 */5 * * * *`).
- **Timezone:** `Asia/Karachi`.
- **Auto-Expiry:** Selects all blood requests where `required_by < NOW()` and `status` is still `PENDING` or `MATCHING`, transitioning them to `EXPIRED`.
- **Match Cleanup:** Cancels associated pending donor matches and marks unresponded matches as `NO_RESPONSE`.
- **Audit:** Records a system audit log event for each auto-expired request.
