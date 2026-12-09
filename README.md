# StitchFlow

**Clothing Alteration Request and Order Tracking System**

## Project Overview

StitchFlow is a web-based clothing alteration management system for customers, tailors, and shop administrators.

- **Increment 1:** Customer registration, authentication, secure sessions, roles, and dashboards.
- **Increment 2:** Profile management, password changes, and password recovery through Gmail SMTP.
- **Increment 3:** Alteration request submission, Cloudinary garment-photo storage, staff review, quotations, and customer quotation decisions.
- **Project Hardening:** Input validation, consistent API errors, frontend reliability, security response improvements, Cloudinary timeouts, and automated backend testing.

## Technologies Used

- ReactJS and Vite 5 (frontend)
- Spring Boot 4.1.2 and Java 21 (backend REST API)
- Spring Security, Spring Data JPA, and Jakarta Bean Validation
- Supabase PostgreSQL (application database)
- BCrypt password hashing
- Cloudinary (garment image storage)
- Gmail SMTP (password-reset messages)
- JUnit, MockMvc, Mockito, and H2 (automated backend tests)
- Git and GitHub

## Implemented Features

### Increments 1 and 2: Accounts and Security

- Customer registration with input validation and duplicate-email prevention.
- BCrypt password hashing and automatic `CUSTOMER` role assignment.
- Administrator-created Tailor accounts.
- Email/password login, secure server-side sessions, and logout/session invalidation.
- CSRF protection, protected frontend routes, and backend role authorization.
- Customer, Tailor, and Administrator dashboards.
- View and edit profile information; reauthentication after an email change.
- Change a password after verifying the existing password.
- Request and redeem a password-reset link sent through Gmail SMTP. Reset tokens expire after 30 minutes and can be used only once.

### Increment 3: Alteration Requests and Quotations

- Customers submit alteration requests with clothing type and instructions.
- Customers upload 1–5 JPEG/PNG garment photos (maximum 5 MB per image).
- The backend checks image content before uploading photos to Cloudinary.
- Request records, image references, quotations, and orders are stored in Supabase PostgreSQL.
- Customers can access only their own alteration requests; Tailors and Administrators can review the staff request queue.
- Staff can open request details and issue a single quotation, priced in Philippine pesos (PHP), with optional notes.
- Customers accept or decline a pending quotation once.
- Accepting a quotation creates one alteration order with initial status `AWAITING_DROP_OFF`; declining creates no order.

### Project Hardening

- Jakarta Bean Validation for request DTOs, including required fields and length limits.
- Global `@RestControllerAdvice` returning consistent JSON API errors.
- Standardized JSON responses for authentication failures (`401`) and denied access (`403`).
- Improved frontend error messages, session-expiry handling, and duplicate-action safeguards.
- Custom frontend `404` page and corrected alteration-request list handling.
- Restricted local-development CORS origins and maintained CSRF protection.
- Database uniqueness constraints for quotations/orders and transactional workflow checks.
- Cloudinary network connection timeout of 10 seconds and read timeout of 30 seconds.
- External integration failure handling and cleanup attempts for failed image workflows.
- Automated tests covering success, validation, authorization, ownership, and simulated external-service failures.

## Project Structure

```text
StitchFlow/
├── backend/                 Spring Boot REST API and automated tests
│   └── src/test/            JUnit, MockMvc, Mockito, and H2 test setup
├── web/                     React/Vite frontend
├── docs/                    Increment reports and hardening documentation
└── README.md                Project setup and verification instructions
```

## System Requirements

- Java Development Kit **21**
- Node.js and npm compatible with Vite 5 (Node.js 20.11 or newer in the supported Node 20 series, or another supported version)
- Maven Wrapper (included as `backend/mvnw.cmd`)
- A Supabase PostgreSQL project for application runtime
- Cloudinary account for garment photos
- Gmail account with an App Password for password recovery
- Internet connection for the application's external services

The commands below use **Windows PowerShell**. Run backend commands from the `backend` directory and frontend commands from the `web` directory.

## Database Configuration

StitchFlow uses Supabase PostgreSQL. Obtain the connection hostname, port, and username from your Supabase project's database connection settings (for example, its session-pooler connection details).

In the **same PowerShell terminal where you will start Spring Boot**, set:

