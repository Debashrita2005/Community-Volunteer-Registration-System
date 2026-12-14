<div align="center">

# Community Volunteer Registration System

**Bengal College of Engineering and Technology (BCET), Durgapur** — Official Club & Event Management Portal.

One portal where students discover clubs, register for events and volunteer drives, get attendance recorded, and download certificates that anyone can verify with a QR scan.

[![Live Demo](https://img.shields.io/badge/Live%20Demo-Railway-6f42c1?style=for-the-badge)](https://community-volunteer-registration-system-production.up.railway.app/)
![Java](https://img.shields.io/badge/Java-17-ED8B00?style=flat-square&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4.3-6DB33F?style=flat-square&logo=springboot&logoColor=white)
![Spring Security](https://img.shields.io/badge/Spring%20Security-6-6DB33F?style=flat-square&logo=springsecurity&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8-4479A1?style=flat-square&logo=mysql&logoColor=white)
![Tests](https://img.shields.io/badge/Tests-44%20passing-2ea44f?style=flat-square)

🌐 **Live Demo:** [https://community-volunteer-registration-system-production.up.railway.app/](https://community-volunteer-registration-system-production.up.railway.app/)

</div>

---

## Overview

The **Community Volunteer Registration System** is a full-stack web application built with **Java 17, Spring Boot 3, Spring Security, Spring Data JPA, Thymeleaf, and MySQL**. It provides a unified portal for BCET students to discover official campus clubs (**Robonixx**, **GDG on BCET**, **Cyber Cell**, **Code Vision**, **NSS**), register for events, track attendance, and download QR-verified PDF participation certificates.

It serves three kinds of users (**Students**, **Club Heads** and a **Super Admin**), and each gets a dashboard built for their job.

---

## The Problem and Our Solution

| Problem on campus today | How this system addresses it |
| :--- | :--- |
| Events are announced on scattered chat groups and posters, so students miss them | A single public directory of clubs and events with live seat availability |
| Sign-ups run on paper or ad-hoc forms with duplicate entries and no capacity control | Registration rules enforced in code: duplicates, deadlines and capacity |
| Attendance is taken on paper and certificates are typed by hand | Manual or QR check-in, with PDF certificates generated automatically for present participants |
| Certificates can be forged | Every certificate carries a unique number and QR code, checked on a public `/verify` page |
| Clubs report to the college manually | Role-based dashboards, Chart.js analytics and CSV exports |

---

## Key Features

- **Official BCET Clubs Directory**: Showcases **Robonixx**, **GDG on BCET**, **Cyber Cell**, **Code Vision**, and **NSS** with official logos, descriptions, and dynamic event visibility.
- **Role-Based Access Control (RBAC)**:
  - **Student**: Sign up/sign in with college details, browse clubs & events, register or cancel, track attendance, submit event/club proposals, and download PDF certificates.
  - **Club Head**: Manage their club's events, approve/reject registrations, mark attendance (manual or QR check-in), mark events completed, and export participant CSVs.
  - **Super Admin**: Manage clubs, assign Club Heads, host/manage any event, approve/reject student proposals, manage students, configure certificate branding, view Chart.js analytics, and export college-wide CSV reports.
- **Host an Event & Poster Upload**: Supports multi-day events (`dateFrom` / `dateTo`), online/offline mode, optional external registration form links, seat capacity limits, and validated poster uploads (JPG/PNG/WEBP, max 2 MB) with live preview.
- **Automated Registration & Attendance Rules**: Prevents duplicate registrations, enforces capacity and deadline checks, supports auto/manual approval, and triggers in-app notifications & scheduled reminders.
- **Student Event & Club Proposals**: Students can request new events or clubs, which are reviewed and approved/rejected by the Super Admin before going live.
- **Certificates & Public QR Verification**: Generates A4 landscape PDF certificates (OpenPDF) with embedded QR codes (ZXing) and a public `/verify/{certificateNumber}` endpoint for instant authenticity checks.
- **CSV Reports & Injection Protection**: Exports UTF-8 with BOM CSVs (Apache Commons CSV) for Excel compatibility with formula-injection protection and role-based download restrictions.
- **Security & Performance**: BCrypt password hashing, CSRF protection, IDOR prevention, Thymeleaf template caching, GZIP compression, and browser asset caching.
- **UI/UX**: Apple-inspired Maroon & Beige theme with responsive Bootstrap 5 layout, bold single-line navigation, and password visibility toggles.

### Event categories

`Workshop` · `Hackathon` · `Seminar` · `Competition` · `Social Service` · `Cultural` · `Other`

The **Social Service** category, together with the **NSS** unit, covers community drives such as blood donation and outreach events.

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Backend** | Java 17, Spring Boot 3.4.3, Spring Web (MVC), Spring Validation |
| **Security & Auth** | Spring Security 6, BCrypt Password Hashing, Role-Based Redirects |
| **Database** | Spring Data JPA (Hibernate), MySQL 8 (Production), H2 (Local Dev) |
| **Frontend** | Thymeleaf, Bootstrap 5.3.3, Bootstrap Icons, Chart.js 4.4.3, Plus Jakarta Sans, Custom CSS (`app.css`) |
| **Documents & Exports** | OpenPDF 2.0.3 (Certificates), ZXing 3.5.3 (QR Codes), Apache Commons CSV 1.12.0 (Reports) |
| **Utilities** | Lombok, ModelMapper 3.2.1, Spring Mail (optional SMTP notifications) |
| **Testing** | JUnit 5, Spring Boot Test, MockMvc, Spring Security Test |
| **Deployment** | Railway (App + MySQL), Maven |

---

## Website User Flow Diagram

```mermaid
flowchart LR
    A["Home & Clubs"] --> B{"User Action"}
    B -->|Browse| C["Club Events & Details"]
    B -->|Verify| D["QR Certificate Check"]
    B -->|Sign In| E["Auth Portal"]

    E -->|STUDENT| F["Student Dashboard"]
    F --> F1["Register / Cancel"]
    F --> F2["Request Event / Club"]
    F --> F3["PDF Certificate"]

    E -->|CLUB_HEAD| G["Club Head Dashboard"]
    G --> G1["Manage Club Events"]
    G --> G2["Approve / Reject"]
    G --> G3["Attendance & Complete"]
    G --> G4["Export Club CSV"]

    E -->|SUPER_ADMIN| H["Super Admin Dashboard"]
    H --> H1["Clubs & Heads"]
    H --> H2["Host & Manage Events"]
    H --> H3["Review Proposals"]
    H --> H4["Analytics & CSV"]
```

---

## Technical Architecture Diagram

```mermaid
flowchart TD
    UI["Frontend: Thymeleaf + Bootstrap 5 + Chart.js"]
    SEC["Auth & Security: Spring Security 6 + BCrypt"]
    CTRL["Backend: Spring MVC Controllers & Services"]
    UTIL["Documents: OpenPDF + ZXing QR + OpenCSV"]
    DB[("Database: MySQL (Prod) / H2 (Local)")]

    UI -->|HTTPS| SEC
    SEC -->|Authenticated| CTRL
    CTRL --> UTIL
    CTRL -->|Spring Data JPA| DB
```

---

## Structural Codebase Flow

```mermaid
flowchart TD
    ROOT["Repository Root (pom.xml)"]
    ROOT --> AUTH["auth/ — SecurityConfig, CustomUserDetailsService, AuthController, Config"]
    ROOT --> BACK["backend/ — Controllers, Services, Repositories, Entities, DTOs, Utils"]
    ROOT --> FRONT["frontend/ — Thymeleaf Templates, CSS, Club Logos"]
    ROOT --> DB["database/ — application.properties, schema.sql, data.sql"]
    ROOT --> TEST["tests/ — JUnit 5 & MockMvc Test Suites"]
```

---

## Data Model

```mermaid
erDiagram
    USER ||--o{ REGISTRATION : makes
    EVENT ||--o{ REGISTRATION : receives
    REGISTRATION ||--o| ATTENDANCE : "has"
    USER ||--o{ CERTIFICATE : earns
    EVENT ||--o{ CERTIFICATE : issues
    CLUB ||--o{ EVENT : hosts
    CLUB ||--o{ CLUB_MEMBERSHIP : has
    USER ||--o{ CLUB_MEMBERSHIP : holds
    USER ||--o{ NOTIFICATION : receives
    USER ||--o{ PROPOSAL_REQUEST : submits
    USER ||--o{ PASSWORD_RESET_TOKEN : requests

    USER {
        string name
        string email
        string rollNumber
        enum department
        enum role "STUDENT, CLUB_HEAD, SUPER_ADMIN"
    }
    EVENT {
        string title
        enum category
        date dateFrom
        date dateTo
        int maxCapacity
        datetime registrationDeadline
        enum status "UPCOMING, ONGOING, COMPLETED, CANCELLED"
        boolean autoApprove
        boolean certificateEnabled
        string qrCheckInToken
    }
    REGISTRATION {
        enum status "PENDING, APPROVED, REJECTED, CANCELLED"
        datetime registeredAt
    }
    ATTENDANCE {
        boolean present
        datetime markedAt
    }
    CERTIFICATE {
        string certificateNumber
        string verificationCode
        date issuedDate
    }
```

Supporting tables: `certificate_config` (college name, logo, principal and coordinator names, titles and signatures) and `proposal_requests` (event requests and club-formation requests with admin remarks).

---

## How It Works: Event Lifecycle and Business Rules

**1. Host.** A Club Head or the Super Admin creates an event with dates, venue, mode, capacity, deadline, approval mode and an optional poster. Each event gets its own random QR check-in token.

**2. Register.** A student registers. The service checks, in order, that:
- the account is an active student account;
- the club is active;
- the event is `UPCOMING` and not in the past;
- the registration deadline has not passed;
- the student is not already registered, and has not been rejected earlier for the same event;
- seats are still available.

Registration is approved automatically or goes to the Club Head, depending on the event's approval mode. Students can cancel only before the event starts.

**3. Attend.** On the day, attendance is marked manually by the Club Head or Admin, or the student scans the event's QR code (`/club-head/events/{eventId}/checkin-qr` shows the code, and it leads to `/student/checkin`).

**4. Complete and certify.** When the event is marked `COMPLETED`, eligible certificates are published. A certificate is issued **only** to a student who is `APPROVED` **and** marked present, for a `COMPLETED` event with certificates enabled. Certificate numbers follow the pattern `BCET-<CLUBCODE>-<YEAR>-…`.

**5. Verify.** Anyone can open `/verify/{certificateNumber}`, or scan the QR printed on the PDF, to confirm a certificate is genuine.

**Notifications.** Students receive in-app notifications for registration received, approved or rejected, event reminders, cancellations, reschedules and certificate readiness. A daily scheduler sends 24-hour reminders (default 08:00, configurable with `REMINDER_CRON`). Email delivery is optional and off by default.

---

## Security

| Area | Implementation |
| :--- | :--- |
| Passwords | BCrypt hashing; password reset through expiring, single-use tokens |
| Authorization | Spring Security 6 URL rules (`/admin/**` Super Admin, `/club-head/**` Club Head, `/student/**` Student) plus method security |
| Ownership checks (IDOR) | Services verify that a Club Head acts only on their own club's events and registrations |
| CSRF | Enabled for all forms |
| Sessions | Invalidated on logout, `JSESSIONID` cookie deleted |
| Access denied | Custom 403, 404 and 500 pages |
| CSV exports | Cells starting with `=`, `+`, `-` or `@` are neutralized to block formula injection; exports restricted by role |
| Uploads | Extension and content-type allow-list (PNG, JPG, JPEG, WEBP) with a 2 MB limit |
| Registration | Optional college email-domain restriction (`ALLOWED_EMAIL_DOMAIN`) |
| Secrets | Database credentials and the admin password come from environment variables, never from code |

---

## Project Structure

```text
Community-Volunteer-Registration-System/
├── pom.xml                      # Maven build (custom source folders: backend, auth, frontend, database, tests)
├── auth/                        # Spring Security, user details, role-based login redirect, AuthController, config
│   └── com/bcet/club/{config,controller,security}
├── backend/                     # Application core
│   └── com/bcet/club/{controller,service,service/impl,repository,entity,dto,exception,util}
├── frontend/
│   ├── templates/               # Thymeleaf views: home, auth, admin, club-head, student, events, clubs,
│   │                            #   profile, notifications, verify, error, fragments
│   └── static/                  # css/app.css and club logos in images/clubs
├── database/                    # application.properties, application-h2.properties, schema.sql, data.sql
└── tests/                       # JUnit 5 unit tests and MockMvc integration tests
```

---

## Local Setup

1. **Prerequisites**: Java 17+ and Maven 3.8+.
2. **Build the project**:
   ```bash
   mvn clean package
   ```
3. **Run locally with H2**:
   ```bash
   java -jar target/bcet-club-event-system-1.0.0.jar --spring.profiles.active=h2 --server.port=8091
   ```
4. **Open in browser**: `http://localhost:8091`

**Local administrator.** With the `h2` profile the Super Admin is seeded as `superadmin@bcetdgp.ac.in` with the password `Admin@123`. This is for **local development only**; set `DEFAULT_ADMIN_PASSWORD` to your own value for any shared or hosted environment.

**Run against MySQL instead:**
```bash
export DB_URL="jdbc:mysql://localhost:3306/bcet_club_db?useSSL=false&serverTimezone=UTC"
export DB_USERNAME=root
export DB_PASSWORD=your-password
export DEFAULT_ADMIN_PASSWORD=choose-a-strong-password
java -jar target/bcet-club-event-system-1.0.0.jar
```

On first start, the five official clubs, the Super Admin account and default certificate settings are created automatically. `database/data.sql` contains optional sample club heads and students for demos (enable with `SQL_INIT_MODE=always`); never enable it on a production database.

---

## Configuration Reference

### Required in production (Railway)

| Variable | Description |
| :--- | :--- |
| `DB_URL` | MySQL JDBC connection string |
| `DB_USERNAME` | MySQL username |
| `DB_PASSWORD` | MySQL password |
| `DEFAULT_ADMIN_PASSWORD` | Initial Super Admin password |

### Optional

| Variable | Default | Description |
| :--- | :--- | :--- |
| `PORT` / `SERVER_PORT` | `8080` | HTTP port |
| `DEFAULT_ADMIN_EMAIL` | `superadmin@bcetdgp.ac.in` | Super Admin login email |
| `DEFAULT_ADMIN_NAME` | `BCET Super Admin` | Super Admin display name |
| `ALLOWED_EMAIL_DOMAIN` | *(any)* | Restrict sign-up to one email domain |
| `UPLOAD_DIR` | `uploads` | Folder for posters, logos and signatures |
| `APP_BASE_URL` | `http://localhost:8080` | Base URL used in QR codes and emails |
| `MAIL_ENABLED` | `false` | Turn on SMTP email notifications |
| `MAIL_HOST` / `MAIL_PORT` | `smtp.gmail.com` / `587` | SMTP server |
| `MAIL_USERNAME` / `MAIL_PASSWORD` | *(empty)* | SMTP credentials |
| `REMINDER_CRON` | `0 0 8 * * *` | Schedule for 24-hour event reminders |
| `SQL_INIT_MODE` | `never` | Set to `always` to load `data.sql` sample data |

---

## Testing

```bash
mvn test
```

The suite contains **44 tests** across security, workflow and unit layers:

| Suite | Focus |
| :--- | :--- |
| Phase 1 | Security and authentication |
| Phase 2 | Club and event CRUD |
| Phase 3 | Discovery and registration |
| Phase 4 | Approval, attendance and completion |
| Phase 5 | Certificates and QR verification |
| Phase 6 | Dashboards, reports and notifications |
| Phase 7 | Exception handling and security |
| Phase 8 | Club updates and CSV security |
| Unit tests | Registration rules, certificate eligibility and ownership checks |

---

## Deployment on Railway

1. Create a Railway project and add a **MySQL** service.
2. Add this repository as a service; Railway builds it with Maven.
3. Set the [required environment variables](#required-in-production-railway), using the MySQL service's connection details.
4. Set `APP_BASE_URL` to the public Railway URL so certificate QR codes point to the live `/verify` page.
5. The app reads Railway's `PORT` automatically.

> **Note on uploads:** posters, logos and signatures are written to `UPLOAD_DIR` on the container's filesystem. Attach a Railway volume and point `UPLOAD_DIR` at it so uploaded files survive redeploys.

---

## Roadmap

Planned improvements (not yet implemented):

- Volunteer-hours tracking and a per-student total on the dashboard
- Volunteer profile with skills, interests and availability
- Waitlist with automatic promotion when a seat opens
- Post-event feedback and ratings
- Excel export alongside CSV
- Email and calendar (.ics) reminders

---

## Contributing

1. Fork the repository and create a feature branch (`git checkout -b feature/your-feature`).
2. Make your change and add or update tests.
3. Run `mvn test` and make sure everything passes.
4. Open a pull request describing what changed and why.

<!-- TODO: add team members, college guide/mentor and license here -->

---

<div align="center">

Built for **Bengal College of Engineering & Technology (BCET), Durgapur**

</div>
