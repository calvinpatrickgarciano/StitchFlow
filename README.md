
# StitchFlow

Clothing Alteration Request and Order Tracking System

## Project Overview

StitchFlow is a web-based clothing alteration management
system for customers, tailors, and shop administrators.

Increment 3 adds real alteration request submission,
Cloudinary garment-photo storage, staff review, quotations,
and customer quote approval on top of the authentication
and role-based dashboards from earlier increments.

## Technologies Used

- ReactJS
- Vite 5
- Spring Boot 4.1.2
- Spring Security
- Spring Data JPA
- Java 21
- Supabase PostgreSQL
- BCrypt Password Hashing
- Git and GitHub

## Implemented Features

### Increment 1 and 2: Accounts and Security

- Customer registration
- Required-field validation
- Duplicate email prevention
- BCrypt password hashing
- Automatic CUSTOMER role assignment
- Administrator-created Tailor accounts

### Login and Logout
- Email and password authentication
- Secure server-side sessions
- Login error handling
- Logout and session invalidation
- CSRF protection

### Role-Based Dashboards
- Customer Dashboard
- Tailor Dashboard
- Administrator Dashboard
- Role-based navigation
- Protected frontend routes
- Backend role authorization


### Increment 3: Alteration Requests and Quotations
- Customers submit alteration requests with clothing type and instructions.
- Customers upload 1–5 JPEG/PNG garment photos (maximum 5 MB each).
- The backend verifies image content and stores photos in Cloudinary.
- Request records and image URLs are saved in Supabase PostgreSQL.
- Customers view only their own requests; tailors and administrators can review the staff queue.
- Staff open request details and issue a PHP quotation with optional notes.
- A request can have only one quotation.
- Customers can accept or decline a pending quotation exactly once.
- Accepting a quotation creates one order with the initial status `AWAITING_DROP_OFF`.
- Declining a quotation creates no order.

## Project Structure

StitchFlow/
  backend/    Spring Boot REST API
  web/        ReactJS frontend
  README.md   Project documentation

## System Requirements

- Java JDK 21 or newer compatible version
- Node.js 20.11.0 or compatible version
- Maven Wrapper (included)
- Internet connection
- Supabase PostgreSQL project

## Database Configuration

This project uses a Supabase PostgreSQL database.

Create a Supabase project and obtain the Session
pooler connection details.

Set the following environment variables in
PowerShell before starting the backend:

$env:DB_HOST = "YOUR_SUPABASE_HOST"
$env:DB_PORT = "5432"
$env:DB_USER = "YOUR_SUPABASE_USERNAME"
$env:DB_PASSWORD = "YOUR_DATABASE_PASSWORD"

Do not commit database passwords or credentials.

## Initial Administrator Setup

Before starting the application for the first
time, configure:

$env:STITCHFLOW_ADMIN_EMAIL = "YOUR_ADMIN_EMAIL"

$securePassword = Read-Host "Admin password" -AsSecureString
$env:STITCHFLOW_ADMIN_PASSWORD = [System.Net.NetworkCredential]::new("", $securePassword).Password

The password must contain at least 12 characters.

The initial administrator is created only when
no administrator account exists.

## Running the Backend

Open a terminal:

cd backend

Run:

.\mvnw.cmd spring-boot:run

Backend URL:

http://localhost:8080

## Running the Frontend

Open another terminal:

cd web

Install dependencies:

npm install

Start the frontend:

npm run dev

Frontend URL:

http://localhost:5173

## User Roles

### CUSTOMER
- Register and log in
- Access Customer Dashboard
- View account information
- Log out

### TAILOR
- Log in using an administrator-created account
- Access Tailor Dashboard
- View account information
- Log out

### ADMIN
- Access Administrator Dashboard
- Create Tailor accounts
- View account information
- Log out

## Authentication API

POST /api/auth/register
POST /api/auth/login
POST /api/auth/logout
GET  /api/auth/me
GET  /api/auth/csrf

## Protected API Endpoints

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

POST /api/tailor/requests/{id}/quote
POST /api/admin/requests/{id}/quote
POST /api/customer/requests/{id}/quote-decision

## Security

Passwords are stored as BCrypt hashes.

Spring Security manages authentication sessions
and role-based access.

Customers cannot register themselves as
Tailors or Administrators.

## Increment 3 Environment Variables

Configure these server-side environment variables before
starting the backend:

- `CLOUDINARY_CLOUD_NAME`
- `CLOUDINARY_API_KEY`
- `CLOUDINARY_API_SECRET`
- `SPRING_PROFILES_ACTIVE=increment3`

Keep provider secrets out of the frontend and Git repository.

## Current Development Scope

Increment 3 currently implements request submission,
photo storage, staff request review, quotation creation,
customer approval/decline, and initial order creation.
Order progress stages, pickup scheduling, and the complete
notification workflow remain future implementation work.
