# DonorNexa — Comprehensive API & Endpoint Catalog

This document provides the exhaustive specification of all HTTP routes, Web controllers, and RESTful APIs implemented in DonorNexa.

---

## 1. Public & Authentication Endpoints

| HTTP Method | Endpoint | Allowed Roles | Description | Request Parameters / Body | Response / View |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `GET` | `/` | Anonymous / All | Public home page, emergency hero section, platform impact stats | None | `home.html` |
| `GET` | `/login` | Anonymous | Unified login entry page | Optional `?error`, `?logout` | `auth/login.html` |
| `GET` | `/login/donor` | Anonymous | Dedicated Donor login portal | Optional `?error` | `auth/login-donor.html` |
| `GET` | `/login/hospital` | Anonymous | Dedicated Hospital login portal | Optional `?error` | `auth/login-hospital.html` |
| `GET` | `/admin/login` | Anonymous | Dedicated Administrator login portal | Optional `?error` | `auth/login-admin.html` |
| `POST` | `/login` | Anonymous | Security authentication filter processing endpoint | Form: `email`, `password`, `_csrf` | Redirect to role dashboard or login on error |
| `POST` | `/logout` | Authenticated | Invalidates session and clears Spring Security context | Form: `_csrf` | 302 Redirect to `/?logout` |
| `GET` | `/register/donor` | Anonymous | Voluntary blood donor registration form | None | `auth/register-donor.html` |
| `POST` | `/register/donor` | Anonymous | Processes new donor registration | Form: `DonorRegistrationDTO`, `_csrf` | 302 to `/login/donor?registered` |
| `GET` | `/register/hospital` | Anonymous | Healthcare facility registration form | None | `auth/register-hospital.html` |
| `POST` | `/register/hospital`| Anonymous | Processes new hospital registration | Form: `HospitalRegistrationDTO`, `_csrf` | 302 to `/login/hospital?pending` |

---

## 2. Donor Portal Endpoints (`ROLE_DONOR`)

All routes require active authentication with `ROLE_DONOR`.

| HTTP Method | Endpoint | Description | Query / Form Parameters | Response View |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/donor/dashboard` | Main donor command center, eligibility status, stats, matching requests | None | `donor/dashboard.html` |
| `POST` | `/donor/toggle-availability`| Toggles donor's emergency availability flag | Form: `_csrf` | 302 Redirect to `/donor/dashboard` |
| `GET` | `/donor/profile` | View donor demographic, medical, and contact details | None | `donor/profile.html` |
| `POST` | `/donor/profile` | Update contact information, address, and city | Form: `DonorProfileDTO`, `_csrf` | 302 to `/donor/profile?saved` |
| `GET` | `/donor/matches` | View active emergency requests matched to donor | None | `donor/matches.html` |
| `POST` | `/donor/matches/{id}/respond` | Accept or reject an emergency request match | Form: `action` (`ACCEPT`/`REJECT`), `_csrf` | 302 to `/donor/matches` |
| `GET` | `/donor/history` | Historical log of completed blood donations | None | `donor/history.html` |
| `GET` | `/donor/messages` | Conversation list with hospitals | None | `donor/messages.html` |
| `GET` | `/donor/messages/{convId}` | View active thread with a hospital coordinator | Path: `convId` | `donor/chat.html` |
| `POST` | `/donor/messages/{convId}/send` | Send a message to hospital regarding a request | Form: `content`, `_csrf` | 302 Redirect to thread |

---

## 3. Hospital Portal Endpoints (`ROLE_HOSPITAL`)

All routes require active authentication with `ROLE_HOSPITAL`.

| HTTP Method | Endpoint | Description | Query / Form Parameters | Response View |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/hospital/dashboard` | Main hospital overview: request statuses, matched donors, inventory levels | None | `hospital/dashboard.html` |
| `GET` | `/hospital/profile` | View and edit hospital details and coordinator contacts | None | `hospital/profile.html` |
| `POST` | `/hospital/profile` | Save updated hospital coordinator information | Form: `HospitalProfileDTO`, `_csrf` | 302 to `/hospital/profile?updated` |
| `GET` | `/hospital/requests` | List of hospital's blood requests with filtering | Optional `?status` | `hospital/requests.html` |
| `GET` | `/hospital/requests/create` | Emergency blood request submission form | None | `hospital/request-create.html` |
| `POST` | `/hospital/requests/create` | Submit new emergency blood requirement | Form: `BloodRequestDTO`, `_csrf` | 302 to `/hospital/requests/{id}` |
| `GET` | `/hospital/requests/{id}` | Request details, patient metadata, and matched candidate list | Path: `id` | `hospital/request-details.html` |
| `POST` | `/hospital/requests/{id}/cancel` | Cancel an active blood request | Path: `id`, Form: `_csrf` | 302 to `/hospital/requests` |
| `POST` | `/hospital/requests/{id}/trigger-match` | Re-run matching engine against newly registered or eligible donors | Path: `id`, Form: `_csrf` | 302 to `/hospital/requests/{id}` |
| `GET` | `/hospital/inventory` | Blood inventory dashboard, stock counts, shelf-life monitoring | None | `hospital/inventory.html` |
| `POST` | `/hospital/inventory/update` | Add or adjust stock units for a specific blood group | Form: `InventoryUpdateDTO`, `_csrf` | 302 to `/hospital/inventory` |
| `GET` | `/hospital/donations` | View donation logging center | None | `hospital/donations.html` |
| `POST` | `/hospital/donations/record` | Record verified blood donation, update donor eligibility and inventory | Form: `DonationRecordDTO`, `_csrf` | 302 to `/hospital/donations` |
| `GET` | `/hospital/reports` | Operational analytics, monthly donation charts, fulfillment rates | Optional `?range` | `hospital/reports.html` |
| `GET` | `/hospital/reports/export-csv` | Download hospital's operational donation records as CSV | None | File download: `application/csv` |
| `GET` | `/hospital/messages` | View hospital conversation threads with matched donors | None | `hospital/messages.html` |

