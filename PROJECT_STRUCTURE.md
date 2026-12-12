# Project Structure & Architecture Reference

This document maps every directory, package, class, template, and route in the **Community Volunteer Registration System**.

---

## 1. Directory Tree

```text
Community-Volunteer-Registration-System/
├── pom.xml                                  # Maven build, Java 17, Spring Boot 3.4.3, OpenPDF, ModelMapper, Lombok
├── README.md                                # Setup, credentials, ER diagram, and usage guide
├── PROJECT_STRUCTURE.md                     # Complete codebase structure and route map
├── .gitignore
└── src/
    ├── main/
    │   ├── java/com/community/volunteer/
    │   │   ├── CommunityVolunteerApplication.java   # Entry point (@SpringBootApplication, @EnableScheduling)
    │   │   ├── config/                              # Startup seeding, ModelMapper bean, scheduled reminders
    │   │   │   ├── DataInitializer.java
    │   │   │   ├── ModelMapperConfig.java
    │   │   │   └── NotificationScheduler.java
    │   │   ├── controller/                          # Spring MVC controllers + global model advice
    │   │   │   ├── AdminDashboardController.java
    │   │   │   ├── AdminEventController.java
    │   │   │   ├── AdminRegistrationController.java
    │   │   │   ├── AdminReportController.java
    │   │   │   ├── AdminUserController.java
    │   │   │   ├── AuthController.java
    │   │   │   ├── CoordinatorController.java
    │   │   │   ├── EventController.java
    │   │   │   ├── GlobalModelAttributesAdvice.java
    │   │   │   ├── HomeController.java
    │   │   │   ├── NotificationController.java
    │   │   │   ├── ProfileController.java
    │   │   │   └── VolunteerController.java
    │   │   ├── dto/                                 # Form DTOs, search criteria, and read-only view projections
    │   │   ├── entity/                              # JPA entities & domain enums (6 tables + 5 enums)
    │   │   ├── exception/                           # Domain exceptions + @ControllerAdvice global handler
    │   │   ├── repository/                          # Spring Data JPA repositories + Criteria Specifications
    │   │   │   └── specification/
    │   │   │       └── EventSpecification.java
    │   │   ├── security/                            # Spring Security config, UserDetails, role redirect handler
    │   │   ├── service/                             # Service interfaces
    │   │   │   └── impl/                            # Transactional service implementations
    │   │   └── util/
    │   │       └── CertificatePdfGenerator.java     # OpenPDF landscape certificate renderer
    │   └── resources/
    │       ├── application.properties               # MySQL + Mail + Admin env-var configuration
    │       ├── application-h2.properties            # Quick-start H2 in-memory profile
    │       ├── schema.sql                           # Portable MySQL schema DDL
    │       ├── data.sql                             # Sample coordinators, volunteers, events, registrations
    │       ├── static/css/app.css                   # Custom styling (sticky header, multi-column footer, cards)
    │       └── templates/
    │           ├── fragments/layout.html            # Shared head, navbar header, flash alerts, footer
    │           ├── home.html                        # Public landing page
    │           ├── auth/                            # login.html, register.html
    │           ├── events/                          # list.html (search/filter/page), detail.html
    │           ├── profile/                         # index.html (edit profile + password)
    │           ├── notifications/                   # list.html
    │           ├── volunteer/                       # dashboard.html, certificates.html, certificate-view.html
    │           ├── coordinator/                     # dashboard.html, event-manage.html
    │           ├── admin/                           # dashboard.html, events/, registrations/, users/, reports/
    │           └── error/                           # 403.html, 404.html, 500.html
    └── test/
        └── java/com/community/volunteer/
            ├── unit/                                # Fast Mockito unit tests (no Spring context)
            │   ├── CoordinatorServiceImplUnitTest.java
            │   └── RegistrationServiceImplUnitTest.java
            └── integration/                         # End-to-end Spring Boot + H2 + MockMvc tests
                ├── AdminDashboardReportsIntegrationTest.java
                ├── BusinessRulesIntegrationTest.java
                ├── CertificateNotificationIntegrationTest.java
                ├── CoordinatorAttendanceIntegrationTest.java
                ├── EndToEndFlowIntegrationTest.java
                ├── ErrorHandlingIntegrationTest.java
                ├── EventSearchCrudIntegrationTest.java
                ├── RegistrationDashboardIntegrationTest.java
                ├── SecurityAuditIntegrationTest.java
                └── SecurityAuthIntegrationTest.java
```

---

## 2. Layered Architecture Responsibilities

| Layer / Package | Responsibility |
|---|---|
| `controller` | Handles HTTP requests, Bean Validation binding, flash attributes, and view/PDF/CSV responses. |
| `service` / `service.impl` | Enforces business rules, ownership checks, transactional boundaries, and orchestrates repositories/notifications. |
| `repository` | JPA data access (`JpaRepository`, custom `@Query` aggregations, `JpaSpecificationExecutor`). |
| `entity` | Relational persistence models (`User`, `Event`, `Registration`, `Attendance`, `Certificate`, `Notification`) and enums. |
| `dto` | Decouples web forms and Thymeleaf projections from JPA entities (`open-in-view=false`). |
| `security` | Role-based URL guards, BCrypt password encoding, `CustomUserDetails`, and post-login role redirects. |
| `exception` | Custom domain exceptions and `GlobalExceptionHandler` (`@ControllerAdvice`) mapping errors to `403`/`404`/`500` views. |
| `config` & `util` | Startup admin seeding, ModelMapper configuration, `@Scheduled` reminder job, and OpenPDF certificate generator. |

---

## 3. Route Map by Access Level

- **Public:**
  - `GET /` — Landing page
  - `GET /login`, `POST /login` — Sign in
  - `GET /register`, `POST /register` — Volunteer self-registration
  - `GET /events`, `GET /events/{id}` — Search, filter, paginate, and view event details
- **Authenticated (Any Role):**
  - `GET /profile`, `POST /profile/update`, `POST /profile/password`
  - `GET /notifications`, `POST /notifications/{id}/read`, `POST /notifications/read-all`
- **Volunteer (`ROLE_VOLUNTEER`):**
  - `GET /volunteer/dashboard`
  - `POST /volunteer/events/{eventId}/register`
  - `POST /volunteer/registrations/{registrationId}/cancel`
  - `GET /volunteer/certificates`, `GET /volunteer/certificates/{id}`, `GET /volunteer/certificates/{id}/download`
- **Coordinator (`ROLE_COORDINATOR`):**
  - `GET /coordinator/dashboard`
  - `GET /coordinator/events/{eventId}`
  - `POST /coordinator/events/{eventId}/update`
  - `POST /coordinator/events/{eventId}/complete`
  - `POST /coordinator/events/{eventId}/attendance`
- **Admin (`ROLE_ADMIN`):**
  - `GET /admin/dashboard`
  - `GET /admin/events`, `GET /admin/events/new`, `POST /admin/events`, `GET /admin/events/{id}/edit`, `POST /admin/events/{id}`, `POST /admin/events/{id}/cancel`, `POST /admin/events/{id}/delete`
  - `GET /admin/registrations`, `POST /admin/registrations/{id}/approve`, `POST /admin/registrations/{id}/reject`
  - `GET /admin/users`, `GET /admin/users/coordinators/new`, `POST /admin/users/coordinators`, `POST /admin/users/{id}/toggle-active`
  - `GET /admin/reports`, `GET /admin/reports/volunteers.csv`, `GET /admin/reports/events.csv`
