# Community Volunteer Registration System

A full-stack community volunteering platform built with **Java 17**, **Spring Boot 3.4**, **Spring MVC + Thymeleaf**, **Spring Security**, **Spring Data JPA (Hibernate)**, **MySQL**, **Bootstrap 5**, **Chart.js**, and **OpenPDF**.

---

## Tech Stack
- **Backend:** Java 17, Spring Boot 3.4.3, Spring Web, Spring Data JPA, Spring Security (BCrypt, role-based access), Spring Validation, Spring Mail, Spring Scheduling
- **Database:** MySQL 8+ (with `schema.sql` and `data.sql`) + H2 in-memory profile for quick local testing
- **Frontend:** Thymeleaf, Bootstrap 5, Bootstrap Icons, Chart.js 4
- **PDF & Utilities:** OpenPDF 2.0.3, Lombok, ModelMapper
- **Testing:** JUnit 5, Mockito, Spring Boot Test, Spring Security Test

---

## Roles & Capabilities
1. **VOLUNTEER (`/volunteer/**`):** Register/login, manage profile & password, browse/search/filter events, register or cancel before event start, view dashboard (upcoming events, completed activities, attendance records, verified hours), view/download PDF certificates, manage in-app notifications.
2. **COORDINATOR (`/coordinator/**`):** View only assigned events, inspect registered volunteers, update event details & progress status (`UPCOMING` → `ONGOING` → `COMPLETED`), mark attendance, and submit verified hours.
3. **ADMIN (`/admin/**`):** Manage volunteers and coordinators (create coordinators, activate/deactivate accounts), CRUD events (deletion blocked if registrations exist; cancel instead), approve/reject registrations, view Chart.js analytics dashboard, and export Volunteer Participation & Event-wise CSV reports.

---

## Setup & Running Locally

### Option 1: Quick Start with H2 In-Memory Database
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```
- App URL: `http://localhost:8080`
- H2 Console: `http://localhost:8080/h2-console` (JDBC URL: `jdbc:h2:mem:volunteer_db`, User: `sa`, Password: empty)

### Option 2: Run with MySQL
1. Create a MySQL database (or let `createDatabaseIfNotExist=true` create `volunteer_db`).
2. Configure environment variables:
   ```bash
   export DB_URL="jdbc:mysql://localhost:3306/volunteer_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
   export DB_USERNAME="root"
   export DB_PASSWORD="your_mysql_password"
   export SQL_INIT_MODE="always" # set to 'never' after initial seed
   ```
3. (Optional) Enable SMTP email notifications:
   ```bash
   export MAIL_ENABLED="true"
   export MAIL_HOST="smtp.gmail.com"
   export MAIL_PORT="587"
   export MAIL_USERNAME="your_email@gmail.com"
   export MAIL_PASSWORD="your_app_password"
   ```
4. Start the application:
   ```bash
   mvn spring-boot:run
   ```

---

## Default Seeded Credentials

| Role | Email | Password | Source |
|---|---|---|---|
| **Admin** | `admin@example.com` | `Admin@123` | `DataInitializer` (`CommandLineRunner`) |
| **Coordinator 1** | `coordinator@example.com` | `Password@123` | `data.sql` |
| **Coordinator 2** | `coordinator2@example.com` | `Password@123` | `data.sql` |
| **Volunteer 1** | `volunteer1@example.com` | `Password@123` | `data.sql` |
| **Volunteer 2** | `volunteer2@example.com` | `Password@123` | `data.sql` |

---

## ER Diagram Description

```
users (1) ────────< (N) events [coordinator_id]
  │                      │
  │ (1)                  │ (1)
  ▼                      ▼
registrations (N) ───────┘  [unique(volunteer_id, event_id)]
  │
  │ (1)
  ▼
attendance (0..1) [unique(registration_id), marked_by_id -> users.id]

users (1) ──< certificates (N) >── (1) events  [unique(volunteer_id, event_id), unique(certificate_number)]
users (1) ──< notifications (N)
```

- **users**: `id`, `name`, `email` (unique), `password` (BCrypt), `phone`, `address`, `role`, `active`, `created_at`
- **events**: `id`, `name`, `description`, `category`, `event_date`, `start_time`, `end_time`, `location`, `max_capacity`, `status`, `coordinator_id` (FK → `users.id`), `duration_hours`
- **registrations**: `id`, `volunteer_id` (FK → `users.id`), `event_id` (FK → `events.id`), `status`, `registered_at`
- **attendance**: `id`, `registration_id` (FK → `registrations.id`), `present`, `hours_completed`, `marked_by_id` (FK → `users.id`), `marked_at`
- **certificates**: `id`, `volunteer_id` (FK → `users.id`), `event_id` (FK → `events.id`), `certificate_number` (unique), `issued_date`, `hours`
- **notifications**: `id`, `user_id` (FK → `users.id`), `message`, `type`, `is_read`, `created_at`

---

## Running Tests
```bash
mvn test
```
Tests are organized into:
- `src/test/java/com/community/volunteer/unit/` — JUnit 5 + Mockito service-layer unit tests (`RegistrationServiceImplUnitTest`, `CoordinatorServiceImplUnitTest`)
- `src/test/java/com/community/volunteer/integration/` — Spring Boot + H2 + MockMvc integration, business rule, security audit, and end-to-end tests (`SecurityAuthIntegrationTest`, `EventSearchCrudIntegrationTest`, `RegistrationDashboardIntegrationTest`, `CoordinatorAttendanceIntegrationTest`, `AdminDashboardReportsIntegrationTest`, `CertificateNotificationIntegrationTest`, `ErrorHandlingIntegrationTest`, `BusinessRulesIntegrationTest`, `SecurityAuditIntegrationTest`, `EndToEndFlowIntegrationTest`)

---

## Project Structure
See [PROJECT_STRUCTURE.md](PROJECT_STRUCTURE.md) for the complete directory tree, layered package responsibilities, and route map.

---

## Screenshots
> Add rendered UI screenshots here after launching locally:
- **Home & Event Search:** `docs/screenshots/events-search.png`
- **Volunteer Dashboard:** `docs/screenshots/volunteer-dashboard.png`
- **Coordinator Attendance Panel:** `docs/screenshots/coordinator-attendance.png`
- **Admin Dashboard & Chart.js Analytics:** `docs/screenshots/admin-dashboard.png`
- **Generated PDF Certificate:** `docs/screenshots/certificate-pdf.png`
