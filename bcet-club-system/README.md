# BCET Club & Event Management System

A full-stack Spring Boot 3.4 web portal built for **Bengal College of Engineering and Technology (BCET), Durgapur** enabling students to discover campus clubs and events, register online, check in via QR or Club Head attendance sheets, and download authentic A4 landscape PDF certificates verified publicly via QR code.

---

## Tech Stack
- **Backend:** Java 17+, Spring Boot 3.4.3, Spring MVC, Spring Data JPA (Hibernate), Spring Security (BCrypt, Role-Based Access Control), Spring Validation, Spring Mail, `@Scheduled` Reminders
- **Database:** MySQL (`schema.sql` & `data.sql`) + H2 in-memory quick-run profile (`h2`)
- **Frontend:** Thymeleaf, Bootstrap 5, Bootstrap Icons, Chart.js 4
- **PDF & QR Generation:** OpenPDF (A4 Landscape certificates) & ZXing (Check-in QR & Verification QR)
- **Utilities & Testing:** Lombok, ModelMapper, JUnit 5, Mockito, Spring Security Test & MockMvc

---

## Campus Clubs Seeded at Launch
1. **Robonixx** (`ROBO`) — Robotics & Embedded Systems
2. **GDG on BCET** (`GDG`) — Google Developer Groups on Campus
3. **Cyber Cell** (`CYBER`) — Cybersecurity & CTF Society
4. **Code Vision** (`CODE`) — Competitive Programming & Hackathons
5. **NSS** (`NSS`) — National Service Scheme BCET Unit

Additional clubs can be added and managed dynamically by the Super Admin.

---

## User Roles & Capabilities

### 1. `SUPER_ADMIN` (College Administrator)
- Create, edit, activate/deactivate clubs with logo uploads (`/admin/clubs`)
- Assign or remove Club Heads per club (`/admin/clubs/{id}/heads`)
- View, activate, and deactivate BCET student accounts (`/admin/students`)
- Create, edit, complete, publish certificates, or cancel any club event (`/admin/events`)
- Approve or reject registrations across all clubs (`/admin/registrations`)
- Configure certificate branding (college name, logo, Principal & Faculty Coordinator signatories and signature images) (`/admin/certificate-settings`)
- View college-wide KPI metrics and Chart.js charts (events per club, monthly participation, department-wise participation) (`/admin/dashboard`)
- Export CSV reports for clubs, events, and student participation history (`/admin/reports`)

### 2. `CLUB_HEAD` (Club Coordinator)
- Scoped strictly via ownership checks to events belonging to clubs they lead
- Create, update, start (`ONGOING`), complete (`COMPLETED`), or cancel their club's events (`/club-head/events`)
- Approve/reject registrations, display event QR self-check-in code, mark batch attendance, publish certificates, and export participant CSV (`/club-head/events/{id}/manage`)
- View club-level registration and attendance dashboard (`/club-head/dashboard`)

### 3. `STUDENT` (BCET Student)
- Self-register with BCET roll number, department (`CSE`, `IT`, `ECE`, `EE`, `ME`, `CE`, etc.), year, section, phone, and optional domain restriction (`ALLOWED_EMAIL_DOMAIN`)
- Discover events with club, category, date range, availability, and keyword filters + pagination (`/events`)
- Register, track approval status, cancel before start, self check-in via QR (`/student/checkin`), and manage profile / password (`/profile`, `/forgot-password`)
- View dashboard counters (`attendedCount`, `upcomingCount`, `certificatesCount`), activity timeline, and in-app notifications (`/student/dashboard`, `/notifications`)
- View and download A4 landscape participation certificate PDFs (`/student/certificates`)
- Anyone (no login required) can verify any certificate via `/verify/{certificateNumber}`

---

## Default Credentials (`h2` Profile & Sample `data.sql`)

