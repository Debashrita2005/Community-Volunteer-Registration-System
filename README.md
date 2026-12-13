# Community Volunteer Registration System

**Bengal College of Engineering and Technology (BCET), Durgapur** — Official Club & Event Management Portal.

🌐 **Live Demo:** [https://community-volunteer-registration-system-production.up.railway.app/](https://community-volunteer-registration-system-production.up.railway.app/)

---

## Overview

The **Community Volunteer Registration System** is a full-stack web application built with **Java 17, Spring Boot 3, Spring Security, Spring Data JPA, Thymeleaf, and MySQL**. It provides a unified portal for BCET students to discover official campus clubs (**Robonixx**, **GDG on BCET**, **Cyber Cell**, **Code Vision**, **NSS**), register for events, track attendance, and download QR-verified PDF participation certificates.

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
- **CSV Reports & Injection Protection**: Exports UTF-8 with BOM CSVs (OpenCSV) for Excel compatibility with formula-injection protection and role-based download restrictions.
- **Security & Performance**: BCrypt password hashing, CSRF protection, IDOR prevention, Thymeleaf template caching, GZIP compression, and browser asset caching.
- **UI/UX**: Apple-inspired Maroon & Beige theme with responsive Bootstrap 5 layout, bold single-line navigation, and password visibility toggles.

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Backend** | Java 17, Spring Boot 3.4.3, Spring Web (MVC), Spring Validation |
| **Security & Auth** | Spring Security 6, BCrypt Password Hashing, Role-Based Redirects |
| **Database** | Spring Data JPA (Hibernate), MySQL 8 (Production), H2 (Local Dev) |
| **Frontend** | Thymeleaf, Bootstrap 5, Chart.js, Custom CSS (`app.css`) |
| **Documents & Exports** | OpenPDF (Certificates), ZXing (QR Codes), OpenCSV (Reports) |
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

---

## Production Environment Variables (Railway)

| Variable | Description |
| :--- | :--- |
| `DB_URL` | MySQL JDBC connection string |
| `DB_USERNAME` | MySQL username |
| `DB_PASSWORD` | MySQL password |
| `DEFAULT_ADMIN_PASSWORD` | Initial Super Admin password |
