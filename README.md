# Smart Placement & Skill Gap Analyzer

A Java and Spring Boot backend for managing campus placement activity and helping students understand how their current skills align with available jobs. It brings student profiles, employer-managed opportunities, applications, skill recommendations, learning progress, and placement analytics together behind a role-secured REST API.

## Problem statement

Students often have limited visibility into which skills employers require, where their own skill gaps are, and how their applications are progressing. Placement teams and company users also need a consistent way to publish jobs and review applications.

This project provides a backend API for those workflows. Its readiness and matching figures are indicators based on the available job and skill data; they are not a guarantee of placement.

## Features

- **Authentication and authorization:** student registration and login, JWT bearer authentication, and `STUDENT`, `COMPANY`, and `ADMIN` roles.
- **Student management:** student profiles linked to authenticated user accounts, with student ownership checks.
- **Company management:** company profiles and administrator-managed company-user ownership assignments.
- **Job management and search:** job creation, editing, closing, and search by status, company, or keyword.
- **Applications and status history:** apply to open jobs, review applications, withdraw pending applications, and record status transitions.
- **Student skills:** maintain a normalized skill catalog and replace or retrieve a student's own skill list.
- **Job skill matching:** case-insensitive comparison of student skills with a job's required skills, including matched and missing skills and a match percentage.
- **Placement readiness dashboard:** application and job summaries, match summaries, missing skills, and a readiness indicator.
- **Skill-gap recommendations:** prioritize missing skills based on how many open jobs require them and include example jobs.
- **Personalized learning roadmap:** recommended skills with learning objectives, resources, estimated duration, and progress summaries.
- **Learning progress tracking and history:** update progress for currently recommended skills and record progress transitions.
- **Placement analytics and performance history:** application counts, current status counts, submission trends, shortlisting rate, learning statistics, and paginated histories.
- **Pagination and validation:** bounded paginated alternatives for jobs and applications, paginated student histories, and request validation for supported inputs.

> **Outcome terminology:** Application statuses are `PENDING`, `SHORTLISTED`, `REJECTED`, and `WITHDRAWN`. The application model has no selected, offer, or hired outcome. A shortlisting is not a placement.

## Technology stack

| Area | Technology |
|---|---|
| Language and runtime | Java 21 |
| Application framework | Spring Boot 4.2.0 |
| Web API | Spring MVC |
| Authentication | Spring Security and JWT (JJWT) |
| Persistence | Spring Data JPA and Hibernate |
| Database | MySQL |
| Schema management | Flyway |
| Build | Maven |
| Testing | JUnit, Spring Boot Test, Mockito, and H2 for tests |

## Architecture and project structure

The backend uses a domain-oriented package layout. Controllers expose REST endpoints, services implement business rules and ownership checks, repositories handle persistence, and request/response records keep API payloads separate from JPA entities.

```text
src/
├── main/
│   ├── java/com/smartplacement/
│   │   ├── SmartPlacementApplication.java
│   │   ├── auth/             # Registration, login, administrator company-user creation
│   │   ├── company/          # Company profiles and owner assignment
│   │   ├── common/           # Shared response and health endpoint
│   │   ├── job/              # Jobs, search, validation, and skill matching
│   │   ├── jobapplication/   # Applications, status transitions, and history persistence
│   │   ├── security/         # JWT, principals, password encoding, and security configuration
│   │   ├── student/          # Profiles, skills, dashboard, recommendations, roadmap, and analytics
│   │   └── user/             # User accounts, roles, and development admin bootstrap
│   └── resources/
│       ├── application.yml
│       └── db/migration/     # Versioned Flyway SQL migrations V1–V6
└── test/java/com/smartplacement/
    ├── auth and user tests
    ├── company, job, and jobapplication tests
    ├── security tests
    ├── student tests
    └── migration and schema-management tests
```

The `student`, `job`, `company`, and `jobapplication` packages each contain the domain types, repositories, services, controllers, and DTOs for their area. Cross-cutting security is implemented in `security`; shared pagination and health responses are in `common`.

## System Architecture

The request path passes through the stateless Spring Security/JWT filter chain before reaching the REST controllers. Controllers bind and validate request DTOs, then delegate to domain services. Services use Spring Data JPA repositories to read and update MySQL. Flyway applies versioned schema migrations to that database.