```powershell
$env:DB_HOST = "YOUR_SUPABASE_DATABASE_HOST"
$env:DB_PORT = "5432"  # Replace if Supabase provides a different port
$env:DB_USER = "YOUR_SUPABASE_DATABASE_USERNAME"

$dbPassword = Read-Host "Supabase database password" -AsSecureString
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new("", $dbPassword).Password

$env:SPRING_PROFILES_ACTIVE = "increment3"
```

Enter only the hostname for `DB_HOST` (not `https://` or a complete JDBC URL). Do not commit passwords or credentials.

## Cloudinary Configuration

Configure the Cloudinary cloud name, API key, and API secret in the **backend terminal**:

```powershell
$env:CLOUDINARY_CLOUD_NAME = "YOUR_CLOUDINARY_CLOUD_NAME"
$env:CLOUDINARY_API_KEY = "YOUR_CLOUDINARY_API_KEY"

$cloudinarySecret = Read-Host "Cloudinary API secret" -AsSecureString
$env:CLOUDINARY_API_SECRET = [System.Net.NetworkCredential]::new("", $cloudinarySecret).Password
```

The backend uploads garment photos to Cloudinary. Connection and read timeouts help prevent stalled upload requests. Provider failures should be handled without disclosing credentials.

## Gmail SMTP Configuration

Password recovery uses Gmail SMTP. Configure the Gmail sender address and its **Google App Password** in the **backend terminal**:

```powershell
$env:GMAIL_ADDRESS = "YOUR_GMAIL_ADDRESS"

$gmailPassword = Read-Host "Gmail App Password" -AsSecureString
$env:GMAIL_APP_PASSWORD = [System.Net.NetworkCredential]::new("", $gmailPassword).Password

$env:STITCHFLOW_FRONTEND_URL = "http://localhost:5173"
```

Use an App Password rather than your normal Gmail account password. The password-reset email contains a link pointing to `STITCHFLOW_FRONTEND_URL`. With `localhost`, the link is intended for the machine hosting the frontend.

## Initial Administrator Setup

Only for initial setup, before starting the application for the first time:

```powershell
$env:STITCHFLOW_ADMIN_EMAIL = "YOUR_ADMIN_EMAIL"

$adminPassword = Read-Host "Initial administrator password" -AsSecureString
$env:STITCHFLOW_ADMIN_PASSWORD = [System.Net.NetworkCredential]::new("", $adminPassword).Password
```

The initial administrator password must contain at least 12 characters. The backend creates the administrator only if no administrator account exists.

## Running the Backend

After configuring the environment variables **in that terminal**, navigate from the repository root and run:

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Backend address: `http://localhost:8080`

Run the command from the repository root. Keep the terminal running. Ensure port `8080` is not already occupied by another Spring Boot instance.

## Running the Frontend

Open a **separate PowerShell terminal**, starting from the repository root:

```powershell
cd web
npm.cmd install
npm.cmd run dev
```

Frontend address: `http://localhost:5173`

If using a different backend URL, set `VITE_API_URL` in the frontend terminal **before** launching Vite; the application otherwise uses `http://localhost:8080`.

## User Roles

| Role | Available actions |
|---|---|
| `CUSTOMER` | Register, log in, manage own profile/password, submit and view own alteration requests, decide on quotations, log out. |
| `TAILOR` | Log in with an administrator-created account, view the Tailor dashboard and request queue, issue quotations, manage own profile/password, log out. |
| `ADMIN` | Access the Administrator dashboard, create Tailor accounts, review alteration requests, issue quotations, manage own profile/password, log out. |

## Authentication and Profile API

```text
POST /api/auth/register
POST /api/auth/login
POST /api/auth/logout
GET  /api/auth/me
GET  /api/auth/csrf
POST /api/auth/forgot-password
POST /api/auth/reset-password
GET  /api/profile
PUT  /api/profile
POST /api/profile/change-password
```

## Protected API Endpoints

```text
GET  /api/customer/dashboard
GET  /api/tailor/dashboard
GET  /api/admin/dashboard
POST /api/admin/staff

POST /api/customer/requests
GET  /api/customer/requests
GET  /api/customer/requests/{id}
GET  /api/tailor/requests
GET  /api/tailor/requests/{id}
GET  /api/admin/requests
GET  /api/admin/requests/{id}

POST /api/tailor/requests/{requestId}/quote
POST /api/admin/requests/{requestId}/quote
POST /api/customer/requests/{requestId}/quote-decision
```

