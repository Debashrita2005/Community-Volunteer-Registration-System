# Project Structure — Community Volunteer Registration System

This repository follows the standard **Spring Boot + Maven** layout so it builds and deploys cleanly on Railway and local environments, with clear separation between **Backend**, **Auth & Security**, **Frontend**, **Database**, and **Tests**.

```text
Community-Volunteer-Registration-System/
├── pom.xml                                 # Maven build, dependencies, and Java 17/21 config
├── README.md                               # Setup guide, features, credentials, and deployment
├── PROJECT_STRUCTURE.md                    # This architecture & folder map
├── .gitignore                              # Excludes target/, bcet-db/, uploads/, logs
│
└── src/
    ├── main/
    │   ├── java/com/bcet/club/             # ── BACKEND & AUTH ──────────────────────────
    │   │   ├── BcetClubApplication.java    # Spring Boot entry point
    │   │   │
    │   │   ├── auth & security/            # Authentication, RBAC & Security
    │   │   │   ├── security/               # CustomUserDetailsService, SecurityConfig
    │   │   │   ├── config/                 # DataInitializer, ModelMapperConfig, WebMvcConfig
    │   │   │   └── controller/AuthController.java
    │   │   │
    │   │   ├── controller/                 # Spring MVC Controllers (Admin, ClubHead, Student, Public)
    │   │   ├── service/                    # Service interfaces & implementations (service/impl/)
    │   │   ├── repository/                 # Spring Data JPA repositories
    │   │   ├── entity/                     # JPA Entities (User, Club, Event, Registration, etc.)
    │   │   ├── dto/                        # Form & view DTOs
    │   │   ├── exception/                  # GlobalExceptionHandler & custom exceptions
    │   │   └── util/                       # PDF/QR certificate generator, CSV exporter, file utils
    │   │
    │   └── resources/                      # ── FRONTEND & DATABASE ─────────────────────
    │       ├── templates/                  # Thymeleaf HTML5 views
    │       │   ├── fragments/              # Shared layout (header, navbar, footer)
    │       │   ├── auth/                   # Sign In, Sign Up, Forgot/Reset Password
    │       │   ├── admin/                  # Super Admin dashboard, clubs, events, registrations, reports
    │       │   ├── clubhead/               # Club Head event & attendance management
    │       │   ├── student/                # Student dashboard, registrations, certificates
    │       │   ├── events/                 # Public & club event listings and details
    │       │   ├── clubs/                  # Official BCET clubs directory
    │       │   ├── profile/                # User profile & password management
    │       │   ├── notifications/          # In-app notifications
    │       │   ├── verify/                 # Public QR certificate verification
    │       │   └── error/                  # Custom 403, 404, 500 error pages
    │       │
    │       ├── static/                     # Static frontend assets
    │       │   ├── css/app.css             # Apple-inspired Maroon & Beige theme
    │       │   └── images/                 # Club logos (Robonixx, GDG, Cyber Cell, Code Vision, NSS)
    │       │
    │       ├── application.properties      # Production MySQL config (env vars)
    │       ├── application-h2.properties   # Local H2 file-based DB profile
    │       ├── schema.sql                  # Database schema
    │       └── data.sql                    # Seed data
    │
    └── test/java/com/bcet/club/            # ── AUTOMATED TESTS ──────────────────────────
        └── ...                             # Unit & MockMvc integration tests (44 tests)
```