```mermaid
flowchart TD
    subgraph Clients["API clients"]
        student["Student (STUDENT)"]
        company["Company (COMPANY)"]
        admin["Admin (ADMIN)"]
    end

    security["Spring Security and JWT Authentication"]
    controllers["Spring Boot REST Controllers"]
    requestHandling["Request DTOs, Validation and Exception Handling"]

    student --> security
    company --> security
    admin --> security
    security --> controllers
    controllers --> requestHandling

    subgraph Business["Business modules"]
        auth["Authentication and User Management"]
        studentManagement["Student Management and Skills"]
        companyManagement["Company Management"]
        jobManagement["Job Management"]
        applications["Job Applications and Status History"]
        matching["Skill Matching and Recommendations"]
        learning["Learning Roadmap and Progress Tracking"]
        analytics["Placement Analytics and Performance History"]
    end

    requestHandling --> auth
    requestHandling --> studentManagement
    requestHandling --> companyManagement
    requestHandling --> jobManagement
    requestHandling --> applications
    requestHandling --> matching
    requestHandling --> learning
    requestHandling --> analytics

    repositories["Spring Data JPA Repositories"]
    mysql[(MySQL Database)]
    flyway["Flyway Migrations V1–V6"]

    auth --> repositories
    studentManagement --> repositories
    companyManagement --> repositories
    jobManagement --> repositories
    applications --> repositories
    matching --> repositories
    learning --> repositories
    analytics --> repositories

    repositories -->|Queries and updates| mysql
    mysql -->|Query results| repositories
    flyway -->|Applies schema changes| mysql
```

## Database design

Flyway owns schema creation and evolution. Migrations are stored in `src/main/resources/db/migration`; Hibernate is configured with `spring.jpa.hibernate.ddl-auto: none` and does not create or update the schema.

### Main tables and relationships

| Table | Purpose and relationships |
|---|---|
| `users` | Authenticated accounts with a unique email, password hash, and role. |
| `students` | Student profile data. A nullable, unique `user_id` links a profile to a user. Student email is unique. |
| `companies` | Company profile data. A nullable, unique `user_id` assigns a company account as its owner. |
| `jobs` | Job postings; each job references a company. |
| `applications` | A student's application to a job. Each row references one student and one job; a unique student/job pair prevents duplicate applications. |
| `skills` | Normalized, reusable skill catalog. |
| `student_skills` | Join table linking students and catalog skills, with a composite primary key. |
| `student_learning_progress` | Latest progress per student and normalized skill; the pair is unique. |
| `application_status_history` | Application status transition history, linked to an application and optionally to the actor user. |
| `student_learning_progress_history` | Learning progress transition history, linked to a student and optionally to the actor user. |

The V6 history-table foreign keys do not specify `ON DELETE CASCADE`, so parent-row deletion is constrained while history rows reference the parent. The schema contains no fabricated or backfilled historical events; history coverage starts when recording was introduced.

### Flyway versions

| Version | Migration | Schema change |
|---|---|---|
| V1 | `V1__initial_schema.sql` | Creates users, students, companies, and jobs. |
| V2 | `V2__link_students_to_users.sql` | Adds the optional unique student-to-user relationship. |
| V3 | `V3__job_applications_and_company_owners.sql` | Adds company ownership and the applications table with student/job constraints. |
| V4 | `V4__student_skills.sql` | Adds the skills catalog and student-skill join table. |
| V5 | `V5__student_learning_progress.sql` | Adds the latest learning-progress table. |
| V6 | `V6__student_performance_history.sql` | Adds application status history and student learning-progress history with timeline indexes and status constraints. |

When the application starts against a configured database, Flyway applies pending migrations in version order. Do not manually create the application tables.

## Prerequisites

- JDK 21
- Maven installed and available as `mvn` (this repository does not include a Maven wrapper)
- MySQL 8 or a compatible MySQL installation

## Setup and run

### 1. Create a MySQL database and application user

Run the following as a MySQL administrator, replacing the example password with a strong local secret:

```sql
CREATE DATABASE smart_placement_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;

CREATE USER 'placement_app'@'localhost'
  IDENTIFIED BY 'replace-with-a-strong-password';

GRANT ALL PRIVILEGES ON smart_placement_db.*
  TO 'placement_app'@'localhost';
```

The configured Flyway migrations need database schema privileges as well as normal application data access. Use an appropriately restricted database account for production deployments.

### 2. Configure environment variables

The checked-in configuration uses `placement_app` and `smart_placement_db` on `localhost`. Set the database password and a private JWT signing secret in the environment. The JWT secret must be at least 32 bytes; never commit either value.

PowerShell:

```powershell
$env:DB_PASSWORD = "<your database password>"
$env:JWT_SECRET = "<private random secret of at least 32 bytes>"
mvn spring-boot:run
```

Bash:

```bash
export DB_PASSWORD="<your database password>"
export JWT_SECRET="<private random secret of at least 32 bytes>"
mvn spring-boot:run
```

The API listens on port `8080` by default. Spring Boot configuration can be overridden with environment variables, for example `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `APP_CORS_ALLOWED_ORIGINS`, and `APP_JWT_EXPIRATION_SECONDS`. The default JWT expiration is 3600 seconds.

The default allowed CORS origin is `http://localhost:5173`. Configure `APP_CORS_ALLOWED_ORIGINS` to the explicit frontend origin used by your deployment; wildcard origins are not accepted.