Protected write operations use the session cookie and CSRF token. The frontend obtains its token through `GET /api/auth/csrf` and sends it with applicable requests.

## Security

- Passwords are stored as BCrypt hashes, not plaintext.
- Spring Security manages session-based authentication and role authorization.
- Public account registration assigns `CUSTOMER`; Tailor accounts are created by an Administrator.
- Server-side authorization prevents Customers from using Tailor/Admin endpoints.
- Ownership checks prevent Customers from retrieving other Customers' request details.
- Input validation rejects invalid or missing fields.
- API error responses use JSON with fields such as `timestamp`, `status`, `error`, `message`, `path`, and `fieldErrors`.
- Restricted CORS permits the local Vite development origins used by the application.
- Credentials belong in backend environment variables, not in Git, screenshots, or frontend source code.

## Automated Backend Tests

The automated suite runs using **H2 in-memory PostgreSQL-compatibility mode** from `backend/src/test/resources/application.properties`. It does **not** write to the live Supabase database. Cloudinary image storage and the Gmail sender are mocked in the feature tests; tests make no real image uploads or email deliveries.

To run the complete suite on Windows PowerShell, starting from the repository root:

```powershell
cd backend
.\mvnw.cmd clean test
```

The suite contains **12 tests** (1 application-context test and 11 core-feature tests) covering:

1. Successful Customer registration and BCrypt hashing (`201`).
2. Invalid email registration (`400`).
3. Duplicate email registration (`409`).
4. Unauthenticated access to a protected endpoint (`401`).
5. Customer access to an Admin-only endpoint (`403`).
6. Access to another Customer's alteration request (`404`).
7. Invalid alteration request (`400`).
8. Successful alteration request with mocked Cloudinary upload (`201`).
9. Simulated Cloudinary upload failure (`502`) without saving a request.
10. Repeated quotation acceptance (`409`).
11. Simulated Gmail outage with account-privacy behavior and cleanup of the reset token.
12. Spring application context startup.

**Latest local verification (December 9, 2026, on `develop`):** 12 tests run, 0 failures, 0 errors, `BUILD SUCCESS`. A simulated Gmail outage may appear in the test log as an expected application error message; the test still passes.

## Frontend Production Build

From the repository root:

```powershell
cd web
npm.cmd install
npm.cmd run build
```

**Latest local verification (December 9, 2026, on `develop`):** Vite production build succeeded (41 modules transformed). The generated `dist/` directory contains the production frontend assets.

## Hardening Pull Requests

The hardening workflow uses `develop` as the integration branch. Three feature branches were merged separately into `develop`:

| PR | Branch | Scope |
|---|---|---|
| [#3 — Validation and error handling](https://github.com/calvinpatrickgarciano/StitchFlow/pull/3) | `hardening/validation-errors` | Request Bean Validation, global API error format, frontend error handling, expired-session response, duplicate-submission guards, 404 page, and request-list fix. |
| [#4 — Security and integrations](https://github.com/calvinpatrickgarciano/StitchFlow/pull/4) | `hardening/security-integrations` | Structured authentication/authorization errors and Cloudinary upload timeouts. |
| [#5 — Automated tests](https://github.com/calvinpatrickgarciano/StitchFlow/pull/5) | `test/core-feature-tests` | 11 new Spring Boot tests for core workflows, security, data ownership, and provider failures. |

Repository: https://github.com/calvinpatrickgarciano/StitchFlow

The final merge from `develop` into `main` is a separate submission step after final documentation is committed and reviewed.

## Documentation

The `docs/` folder currently contains:

- `Increment-2-Completion-Report.pdf`
- `Increment-3-Completion-Report.pdf`

The Project Hardening Report will be added after completion using the IT342 official report template.

## Current Development Scope and Limitations

StitchFlow implements registration, secure login, account/profile management, password recovery, garment alteration requests, photo storage, staff quotations, customer quotation decisions, and initial order creation.

Further order progression, pickup scheduling, and a complete notification workflow are **not yet implemented** and remain outside the hardening scope. External-service availability still depends on the configured providers and network connectivity; the automated tests simulate service failures rather than testing live provider uptime.
