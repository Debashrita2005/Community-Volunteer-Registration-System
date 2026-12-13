# BCET Volunteer Hub — Community Volunteer Registration System

> **Serve. Track. Get Certified.**

![Java](https://img.shields.io/badge/Java-17-orange?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4.3-brightgreen?logo=springboot&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-3.9+-blue?logo=apachemaven&logoColor=white)
![Database](https://img.shields.io/badge/PostgreSQL%20%7C%20H2-JPA-336791?logo=postgresql&logoColor=white)
![Railway](https://img.shields.io/badge/Deployed%20on-Railway-0B0D0E?logo=railway&logoColor=white)

**BCET Volunteer Hub** is a full-stack, server-rendered **Community Volunteer Registration & Event Management Platform** built for **Bengal College of Engineering & Technology (BCET), Durgapur**. It streamlines how students discover and join community service initiatives—such as blood donation camps, tree plantations, cleanliness drives, and educational campaigns—while giving administrators end-to-end control over event hosting, application approvals, attendance tracking, participation hours, and QR-verified PDF certificate issuance.

- **Live Application:** https://community-volunteer-registration-system-production.up.railway.app/
- **Source Repository:** https://github.com/Debashrita2005/Community-Volunteer-Registration-System

---

## Why BCET Volunteer Hub?

Managing campus and community volunteering through spreadsheets, paper sign-in sheets, and manual certificate design leads to duplicate registrations, lost attendance records, and unverified certificates. **BCET Volunteer Hub** solves this in a single, unified Java/Spring Boot platform:

1. **Centralized Discovery:** Volunteers browse upcoming drives with real-time seat availability and multi-criteria filtering (keyword, category, location, and date range).
2. **Accountable Participation:** Every registration is tracked from `APPLIED` through `APPROVED`, `ATTENDED`, and `COMPLETED`, with automatic duplicate and capacity checks.
3. **Verified Impact:** Administrators record Present/Absent attendance and exact participation hours, which roll up directly to each volunteer's profile.
4. **Tamper-Evident Certification:** Upon event completion, OpenPDF generates A4 landscape certificates embedded with a unique Certificate ID and a ZXing QR code that resolves to the public `/verify` endpoint.

---

## Core Features

| Module | Capabilities |
| :--- | :--- |
| **Home Page** | Civic hero section, live impact counters, upcoming community drives, service tracks, and direct registration CTA |
| **Volunteer Registration** | Full name, age, email, phone, address, skills, interests, availability, department, year, college roll number, and `.jpg`/`.jpeg` profile photo upload |
| **Role-Based Authentication** | Separate **Student/Volunteer** and **Admin** login & signup flows (Admin registration uses **Employee ID**), BCrypt password hashing, CSRF protection, and password visibility toggle |
| **Volunteer Dashboard** | View/edit profile, track participation status (`APPLIED`, `APPROVED`, `REJECTED`, `WITHDRAWN`, `ATTENDED`, `COMPLETED`), monitor total hours, and download certificates |
| **Event Management** | Create, update, start, complete, and delete drives across *Blood Donation*, *Tree Plantation*, *Cleanliness Drive*, *Educational Campaign*, and *Other* |
| **Event Registration** | Apply for or withdraw from upcoming events with duplicate-registration prevention and seat capacity enforcement |
| **Search & Filter** | Filter drives by keyword, category, venue/location, and date range with URL-preserved state and pagination |
| **Admin Dashboard** | Manage volunteers, approve/reject registrations, host/manage events, review event/club requests, and export rosters to CSV |
| **Attendance & Hours** | Record Present/Absent status and participation hours per volunteer per event; totals roll up to volunteer profiles |
| **Feedback System** | Volunteers submit 1–5 star ratings and written feedback after completing an event; visible to administrators |
| **Certificate Generation** | OpenPDF A4 landscape PDF certificates with customizable college logo, Principal & Coordinator signatories, unique Certificate ID, and ZXing QR code linking to `/verify` |

---

## User Journeys

### Volunteer Journey
1. **Register & Complete Profile:** Sign up as a Student/Volunteer with contact details, skills, interests, availability, and a `.jpg`/`.jpeg` profile photo.
2. **Explore & Apply:** Filter upcoming community drives by category, location, or date and apply for open shifts.
3. **Participate & Track:** View approval status on the Volunteer Dashboard and attend the drive.
4. **Get Certified & Review:** Once marked Present and the event is completed, download the personalized QR-verified PDF certificate and submit event feedback.

### Administrator Journey
1. **Sign Up & Configure:** Register as an Admin using an **Employee ID** and configure institutional branding, college logo, and signatory details in **Cert Settings**.
2. **Host & Manage Events:** Create community drives with category, venue, date/time, capacity, and approval mode.
3. **Approve & Record Attendance:** Review volunteer applications, mark Present/Absent attendance with hours, and mark the event as **Completed**.
4. **Issue & Export:** Issue certificates to attended volunteers and export event rosters to CSV.

---

## Tech Stack & Architecture

```mermaid
flowchart LR
    U["Browser (Volunteer / Admin)"] -->|"HTTPS / Thymeleaf SSR"| SEC["Spring Security (BCrypt + CSRF)"]
    SEC --> CTRL["Spring MVC Controllers"]
    CTRL --> SVC["Service Layer (DTOs via ModelMapper)"]
    SVC --> REPO["Spring Data JPA Repositories"]
    REPO --> DB[("PostgreSQL (Railway) / H2 (Local)")]
    SVC --> PDF["OpenPDF + ZXing QR Generator"]
    SVC --> CSV["Apache Commons CSV Export"]
    SVC --> STORE["File Storage (Profile Pics / Logos / Posters)"]
```

- **Backend:** Java 17, Spring Boot 3.4.3 (`spring-boot-starter-web`, `spring-boot-starter-security`, `spring-boot-starter-data-jpa`, `spring-boot-starter-validation`)
- **Frontend:** Thymeleaf (server-rendered), Bootstrap 5, Bootstrap Icons, custom CSS design tokens
- **PDF & QR:** OpenPDF 2.0.3, ZXing 3.5.3
- **Mapping & Export:** ModelMapper 3.2.1, Apache Commons CSV 1.12.0
- **Database:** PostgreSQL (production on Railway), H2 file/in-memory (local development & tests)
- **Build & Test:** Maven, JUnit 5, Mockito

---

## End-to-End Workflow

```mermaid
flowchart TD
    A["1. Volunteer Registers & Logs In"] --> B["2. Explores & Filters Community Drives"]
    B --> C["3. Applies for Event Shift"]
    C --> D{"Admin Approval"}
    D -->|"Approved"| E["4. Participates in Event"]
    D -->|"Rejected"| F["Status: REJECTED"]
    E --> G["5. Admin Marks Attendance (Present + Hours)"]
    G --> H["6. Admin Completes Event & Issues Certificate"]
    H --> I["7. Volunteer Downloads PDF Certificate & Submits Feedback"]
    I --> J["8. Anyone Verifies Certificate via QR / /verify"]
```

---

## Security & Data Integrity

- **Authentication & Passwords:** Spring Security form-based authentication with `BCryptPasswordEncoder` and role-based route protection (`ROLE_STUDENT` / `ROLE_ADMIN`).
- **CSRF Protection:** Enabled across all state-changing forms and actions.
- **Input Validation:** Bean Validation (`@Valid`) on registration, event creation, and feedback forms.
- **Business Guards:** Prevents duplicate event registrations, enforces seat limits, blocks attendance marking on unstarted events, and restricts certificate issuance to attended/completed participants.

---

## Project Structure

```text
├── auth/                  # Spring Security config, AuthController, CustomUserDetailsService
├── backend/               # Entities, Repositories, Services, Controllers, DTOs, PDF/QR Utils
├── database/              # Application properties, Flyway/SQL scripts & seed data
├── frontend/              # Thymeleaf templates (fragments, auth, events, admin, dashboard) & static assets
├── tests/                 # JUnit 5 + Mockito unit & integration tests
└── pom.xml                # Maven build configuration
```

---

## Local Setup & Running

### Prerequisites
- **Java 17** (or Java 21 with Maven)
- **Maven 3.9+**

### Run Locally (H2 Profile)

```bash
# Build the application
mvn -B package -DskipTests

# Run on http://localhost:8091
java -jar target/bcet-club-event-system-1.0.0.jar --spring.profiles.active=h2 --server.port=8091
```

### Run Tests

```bash
mvn test
```

---

## Environment Variables & Deployment (Railway)

| Variable | Purpose |
| :--- | :--- |
| `PORT` | HTTP port bound by embedded Tomcat on Railway |
| `DATABASE_URL` / `PG*` | PostgreSQL connection credentials |
| `APP_BASE_URL` | Base URL embedded in certificate QR verification links |
| `SPRING_PROFILES_ACTIVE` | Active Spring profile (`prod` on Railway, `h2` locally) |

Deploy directly with the Railway CLI:

```bash
railway up --detach
```