### Optional development administrator bootstrap

`DevelopmentAdminBootstrap` is disabled unless `app.bootstrap.admin.enabled=true` is set and the `dev` profile is active (it is excluded from `prod` and `production`). If enabled, provide `BOOTSTRAP_ADMIN_FULL_NAME`, `BOOTSTRAP_ADMIN_EMAIL`, and `BOOTSTRAP_ADMIN_PASSWORD` through environment variables. The password must be 8–72 characters. The bootstrap creates an administrator only when one does not already exist and never logs credentials. Do not enable this development mechanism in production.

## API reference

Protected endpoints require:

```http
Authorization: Bearer <access-token>
```

`<access-token>` is a placeholder for the JWT returned by login. Request validation errors and access errors are handled by the API; do not send ownership identifiers to self-service endpoints.

### Health and authentication

| Method | Path | Authorization | Description |
|---|---|---|---|
| GET | `/api/health` | Public | Returns service health. |
| POST | `/api/auth/register` | Public | Registers a student account and linked student profile. Duplicate registration responses are deliberately generic. |
| POST | `/api/auth/login` | Public | Authenticates credentials and returns a JWT bearer token. |
| POST | `/api/admin/company-users` | ADMIN | Creates a COMPANY user account; company ownership is assigned separately. |

Registration request:

```json
{
  "fullName": "Alex Student",
  "email": "alex@example.com",
  "password": "<8-to-72-character password>"
}
```

Public registration always creates a `STUDENT`; the request cannot assign a privileged role.

### Companies

| Method | Path | Authorization | Description |
|---|---|---|---|
| GET | `/api/companies` | STUDENT, ADMIN | Lists companies. |
| GET | `/api/companies/{id}` | STUDENT, ADMIN | Gets a company by ID. |
| POST | `/api/companies` | ADMIN | Creates a company. |
| PUT | `/api/companies/{id}` | ADMIN | Updates a company. |
| PUT | `/api/companies/{id}/owner` | ADMIN | Assigns an existing COMPANY user as owner. Request body includes `userId`. |
| DELETE | `/api/companies/{id}` | ADMIN | Deletes a company when database constraints permit. |

### Jobs

| Method | Path | Authorization | Description |
|---|---|---|---|
| GET | `/api/jobs` | STUDENT, COMPANY, ADMIN | Searches jobs; optional `status`, `companyId`, and `keyword` filters. |
| GET | `/api/jobs/page` | STUDENT, COMPANY, ADMIN | Paginated job search with the same filters; `page` defaults to 0 and `size` to 20, with a maximum size of 100. |
| GET | `/api/jobs/{id}` | STUDENT, COMPANY, ADMIN | Gets a job. COMPANY users are restricted to jobs for their assigned company. |
| GET | `/api/jobs/{jobId}/skill-match` | STUDENT | Compares the student's skills with the job's required skills. |
| POST | `/api/jobs` | COMPANY, ADMIN | Creates a job. A COMPANY user is assigned to their own company; ADMIN supplies `companyId`. |
| PUT | `/api/jobs/{id}` | COMPANY, ADMIN | Updates a job; company ownership is enforced for COMPANY users. |
| DELETE | `/api/jobs/{id}` | COMPANY, ADMIN | Deletes a job; company ownership is enforced for COMPANY users. |

### Applications

| Method | Path | Authorization | Description |
|---|---|---|---|
| POST | `/api/applications` | STUDENT | Applies to an open job. Duplicate applications are rejected. |
| GET | `/api/applications` | STUDENT, COMPANY, ADMIN | Lists applications visible to the caller. |
| GET | `/api/applications/page` | STUDENT, COMPANY, ADMIN | Paginated application list; `page` defaults to 0 and `size` to 20, with a maximum size of 100. |
| GET | `/api/applications/{id}` | STUDENT, COMPANY, ADMIN | Gets an application subject to student/company ownership checks. |
| PATCH | `/api/applications/{id}/status` | COMPANY, ADMIN | Reviews a pending application as `SHORTLISTED` or `REJECTED`. |
| PATCH | `/api/applications/{id}/withdraw` | STUDENT | Withdraws the student's own pending application. |

Successful application creation and status changes are recorded with status-history events in the same transaction. Only pending applications can be reviewed or withdrawn.

### Students

