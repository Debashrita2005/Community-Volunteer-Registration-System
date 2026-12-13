# BCET Volunteer Hub — Community Volunteer Registration System

> **Serve. Track. Get Certified.**

A full-stack **Community Volunteer Registration & Event Management System** built with **Java 17** and **Spring Boot 3.4.3** for **Bengal College of Engineering & Technology (BCET), Durgapur**. Volunteers can register, explore community service drives, apply for or withdraw from events, track attendance hours, submit feedback, and download QR-verified participation certificates. Administrators can manage volunteers, approve/reject applications, host and complete events, record attendance, configure certificate templates, issue certificates, and export rosters.

- **Live Deployment (Railway):** https://community-volunteer-registration-system-production.up.railway.app/
- **Repository:** https://github.com/Debashrita2005/Community-Volunteer-Registration-System

---

## Key Features

| Area | Capabilities |
| :--- | :--- |
| **Home Page** | Civic hero, live impact counters, upcoming community drives, service tracks, and direct registration CTA |
| **Volunteer Registration** | Full name, age, email, phone, address, skills, interests, availability, department/year/roll number, and profile photo upload (`.jpg`/`.jpeg`) |
| **Role-Based Auth** | Separate **Student/Volunteer** and **Admin** login & signup flows (Admin uses **Employee ID**), BCrypt password hashing, CSRF protection, and password show/hide toggle |
| **Volunteer Dashboard** | View/edit profile, track participation status (`APPLIED`, `APPROVED`, `REJECTED`, `WITHDRAWN`, `ATTENDED`, `COMPLETED`), total hours, and downloadable certificates |
| **Event Management** | Create, update, start, complete, and delete drives across categories: *Blood Donation*, *Tree Plantation*, *Cleanliness Drive*, *Educational Campaign*, and *Other* |
| **Event Registration** | Apply for or withdraw from upcoming events with duplicate-registration prevention and seat capacity limits |
| **Search & Filter** | Filter events by keyword, category, location/venue, and date range with URL-preserved filters and pagination |
| **Admin Dashboard** | Manage volunteers, approve/reject registrations, host/manage events, review event/club requests, and export rosters to CSV |
| **Attendance & Hours** | Record Present/Absent status and participation hours per volunteer per event; hours roll up to volunteer profiles |
| **Feedback System** | Volunteers submit 1–5 star ratings and comments after completing an event; visible to administrators |
| **Certificate Generation** | OpenPDF A4 landscape PDF certificates with customizable college logo/signatories, unique Certificate ID, and ZXing QR code linking to `/verify` |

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

## Deployment (Railway)

The application is configured for **Railway** using environment variables (`DATABASE_URL` / `PG*` for PostgreSQL, `PORT` for Tomcat binding, and `APP_BASE_URL` for QR verification links):

```bash
railway up --detach
```
