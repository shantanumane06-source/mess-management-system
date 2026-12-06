# Smart Mess Management System

A full-stack digital mess management system built with **Java 17, Spring Boot 3, Spring Security (JWT), Spring Data JPA, MySQL 8**, and **React.js + Bootstrap 5 + Chart.js**. Designed to replace traditional paper tiffin registers with digital daily Lunch/Dinner attendance, automated monthly billing, advance credit tracking, PDF/Excel exports, and WhatsApp Business Cloud API payment reminders.

---

## Project Structure

```
e:\messProject
├── database/
│   ├── schema.sql          # MySQL 8.0 schema (users, customers, attendance, payments, monthly_bills, bill_items, whatsapp_notifications, audit_logs, app_settings)
│   └── sample_data.sql     # Optional manual SQL seed script
├── backend/                # Java 17 + Spring Boot 3 Maven project
│   ├── pom.xml
│   └── src/main/java/com/smartmess/
│       ├── config/         # SecurityConfig, JwtTokenProvider, JwtAuthenticationFilter, DataSeeder
│       ├── controller/     # REST Controllers
│       ├── dto/            # Request & Response DTOs
│       ├── entity/         # JPA Entities & Enums
│       ├── exception/      # GlobalExceptionHandler & custom exceptions
│       ├── repository/     # Spring Data JPA Repositories
│       └── service/        # Business logic, PDF (OpenPDF), Excel (Apache POI), WhatsApp Cloud API
└── frontend/               # React.js (Vite) + Bootstrap 5 + Chart.js SPA
    ├── package.json
    ├── vite.config.js
    └── src/
        ├── api/            # Axios client with JWT interceptor
        ├── components/     # Layout, navigation, confirmation modals
        ├── context/        # AuthContext
        └── pages/          # Dashboard, Customers, Add Customer, Attendance, Billing, Payments, WhatsApp, Reports, Settings
```

---

## Prerequisites

- **Java 17+** (`JDK 17`)
- **Apache Maven 3.9+**
- **Node.js 18+** & **npm**
- **MySQL 8.0+** (or use the built-in `h2` Spring profile for zero-setup local evaluation)

---

## 1. Database Setup (MySQL)

1. Ensure MySQL Server is running on `localhost:3306`.
2. Run [schema.sql](file:///e:/messProject/database/schema.sql) in MySQL (or let Hibernate auto-create tables on first boot via `createDatabaseIfNotExist=true`):
   ```sql
   SOURCE e:/messProject/database/schema.sql;
   ```
3. Configure MySQL credentials using environment variables or edit [application.yml](file:///e:/messProject/backend/src/main/resources/application.yml):
   - `DB_HOST` (default: `localhost`)
   - `DB_PORT` (default: `3306`)
   - `DB_NAME` (default: `smart_mess_db`)
   - `DB_USERNAME` (default: `root`)
   - `DB_PASSWORD` (default: `root`)

> **Automatic Sample Data:** On startup, `DataSeeder` automatically creates default login accounts, 7 sample customers, attendance records, and approved bills for the previous month if the database is empty.

---

## 2. Running the Backend (Spring Boot)

### Option A: With MySQL (Default)
```powershell
cd e:\messProject\backend
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_mysql_password"
mvn spring-boot:run
```

### Option B: Quick Standalone Demo (H2 In-Memory Database)
If MySQL is not running yet, you can launch immediately using the `h2` profile:
```powershell
cd e:\messProject\backend
mvn spring-boot:run "-Dspring-boot.run.profiles=h2"
```

The backend runs at **`http://localhost:8080`**.

---

## 3. Running the Frontend (React + Vite + Bootstrap 5)

```powershell
cd e:\messProject\frontend
npm install
npm run dev
```

Open **`http://localhost:5173`** in your browser.

---

## 4. Default Login Credentials

| Role  | Username | Password   | Capabilities |
|-------|----------|------------|--------------|
| OWNER | `owner`  | `owner123` | Full access including Settings, Staff Management, Billing, WhatsApp & Reports |
| STAFF | `staff`  | `staff123` | Daily Attendance, Customers, Billing, Payments, WhatsApp & Reports |

*(You can change passwords and add/disable staff accounts in **Settings**.)*

---

## 5. WhatsApp Business Cloud API Setup

By default, WhatsApp reminders run in **`SIMULATION`** mode so you can preview, approve bills, send reminders, and verify delivery logs safely without external API credentials.

To enable **`LIVE`** sending via Meta's WhatsApp Cloud API:
1. Go to **Settings** in the web app (logged in as Owner).
2. Switch **WhatsApp Mode** to `LIVE`.
3. Enter your **WhatsApp Phone Number ID** and **Bearer Access Token** from the Meta Developer Portal.
4. Choose whether to send direct text messages or use your approved Meta template (`mess_monthly_bill_reminder`).

---

## 6. Running Automated Tests

```powershell
cd e:\messProject\backend
mvn test
```

The integration test suite verifies customer registration, lunch/dinner attendance + correction audit logs, monthly billing calculation, historical tiffin price preservation, advance credit application without double-deduction, payment recording, WhatsApp approval gating & duplicate prevention, and PDF/Excel generation.
