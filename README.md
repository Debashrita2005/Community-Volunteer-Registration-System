# BCET Campus Management System

**Bengal College of Engineering and Technology (BCET), Durgapur** — Official Club & Event Management Portal.

🌐 **Live Demo:** [https://community-volunteer-registration-system-production.up.railway.app/](https://community-volunteer-registration-system-production.up.railway.app/)

---

## Overview

The **BCET Campus Management System** is a full-stack web application built with **Java 17, Spring Boot 3, Spring Security, Spring Data JPA, Thymeleaf, and MySQL**. It provides a unified portal for BCET students to discover official campus clubs (**Robonixx**, **GDG on BCET**, **Cyber Cell**, **Code Vision**, **NSS**), register for events, track attendance, and download QR-verified PDF participation certificates.

---

## Key Features

- **Role-Based Access Control (RBAC)**:
  - **Student**: Sign up/sign in, browse official clubs & events, register/cancel, view dashboard, submit event/club proposals, and download PDF certificates.
  - **Club Head**: Manage their club's events, approve/reject registrations, mark attendance (including QR check-in), mark events completed, and export participant CSVs.
  - **Super Admin**: Manage clubs, assign Club Heads, host/manage any event, approve/reject student proposals, manage students, configure certificate branding, view Chart.js analytics, and export college-wide CSV reports.
- **Certificates & QR Verification**: A4 landscape PDF certificates (OpenPDF) with embedded QR codes (ZXing) and a public `/verify/{certificateNumber}` verification endpoint.
- **CSV Export**: UTF-8 with BOM, proper escaping (OpenCSV), and CSV-injection protection.
- **UI/UX**: Apple-inspired Maroon & Beige theme with responsive Bootstrap 5 layout and password visibility toggles.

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
