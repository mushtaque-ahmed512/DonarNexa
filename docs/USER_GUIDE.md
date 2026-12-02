# DonorNexa — Comprehensive End-User Guide & Portal Walkthrough

**System:** DonorNexa — Smart Emergency Blood-Donor Coordination Portal  
**Portal Entry URL:** `http://localhost:8080/`  

---

## 1. User Roles & Portal Access Overview

DonorNexa enforces role-specific login paths to maintain maximum operational security:

| Role | Target Audience | Dedicated Login URL | Landing Dashboard |
| :--- | :--- | :--- | :--- |
| **Public Visitor** | Unauthenticated visitors | `http://localhost:8080/` | Public Homepage & Emergency Board |
| **Donor** | Voluntary blood donors | `http://localhost:8080/login/donor` | `/donor/dashboard` |
| **Hospital** | Hospital coordinators & blood banks | `http://localhost:8080/login/hospital` | `/hospital/dashboard` |
| **Admin** | System administrators & supervisors | `http://localhost:8080/admin/login` | `/admin/dashboard` |

---

## 2. Public Visitor Guide

### 2.1. Public Landing Page & Live Telemetry
1. Open `http://localhost:8080/` in any modern web browser.
2. The homepage displays live platform telemetry updated via background AJAX polling (`/api/public/stats`):
   - Active Emergency Requests
   - Registered Voluntary Donors
   - Units of Blood Coordinated & Fulfilled
   - Verified Partner Hospitals

### 2.2. Public Active Emergencies Board
1. The **Active Emergency Blood Requests** section displays all currently unfulfilled emergency requests (`/api/public/emergencies`).
2. Each emergency card features:
   - Required Blood Group badge (e.g., **O-**, **A+**)
   - Urgency Level indicator (**CRITICAL**, **HIGH**, **MEDIUM**, **LOW**)
   - Target Hospital Name & City
   - Real-time JavaScript countdown timer showing hours and minutes until the deadline.
3. **Patient Privacy Guarantee:** Public emergency cards strictly omit patient names, contact numbers, and clinical notes to protect medical confidentiality.

---

## 3. Voluntary Blood Donor User Guide

### 3.1. Registration & Profile Setup
1. Navigate to `http://localhost:8080/register/donor`.
2. Enter your Full Name, Email, Password, and Contact Phone Number.
3. Select your Province and City from the dynamic cascading dropdowns.
4. Input your Blood Group (e.g., A+, O-, AB+), Date of Birth (must be 18–60 years), Gender, and Body Weight (must be $\ge$ 50.0 kg).
5. Enter your Last Donation Date (leave blank if first-time donor).
6. Submit the form and log in via `/login/donor`.

### 3.2. Profile Photo Upload & Security
1. Go to **My Profile** (`/donor/profile`).
2. Upload your profile photo (JPEG or PNG, max 2 MB).
3. The server inspects the binary magic bytes (`FF D8 FF` for JPG, `89 50 4E 47` for PNG) and saves the photo securely with a randomized UUID filename.

### 3.3. Gamification & Milestone Badges
The donor dashboard showcases earned recognition badges based on verified donation count:
- 🥉 **Bronze Lifesaver:** Awarded upon completing your **1st** verified donation.
- 🥈 **Silver Guardian:** Awarded upon completing your **5th** verified donation.
- 🥇 **Gold Hero:** Awarded upon completing your **10th** verified donation.

### 3.4. Availability Toggle & Medical Cooldown
1. In your dashboard, use the **Emergency Availability Switch** to toggle availability ON or OFF.
2. If you recently donated, the system enforces the platform cooldown (default 90 days), calculating and displaying your exact "Eligible to Donate Again" date.

### 3.5. Responding to Emergency Blood Requests
1. When matched with a hospital request, review the match under **Matching Requests** (`/donor/matches`).
2. Click **Accept** or **Decline**. Acceptance uses row-level database locking to atomically reserve the unit.
3. Once accepted, a secure direct messaging channel with the hospital coordinator opens automatically.

---

## 4. Hospital Coordinator User Guide

### 4.1. Registration & Licence Document Upload
1. Navigate to `http://localhost:8080/register/hospital`.
2. Provide Hospital Name, Medical License Number, Contact Person, Email, and Phone.
3. Attach the official Regulatory License Document (**PDF format only**, max 5 MB). The server validates the `%PDF-` file header.
4. New hospital registrations are placed in `PENDING` verification status until reviewed by an administrator.

### 4.2. Hospital Trust Score & Anti-Misuse Rules
1. Every verified hospital starts with a **Trust Score of 100**.
2. **Anti-Misuse Safeguard:** A hospital may have at most **3 active CRITICAL requests** simultaneously. Attempting to create a 4th will be rejected with an anti-misuse warning.
3. Cancelling an active blood request incurs a **5-point penalty** on the hospital's Trust Score.

### 4.3. Creating an Emergency Blood Request
1. Click **Create Blood Request** (`/hospital/requests/create`).
2. Enter patient details, blood group, required units, urgency level, and deadline.
3. Upon publishing, the matching engine scores compatible donors by blood compatibility, proximity, and cooldown.

### 4.4. Coordination & Contact Privacy
1. Matched donor phone numbers remain masked until the donor accepts the request.
2. Revealing donor contact information logs an official `REVEAL_CONTACT` audit trail entry with coordinator identity and client IP address.

### 4.5. Donation Intake & Inventory Management
1. When a donor completes their donation, record it under **Donations** (`/hospital/donations`).
2. Recording increments the request's fulfilled units, updates the hospital's on-shelf blood inventory with a 35-day expiration threshold, and triggers the donor's medical cooldown.

---

## 5. System Administrator User Guide

### 5.1. Initial Login & Credentials
- **URL:** `http://localhost:8080/admin/login`
- **Default Email:** `admin@donornexa.com`
- **Password:** Provided in `donornexa-admin-credentials.txt` (or password change screen).

### 5.2. Hospital Verification & Licence Review
1. Navigate to **Hospital Verification** (`/admin/hospitals`).
2. Review pending hospital registrations and click **View Licence** to inspect the uploaded PDF document.
3. Click **Approve** to activate the hospital, or click **Reject** with a mandatory rejection reason.
4. Rejection safely deactivates the user account, updates the hospital status to `REJECTED`, and logs the action.

### 5.3. Dynamic Platform Settings
1. Navigate to **System Settings** (`/admin/settings`).
2. The administrator can adjust the platform-wide **Donor Cooldown Period** (default 90 days, minimum 30, maximum 180).
3. Changes immediately take effect across the donor eligibility engine and are logged in the audit trail.

### 5.4. Immutable Audit Trail
1. Navigate to **Audit Logs** (`/admin/audit-logs`).
2. Filter and inspect all administrative actions, recording actor, action enum, target entity, previous value, new value, client IP address, and timestamp.

### 5.5. Analytical Reports & Sanitized CSV Export
1. Navigate to **Reports** (`/admin/reports`) to view dynamic Chart.js dashboards:
   - Weekly Blood Request Volume Trends
   - Blood Group Supply vs Demand Analysis
   - Hospital Fulfillment Rates
2. Export comprehensive CSV reports with automatic formula injection protection (neutralizing `=`, `+`, `-`, `@` characters).