| Role | Email | Password | Notes |
|---|---|---|---|
| **Super Admin** | `superadmin@bcetdgp.ac.in` | `Admin@123` (H2 default; set `DEFAULT_ADMIN_PASSWORD` in MySQL) | Seeded by `DataInitializer` |
| **Club Head (Robonixx)** | `robonixx.head@bcetdgp.ac.in` | `Password@123` | Assigned to `ROBO` |
| **Club Head (GDG on BCET)** | `gdg.head@bcetdgp.ac.in` | `Password@123` | Assigned to `GDG` |
| **Student 1** | `student1@bcetdgp.ac.in` | `Password@123` | Has sample earned certificate `BCET-CODE-2026-0001` |
| **Student 2** | `student2@bcetdgp.ac.in` | `Password@123` | Active student account |

---

## Setup & Running Locally

### Option A: Quick Run with H2 In-Memory Database
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=h2 -Dspring-boot.run.arguments=--server.port=8091
```
Open `http://localhost:8091`.

> If your system default JDK is older than 17, pass `JAVA_HOME`:
> `JAVA_HOME=/opt/homebrew/opt/openjdk@21 mvn spring-boot:run -Dspring-boot.run.profiles=h2 -Dspring-boot.run.arguments=--server.port=8091`

### Option B: Run with MySQL
1. Export database & admin credentials via environment variables (nothing is hardcoded in `application.properties`):
   ```bash
   export DB_USERNAME=root
   export DB_PASSWORD=your_mysql_password
   export DEFAULT_ADMIN_PASSWORD=YourStrongAdminPassword
   export SQL_INIT_MODE=always
   # Optional SMTP email notifications & domain restriction:
   # export MAIL_ENABLED=true MAIL_USERNAME=your@gmail.com MAIL_PASSWORD=app_password
   # export ALLOWED_EMAIL_DOMAIN=bcetdgp.ac.in
   ```
2. Optionally initialize schema manually with `src/main/resources/schema.sql`, or let Hibernate `ddl-auto=update` + `data.sql` (`SQL_INIT_MODE=always`) seed it on first startup.
3. Run:
   ```bash
   mvn spring-boot:run
   ```

---

## Running the Test Suite
Run all unit tests (JUnit 5 + Mockito) and integration/MockMvc security tests:
```bash
mvn -B test
```

---

## ER Diagram Description

- **`users`** (`id`, `name`, `email` UNIQUE, `password`, `phone`, `roll_number` UNIQUE, `department`, `academic_year`, `section`, `role`, `active`, `created_at`)
- **`clubs`** (`id`, `name` UNIQUE, `code` UNIQUE, `description`, `logo_path`, `contact_email`, `active`, `created_at`)
- **`club_memberships`** (`id`, `user_id` FK -> `users`, `club_id` FK -> `clubs`, `position`, `assigned_at`; UNIQUE `(user_id, club_id)`) — maps Club Heads (`CLUB_HEAD`) and members (`MEMBER`) cleanly to clubs.
- **`events`** (`id`, `title`, `description`, `club_id` FK -> `clubs`, `category`, `event_date`, `start_time`, `end_time`, `venue`, `max_capacity`, `registration_deadline`, `poster_path`, `status`, `certificate_enabled`, `auto_approve`, `qr_checkin_token`, `created_by_id` FK -> `users`, `created_at`)
- **`registrations`** (`id`, `student_id` FK -> `users`, `event_id` FK -> `events`, `status`, `registered_at`; UNIQUE `(student_id, event_id)`)
- **`attendance`** (`id`, `registration_id` FK -> `registrations` UNIQUE, `present`, `marked_by_id` FK -> `users`, `marked_at`)
- **`certificates`** (`id`, `student_id` FK -> `users`, `event_id` FK -> `events`, `certificate_number` UNIQUE, `issued_date`, `verification_code` UNIQUE; UNIQUE `(student_id, event_id)`)
- **`notifications`** (`id`, `user_id` FK -> `users`, `message`, `type`, `is_read`, `created_at`)
- **`certificate_config`** (`id`, `college_name`, `college_logo_path`, `principal_name`, `principal_title`, `principal_signature_path`, `coordinator_name`, `coordinator_title`, `coordinator_signature_path`, `updated_at`)
- **`password_reset_tokens`** (`id`, `token` UNIQUE, `user_id` FK -> `users`, `expires_at`, `used`)