| Method | Path | Authorization | Description |
|---|---|---|---|
| GET | `/api/students` | STUDENT, ADMIN | A STUDENT receives their own profile; ADMIN can list student profiles. |
| GET | `/api/students/{id}` | STUDENT, ADMIN | Gets the caller's own profile or, for ADMIN, the specified profile. |
| POST | `/api/students` | ADMIN | Creates a student profile. |
| PUT | `/api/students/{id}` | STUDENT, ADMIN | Updates the caller's own profile or, for ADMIN, the specified profile. |
| DELETE | `/api/students/{id}` | ADMIN | Deletes a student profile when database constraints permit. |
| GET | `/api/students/me/skills` | STUDENT | Gets the authenticated student's skills. |
| PUT | `/api/students/me/skills` | STUDENT | Replaces the authenticated student's skills. Accepts up to 50 names, each trimmed and limited to 80 characters; an empty list clears the set. |
| GET | `/api/students/me/dashboard` | STUDENT | Gets the placement-readiness and application dashboard. |
| GET | `/api/students/me/skill-recommendations` | STUDENT | Gets skill gaps inferred from open jobs. |
| GET | `/api/students/me/learning-roadmap` | STUDENT | Gets a personalized roadmap for currently recommended skills and current progress. |
| PUT | `/api/students/me/learning-roadmap/progress` | STUDENT | Updates progress for a currently recommended skill. |
| GET | `/api/students/me/placement-analytics` | STUDENT | Gets application, trend, shortlisting-rate, and learning statistics. |
| GET | `/api/students/me/application-history` | STUDENT | Gets paginated application details and recorded status transitions. |
| GET | `/api/students/me/learning-progress-history` | STUDENT | Gets paginated learning-progress transitions. |

Self-service endpoints resolve the student profile from the authenticated JWT principal; request bodies do not select a student or actor. History endpoints accept `page` (default 0) and `size` (default 20, maximum 100).

Update skills:

```http
PUT /api/students/me/skills
Content-Type: application/json
```

```json
{
  "skills": ["Java", "Spring Boot", "MySQL"]
}
```

Update a recommended skill's learning progress:

```json
{
  "skillName": "Java",
  "status": "IN_PROGRESS"
}
```

For analytics, optional query parameters are `from=YYYY-MM-DD`, `to=YYYY-MM-DD`, and `interval=DAY|WEEK|MONTH` (default `MONTH`). Date boundaries are inclusive and apply to submission dates (`appliedAt`); status counts use each matching application's current status. The shortlisting rate is `SHORTLISTED / (SHORTLISTED + REJECTED) × 100`; pending and withdrawn applications are excluded, and a zero denominator produces a rate of zero. Learning statistics use current recommended skills and are independent of the application date filter.

Analytics and history responses explicitly indicate that older status/progress transitions may be missing. Legacy transitions are not reconstructed.

## Testing

Run the complete test suite:

```bash
mvn test
```

Run a clean production-source compile:

```bash
mvn clean compile
```

**Verified test result:** 211 tests passed, with 0 failures, 0 errors, and 0 skipped.

Tests use the project's Spring Boot test setup and H2 where an isolated relational database is needed. The MySQL application database is not required for the test suite.

## Security considerations

- **JWT authentication:** protected API requests use signed JWT bearer tokens. The signing key is supplied through `JWT_SECRET`, must be at least 32 bytes, and must be kept private. Tokens expire according to `APP_JWT_EXPIRATION_SECONDS` (default 3600).
- **Role-based access:** endpoint access is restricted to `STUDENT`, `COMPANY`, or `ADMIN` roles as documented above.
- **Ownership enforcement:** student self-service resolves records from JWT user identity. Company users are scoped to their assigned company for job and application operations. ADMIN access is explicit and role-checked.
- **Password storage:** passwords are encoded with Spring Security's BCrypt password encoder; raw passwords are not stored.
- **CORS:** only the explicitly configured origin is allowed. The API allows the required HTTP methods and `Authorization`, `Content-Type`, and `Accept` headers; credentials are disabled.
- **Input validation:** request DTOs use Jakarta Bean Validation and service-level checks for business rules, ranges, list limits, status transitions, and pagination.
- **Configuration hygiene:** supply secrets through environment variables or a secure deployment secret store. Do not commit credentials, JWT signing keys, or issued tokens.

## Current limitations and future improvements

- The unpaginated `GET /api/jobs` and `GET /api/applications` routes remain available for compatibility. Use their `/page` alternatives for bounded retrieval on larger datasets.
- Placement readiness and skill recommendations are heuristic, data-dependent signals based on current skills, open jobs, and application records.
- Application and learning-history coverage starts when history recording was introduced. Earlier status/progress transitions are not available and are not backfilled.
- Analytics reports current application statuses for submissions in the selected date range; it does not reconstruct historical status as-of each date.
- The model does not track selected, offer, or hired outcomes. Shortlisting metrics must not be interpreted as placement counts.
- Skills without a specific learning-catalog plan use a generic roadmap estimate and resources may be empty.
- The default CORS origin is intended for local development; production deployments must configure their actual frontend origin and protect environment secrets appropriately.