---

## 4. Administrator Portal Endpoints (`ROLE_ADMIN`)

All routes require active authentication with `ROLE_ADMIN`.

| HTTP Method | Endpoint | Description | Parameters | Response View |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/admin/dashboard` | Central platform KPI cards, real-time activity feeds, rapid triage | None | `admin/dashboard.html` |
| `GET` | `/admin/profile` | View admin profile and change password | None | `admin/profile.html` |
| `POST` | `/admin/profile/change-password` | Update administrator password | Form: `AdminPasswordChangeDTO`, `_csrf` | 302 to `/admin/profile` |
| `GET` | `/admin/donors` | Manage and review donor accounts and medical verifications | Optional `?filter` | `admin/donors.html` |
| `POST` | `/admin/donors/{id}/verify` | Approve donor medical verification | Path: `id`, Form: `_csrf` | 302 to `/admin/donors` |
| `POST` | `/admin/donors/{id}/reject` | Reject donor with mandatory reason | Form: `rejectionReason`, `_csrf` | 302 to `/admin/donors` |
| `GET` | `/admin/hospitals` | Manage and review hospital registrations & licenses | Optional `?status` | `admin/hospitals.html` |
| `POST` | `/admin/hospitals/{id}/verify` | Verify hospital registration and activate operations | Path: `id`, Form: `_csrf` | 302 to `/admin/hospitals` |
| `POST` | `/admin/hospitals/{id}/reject` | Reject hospital registration with feedback | Form: `rejectionReason`, `_csrf` | 302 to `/admin/hospitals` |
| `GET` | `/admin/users` | Platform-wide user management table | Optional `?search`, `?role` | `admin/users.html` |
| `POST` | `/admin/users/{id}/toggle-status` | Toggle user account status (`ACTIVE`, `SUSPENDED`) | Form: `status`, `_csrf` | 302 to `/admin/users` |
| `POST` | `/admin/users/create-admin` | Provision a new administrator account | Form: `NewAdminDTO`, `_csrf` | 302 to `/admin/users` |
| `GET` | `/admin/requests` | Platform-wide emergency blood requests monitor | None | `admin/requests.html` |
| `GET` | `/admin/donations` | Platform-wide physical blood donations monitor | None | `admin/donations.html` |
| `GET` | `/admin/inventory` | Consolidated national blood inventory levels | None | `admin/inventory.html` |
| `GET` | `/admin/reports` | Comprehensive enterprise analytics, monthly trends, fulfillment stats | None | `admin/reports.html` |
| `GET` | `/admin/reports/export-csv` | Download complete platform activity report in CSV format | None | File download: `application/csv` |
| `GET` | `/admin/logs` | Immutable audit log trail showing all admin actions and IP addresses | None | `admin/logs.html` |

---

## 5. RESTful JSON APIs

### 5.1. Location Cascading API
- **Endpoint:** `GET /api/locations/provinces`  
  **Access:** Public  
  **Response:** JSON array of administrative divisions:
  ```json
  [
    {"id": 1, "name": "Punjab"},
    {"id": 2, "name": "Sindh"},
    {"id": 3, "name": "Khyber Pakhtunkhwa"},
    {"id": 4, "name": "Balochistan"},
    {"id": 5, "name": "Islamabad Capital Territory"}
  ]
  ```

- **Endpoint:** `GET /api/locations/cities-by-province?provinceId={id}`  
  **Access:** Public  
  **Response:** JSON array of cities located within the specified province:
  ```json
  [
    {"id": 101, "name": "Lahore"},
    {"id": 102, "name": "Faisalabad"},
    {"id": 103, "name": "Rawalpindi"}
  ]
  ```

### 5.2. Notifications API
- **Endpoint:** `GET /api/notifications`  
  **Access:** Authenticated User (`ROLE_DONOR`, `ROLE_HOSPITAL`, `ROLE_ADMIN`)  
  **Response:** List of notifications and unread count:
  ```json
  {
    "unreadCount": 2,
    "notifications": [
      {
        "id": 142,
        "title": "New Emergency Blood Match",
        "message": "Urgent O+ needed at Shifa International Hospital",
        "isRead": false,
        "createdAt": "2026-11-08T15:30:00"
      }
    ]
  }
  ```

- **Endpoint:** `POST /api/notifications/{id}/read`  
  **Access:** Authenticated User  
  **Response:** `{"status": "SUCCESS"}`

- **Endpoint:** `POST /api/notifications/read-all`  
  **Access:** Authenticated User  
  **Response:** `{"status": "SUCCESS", "markedCount": 2}`
