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
- **External remote opportunities:** authenticated Himalayas search results with active-listing filtering, source credit, and direct application links; country-level results are separate from SmartPlacement listings and the ten external platform searches.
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
| V7 | `V7__coding_problem_catalog.sql` | Adds the published coding problem catalog. |
| V8 | `V8__align_student_email_length.sql` | Aligns student email storage with registration validation. |
| V9 | `V9__coding_test_cases_and_submissions.sql` | Adds hidden coding test cases and submission history. |
| V10 | `V10__clear_coding_submission_execution_output.sql` | Clears legacy execution output from coding submissions. |
| V11 | `V11__fix_pair_sum_test_case_input.sql` | Corrects the malformed input for the seeded pair-sum test case. |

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

The development CORS origins are `http://localhost:5173` and `http://localhost:5174`. Configure `APP_CORS_ALLOWED_ORIGINS` to explicit frontend origins; wildcard origins are not accepted.

### Optional development administrator bootstrap

`DevelopmentAdminBootstrap` is disabled unless `app.bootstrap.admin.enabled=true` is set and the `dev` profile is active (it is excluded from `prod` and `production`). If enabled, provide `BOOTSTRAP_ADMIN_FULL_NAME`, `BOOTSTRAP_ADMIN_EMAIL`, and `BOOTSTRAP_ADMIN_PASSWORD` through environment variables. The password must be 8–72 characters. The bootstrap creates an administrator only when one does not already exist and never logs credentials. Do not enable this development mechanism in production.

## Production deployment preparation

This project does not deploy infrastructure automatically. Configure and verify the backend and frontend before deploying them. Activate the `prod` Spring profile; `production` is an alias for `prod`. Production startup fails when required settings are missing or invalid, and also fails if development administrator bootstrap is enabled.

### Backend environment

Supply these values through the hosting platform's secret/environment manager. Do not commit credentials or put secrets in container images:

| Variable | Requirement |
|---|---|
| `SPRING_PROFILES_ACTIVE` | Set to `prod` (or `production`). |
| `DB_URL` | Required MySQL JDBC URL, for example `jdbc:mysql://db-host:3306/smart_placement_db`. |
| `DB_USERNAME` / `DB_PASSWORD` | Required application database credentials. Grant the account only the permissions needed to run migrations and the application. |
| `JWT_SECRET` | Required private, randomly generated secret of at least 32 UTF-8 bytes. |
| `APP_CORS_ALLOWED_ORIGINS` | Required comma-separated HTTPS origins, with no wildcard, path, query, or fragment. |
| `APP_CODING_EXECUTION_ENABLED` | Optional; defaults to `false` in production. When false, execution and submission return HTTP 503 and no Piston client or Piston URL is required. |
| `PISTON_BASE_URL` | Required only when `APP_CODING_EXECUTION_ENABLED=true`; must be an HTTPS URL for the private Piston mTLS gateway. |
| `PORT` | Optional server port; defaults to `8080`. |

`DB_POOL_SIZE` defaults to 10 and `APP_JWT_EXPIRATION_SECONDS` defaults to 3600; both may be overridden, but neither currently has an explicit upper bound. The production guard requires a positive JWT expiration. The numeric `PISTON_*` timeout, memory, and output settings have defaults and are validated against the ranges in `CodeExecutionProperties`. `app.bootstrap.admin.enabled` is forced off by the production profile; setting it to `true` prevents startup. There is no password-reset endpoint or password-reset implementation in this application.

The development profile enables execution by default and keeps `http://localhost:2000` with mTLS disabled. The `prod` profile disables execution by default, allowing the rest of the application to run without a Piston service. Keep `APP_CODING_EXECUTION_ENABLED=false` for a Railway deployment without remote code execution. When execution is enabled, production requires HTTPS plus `PISTON_TLS_TRUSTSTORE_PATH`, `PISTON_TLS_TRUSTSTORE_PASSWORD`, `PISTON_TLS_KEYSTORE_PATH`, and `PISTON_TLS_KEYSTORE_PASSWORD`; missing or invalid stores fail startup. Truststore and keystore types default to `PKCS12`. `PISTON_TLS_KEY_PASSWORD` is optional and defaults to the keystore password. Supply store files via read-only secret mounts and passwords from the deployment secret manager; never commit populated values. Production does not fall back to HTTP after TLS or certificate verification errors.

### Piston execution worker

The Piston worker configuration in [`deploy/piston/compose.yaml`](./deploy/piston/compose.yaml) is a pinned, resource-bounded candidate with an internal Docker network, read-only container root, package-only named volume, and bounded Isolate tmpfs mounts. It is not a complete remote-worker deployment: it has no VM firewall or TLS gateway. The backend now supports mTLS when configured, but a dedicated VM/gateway connection has not been deployed or verified. Follow [`deploy/piston/dedicated-vm-deployment.md`](./deploy/piston/dedicated-vm-deployment.md); reference templates are [`deploy/piston/gateway.nginx.conf.example`](./deploy/piston/gateway.nginx.conf.example) and [`deploy/piston/worker.env.example`](./deploy/piston/worker.env.example).

Piston's upstream entrypoint writes the Isolate cgroup hierarchy and changes ownership under `/piston`; upstream's deployment also runs privileged. A separate unprivileged/read-only probe in this environment failed at cgroup initialization before running code. Therefore this configuration retains `privileged: true`: removing it is **not verified compatible**. **Production deployment is blocked until an unprivileged Isolate configuration passes startup and the complete safe acceptance suite on a disposable Linux VM.** Do not mount host cgroups writable to work around the failed probe, and do not co-locate gateway private keys or other sensitive services with a privileged worker. Even after the gate passes, use a dedicated Linux execution VM with cgroup v2, no application/database workloads, no host credentials or sensitive mounts, and host-level ingress/egress controls. Piston has no API authentication in this setup; keep its API private and permit access only from the gateway. The internal Docker network blocks ordinary external access, but is not a per-peer firewall. Do not treat privileged mode, a private network, or Isolate alone as proof of production-grade sandboxing or resistance to kernel/container escapes.

The image digest is immutable, but was resolved from the upstream mutable `latest` tag because no semver release tag was verified. Re-check upstream provenance, platform, digest, and vulnerabilities before each deployment. The package volume must be provisioned with the exact runtime versions used by the application; do package installation in a controlled maintenance process, not through an internet-exposed Piston API. The execution worker does not provide API authentication, production host firewall rules, a VM image, or automated package provisioning.

The local override [`deploy/piston/compose.test.yml`](./deploy/piston/compose.test.yml) is for a disposable test instance only and adds a dummy environment marker; it publishes no host port and must not be used in production. Compose policy tests and safe runtime isolation checks can be run with:

```powershell
python -m unittest deploy.piston.test_compose_security
docker compose -p spa-piston-hardening-test -f deploy/piston/compose.yaml -f deploy/piston/compose.test.yml up -d
python deploy/piston/run_isolation_tests.py
docker compose -p spa-piston-hardening-test -f deploy/piston/compose.yaml -f deploy/piston/compose.test.yml down
```

The runtime checks require JavaScript 20.11.1 to be installed in the disposable worker and intentionally exercise only environment filtering, per-job file isolation, loopback network denial, and a 1.5-second CPU loop timeout. They do not attempt container escapes or destructive payloads. The test source is passed to the container's Node process through `docker exec`; nothing is written to its read-only root. User jobs run in separate Isolate boxes. Stop only the named disposable test project after testing; never point these tests at the existing development Piston service.

The production profile enables Flyway validation and migrations, disables Flyway clean, and sets Hibernate schema handling to `validate` (not `update` or `create`). Apply and verify migrations against a staging MySQL database first. Startup must fail on an incompatible schema rather than silently changing it.

Only the Actuator health endpoint is exposed. Use `/actuator/health/readiness` for readiness and `/actuator/health/liveness` for liveness; detail output is disabled. `/api/health` remains a lightweight application endpoint and is not a substitute for dependency-aware readiness. Production error responses omit exception, stack trace, message, and binding details. Logs default to INFO and SQL/bind logging is disabled. Terminate public TLS at a trusted load balancer or reverse proxy.

### Frontend production build

Vite embeds the API base URL at build time. Set `VITE_API_BASE_URL` to the HTTPS API origin (do not include `/api`) when building. Production builds fail if it is missing, non-HTTPS, or contains credentials/query/fragment. The local `.env.example` remains for development; `.env.production.example` is a blank template and must be populated as `.env.production` or through the build environment.

PowerShell:

```powershell
$env:VITE_API_BASE_URL = "https://api.your-domain.example"
npm run build --prefix frontend
```

Bash:

```bash
VITE_API_BASE_URL="https://api.your-domain.example" npm --prefix frontend run build
```

### Pre-deployment verification

1. Provide production environment values through the deployment secret manager; never use sample values.
2. Verify startup, Flyway validation/migration, Hibernate schema validation, and `/actuator/health/readiness` against a staging MySQL database.
3. Verify browser requests use the production HTTPS API URL and the API accepts only the configured frontend origins.
4. Confirm the application starts with administrator bootstrap disabled and no password-reset route exists.
5. Run `mvn test` and the frontend unit tests/build with the production API URL configured.

No production deployment or live-database migration has been performed as part of this preparation.

## API reference

The local API base URL is `http://localhost:8080`. Protected endpoints require a JWT bearer token in the `Authorization` header:

```http
Authorization: Bearer <access-token>
```

Replace `<access-token>` with the `accessToken` returned by login. It is a placeholder, not a real token. Public registration, login, and health requests do not require a JWT. Each endpoint table states whether bearer authentication is required and which roles may call it.

### Authentication

| Method | Path | JWT required | Role | Query parameters / request body | Purpose |
|---|---|---|---|---|---|
| GET | `/api/health` | No | Public | None | Returns the service health status. |
| POST | `/api/auth/register` | No | Public | JSON: `fullName`, `email`, `password` | Creates a STUDENT account and linked student profile. |
| POST | `/api/auth/login` | No | Public | JSON: `email`, `password` | Authenticates a user and returns a JWT access token. |

Registration request:

```json
{
  "fullName": "<student-name>",
  "email": "<student-email>",
  "password": "<8-to-72-character-password>"
}
```

Successful registration returns HTTP `202 Accepted`:

```json
{
  "message": "If registration can be completed, the account is now available."
}
```

When the initial duplicate-email check detects an existing email, the API returns the same generic HTTP status and message to avoid revealing account existence. Concurrent registration conflicts are not guaranteed to produce the same response. Registration always creates a `STUDENT`; the request cannot assign a privileged role.

Login request:

```json
{
  "email": "<student-email>",
  "password": "<account-password>"
}
```

Representative login response:

```json
{
  "accessToken": "<jwt-access-token>",
  "tokenType": "Bearer",
  "expiresIn": 3600,
  "userId": 123,
  "fullName": "<student-name>",
  "email": "<student-email>",
  "role": "STUDENT"
}
```

Send the returned token with each protected request:

```http
Authorization: Bearer <jwt-access-token>
```

### Student

| Method | Path | JWT required | Role | Query parameters / request body | Purpose |
|---|---|---|---|---|---|
| GET | `/api/students` | Yes | STUDENT (own profile), ADMIN (all profiles) | None | Returns a list of StudentResponse objects. STUDENT receives a list containing only their own profile; ADMIN receives all student profiles. |
| GET | `/api/students/{id}` | Yes | STUDENT (own profile), ADMIN | Path: `id` | Reads the caller's own profile or an ADMIN-selected profile. |
| POST | `/api/students` | Yes | ADMIN | `StudentRequest`: `fullName`, `email`, optional `phone`, `branch`, `graduationYear`, `cgpa` | Creates a student profile. |
| PUT | `/api/students/{id}` | Yes | STUDENT (own profile), ADMIN | Path: `id`; `StudentRequest` body | Updates the caller's own profile or an ADMIN-selected profile. STUDENT cannot change the profile email; ADMIN retains that capability. |
| DELETE | `/api/students/{id}` | Yes | ADMIN | Path: `id` | Deletes a student profile when database constraints permit. |
| GET | `/api/students/me/profile` | Yes | STUDENT | None | Reads the authenticated student's profile, including read-only email. |
| PUT | `/api/students/me/profile` | Yes | STUDENT | Optional JSON fields: `fullName`, `phone`, `branch`, `graduationYear`, `cgpa`, `targetRole` | Updates the authenticated student's editable profile fields. Omitted values are preserved; email, account role, account ID, and account link are not writable. |
| GET | `/api/students/me/skills` | Yes | STUDENT | None | Gets the authenticated student's saved skills. |
| PUT | `/api/students/me/skills` | Yes | STUDENT | JSON: `skills` (maximum 50 names) | Replaces the authenticated student's skill list; `[]` clears it. |
| GET | `/api/students/me/dashboard` | Yes | STUDENT | None | Gets readiness, job-match, application, and missing-skill summaries. |
| GET | `/api/students/me/skill-recommendations` | Yes | STUDENT | None | Gets missing skills ranked by open-job demand, with example jobs. |
| GET | `/api/students/me/learning-roadmap` | Yes | STUDENT | None | Gets role-based required skills, learning plans, and current progress independently of company job listings. |
| PUT | `/api/students/me/learning-roadmap/progress` | Yes | STUDENT | JSON: `skillName`, `status` | Updates progress for a skill in the authenticated student's selected role roadmap. |
| GET | `/api/students/me/placement-analytics` | Yes | STUDENT | Optional: `from`, `to`, `interval` | Gets application counts and trends, shortlisting rate, and learning statistics. |
| GET | `/api/students/me/application-history` | Yes | STUDENT | Optional: `page`, `size` | Gets a page of the caller's applications and recorded status transitions. |
| GET | `/api/students/me/learning-progress-history` | Yes | STUDENT | Optional: `page`, `size` | Gets a page of the caller's learning-progress transitions. |

Self-service routes resolve the student profile from the authenticated JWT principal; request bodies do not select a student or actor. Skill names are trimmed, limited to 80 characters, and normalized case-insensitively; duplicate names are coalesced.

Profile updates validate names (maximum 100 characters), phone numbers (maximum 15 characters), departments (maximum 50 characters), graduation years (2020–2040), CGPA (0–10, up to two decimal places), and target roles against the supported roadmap catalog. The email displayed on the dashboard is read-only.

Manage skills:

```http
PUT /api/students/me/skills
Authorization: Bearer <jwt-access-token>
Content-Type: application/json
```

```json
{
  "skills": ["Java", "Spring Boot", "MySQL"]
}
```

Representative response (also returned by `GET /api/students/me/skills`):

```json
{
  "skills": ["Java", "MySQL", "Spring Boot"]
}
```

### Company

| Method | Path | JWT required | Role | Query parameters / request body | Purpose |
|---|---|---|---|---|---|
| GET | `/api/companies` | Yes | STUDENT, ADMIN | None | Lists company profiles. |
| GET | `/api/companies/{id}` | Yes | STUDENT, ADMIN | Path: `id` | Gets a company profile. |
| POST | `/api/companies` | Yes | ADMIN | `CompanyRequest`: `companyName`, `industry`, optional `website`, `location`, `description` | Creates a company profile. |
| PUT | `/api/companies/{id}` | Yes | ADMIN | Path: `id`; `CompanyRequest` body | Updates a company profile. |
| PUT | `/api/companies/{id}/owner` | Yes | ADMIN | Path: `id`; JSON: `userId` | Assigns an existing COMPANY user as the company's owner. |
| DELETE | `/api/companies/{id}` | Yes | ADMIN | Path: `id` | Deletes a company when database constraints permit. |

COMPANY users do not have access to company-profile read endpoints. Their job and application operations are scoped to their assigned company.

Company creation request:

```json
{
  "companyName": "<company-name>",
  "industry": "<industry>",
  "website": "https://<company-domain>",
  "location": "<location>",
  "description": "<company-description>"
}
```

### Jobs

| Method | Path | JWT required | Role | Query parameters / request body | Purpose |
|---|---|---|---|---|---|
| GET | `/api/jobs` | Yes | STUDENT, COMPANY, ADMIN | Optional: `status`, `companyId`, `keyword` | Searches jobs. COMPANY results are restricted to the assigned company. |
| GET | `/api/jobs/page` | Yes | STUDENT, COMPANY, ADMIN | Optional: `status`, `companyId`, `keyword`, `page`, `size` | Paginated version of job search. |
| GET | `/api/jobs/{id}` | Yes | STUDENT, COMPANY, ADMIN | Path: `id` | Gets a job; COMPANY users can access only their assigned company's jobs. |
| GET | `/api/jobs/{jobId}/skill-match` | Yes | STUDENT | Path: `jobId` | Compares the caller's skills with the job's required skills. |
| POST | `/api/jobs` | Yes | COMPANY, ADMIN | `JobRequest` body | Creates a job. COMPANY uses its assigned company; ADMIN supplies `companyId`. |
| PUT | `/api/jobs/{id}` | Yes | COMPANY, ADMIN | Path: `id`; `JobRequest` body | Updates a job, with company ownership checks for COMPANY users. |
| DELETE | `/api/jobs/{id}` | Yes | COMPANY, ADMIN | Path: `id` | Deletes a job, with company ownership checks for COMPANY users. |

Search `status` values are `OPEN` and `CLOSED`; `companyId` must be positive. The unpaginated route returns a list. Use `/api/jobs/page` for bounded results; `page` defaults to 0 and must be non-negative, and `size` defaults to 20 and must be between 1 and 100. COMPANY searches are always restricted to the assigned company, regardless of a supplied `companyId`.

Paginated job request:

```http
GET /api/jobs/page?status=OPEN&keyword=Java&page=0&size=20
Authorization: Bearer <jwt-access-token>
```

Representative paginated response:

```json
{
  "content": [
    {
      "id": 101,
      "title": "<job-title>",
      "companyId": 25,
      "description": "<job-description>",
      "location": "<location>",
      "jobType": "FULL_TIME",
      "minimumCgpa": 7.0,
      "requiredSkills": "Java,Spring Boot,MySQL",
      "salaryMin": 50000.00,
      "salaryMax": 80000.00,
      "applicationDeadline": "2027-01-31",
      "status": "OPEN",
      "createdAt": "2026-12-01T10:00:00"
    }
  ],
  "page": 0,
  "size": 20,
  "totalElements": 1,
  "totalPages": 1,
  "hasNext": false,
  "hasPrevious": false
}
```

`JobRequest` requires `title`, `description`, `location`, `jobType`, `applicationDeadline`, and `status`. `companyId`, `minimumCgpa`, `requiredSkills`, `salaryMin`, and `salaryMax` are optional in the DTO; `companyId` is required for ADMIN-created jobs and ignored in favor of the assigned company for COMPANY users. Job types are `FULL_TIME`, `INTERNSHIP`, and `PART_TIME`. The deadline must be today or later, salary values cannot be negative, and `salaryMax` cannot be less than `salaryMin`.

Company job creation request (COMPANY role; `companyId` is assigned by the server):

```http
POST /api/jobs
Authorization: Bearer <jwt-access-token>
Content-Type: application/json
```

```json
{
  "title": "<job-title>",
  "description": "<job-description>",
  "location": "<location>",
  "jobType": "FULL_TIME",
  "minimumCgpa": 7.0,
  "requiredSkills": "Java,Spring Boot,MySQL",
  "salaryMin": 50000.00,
  "salaryMax": 80000.00,
  "applicationDeadline": "2027-01-31",
  "status": "OPEN"
}
```

Job creation returns HTTP `201 Created` with a `JobResponse` containing the job fields shown in the paginated listing example above.

Representative job skill-match response:

```json
{
  "jobId": 101,
  "jobTitle": "<job-title>",
  "totalRequiredSkills": 3,
  "matchedSkills": ["Java", "MySQL"],
  "missingSkills": ["Spring Boot"],
  "matchedCount": 2,
  "missingCount": 1,
  "matchPercentage": 66.67
}
```

### Job Applications

| Method | Path | JWT required | Role | Query parameters / request body | Purpose |
|---|---|---|---|---|---|
| POST | `/api/applications` | Yes | STUDENT | JSON: `jobId` | Applies to an open job; a student may apply to a given job once. |
| GET | `/api/applications` | Yes | STUDENT, COMPANY, ADMIN | None | Lists applications visible to the caller. |
| GET | `/api/applications/page` | Yes | STUDENT, COMPANY, ADMIN | Optional: `page`, `size` | Paginated version of the application list. |
| GET | `/api/applications/{id}` | Yes | STUDENT, COMPANY, ADMIN | Path: `id` | Gets an application subject to student/company ownership checks. |
| PATCH | `/api/applications/{id}/status` | Yes | COMPANY, ADMIN | Path: `id`; JSON: `status` | Reviews a pending application as `SHORTLISTED` or `REJECTED`. |
| PATCH | `/api/applications/{id}/withdraw` | Yes | STUDENT | Path: `id`; no body | Withdraws the student's own pending application. |

Students see their own applications, COMPANY users see applications for their assigned company's jobs, and ADMIN can see all. The unpaginated endpoint returns a list. `/api/applications/page` defaults to `page=0` and `size=20`; page must be non-negative and size must be from 1 to 100. The response includes `content`, `page`, `size`, `totalElements`, `totalPages`, `hasNext`, and `hasPrevious`.

Apply request:

```http
POST /api/applications
Authorization: Bearer <jwt-access-token>
Content-Type: application/json
```

```json
{
  "jobId": 101
}
```

Representative response:

```json
{
  "applicationId": 501,
  "studentId": 42,
  "studentName": "<student-name>",
  "jobId": 101,
  "jobTitle": "<job-title>",
  "companyId": 25,
  "companyName": "<company-name>",
  "status": "PENDING",
  "appliedAt": "2026-12-07T10:15:00",
  "updatedAt": "2026-12-07T10:15:00"
}
```

Application creation and successful status changes record transition-history events in the same transaction. A company owner or ADMIN can update a pending application:

```http
PATCH /api/applications/501/status
Authorization: Bearer <jwt-access-token>
Content-Type: application/json
```

```json
{
  "status": "SHORTLISTED"
}
```

The status-update response uses the same `ApplicationResponse` fields shown above, with the new status. Only `SHORTLISTED` and `REJECTED` are accepted for review; only `PENDING` applications can be reviewed or withdrawn.

### Admin

| Method | Path | JWT required | Role | Query parameters / request body | Purpose |
|---|---|---|---|---|---|
| POST | `/api/admin/company-users` | Yes | ADMIN | `RegistrationRequest`: `fullName`, `email`, `password` | Creates a COMPANY user account. Assign its company separately with `PUT /api/companies/{id}/owner` (listed under Company). |

This request uses the registration validation limits: name up to 100 characters, valid email up to 254 characters, and password from 8 to 72 characters. It returns HTTP `201 Created` with `id`, `fullName`, `email`, and `role`.

### Learning roadmap and progress examples

`GET /api/students/me/learning-roadmap` requires STUDENT and a JWT. Students choose a target role through the existing `PUT /api/students/me/profile` endpoint, for example `{"targetRole":"Java Backend Developer"}`. Supported values are `Java Backend Developer`, `Python Developer`, `Full Stack Developer`, `Frontend Developer`, `Backend Developer`, `React Developer`, `Android Developer`, `iOS Developer`, `Data Analyst`, `Data Scientist`, `Machine Learning Engineer`, `AI Engineer`, `DevOps Engineer`, `Cloud Engineer`, `Cybersecurity Analyst`, `Software Engineer`, `QA Automation Engineer`, `Database Administrator`, `Data Engineer`, and `.NET Developer`. The roadmap uses the role catalog and the student's saved skills; it does not depend on open company jobs. Skills already in the student's saved skill list are shown as mastered, while stored progress records remain available for the selected role. Estimates total outstanding learning days only.

Representative roadmap response:

```json
{
  "studentName": "<student-name>",
  "targetRole": "Java Backend Developer",
  "availableTargetRoles": [
    "Java Backend Developer",
    "Python Developer",
    "Full Stack Developer",
    "Frontend Developer",
    "Backend Developer",
    "React Developer",
    "Android Developer",
    "iOS Developer",
    "Data Analyst",
    "Data Scientist",
    "Machine Learning Engineer",
    "AI Engineer",
    "DevOps Engineer",
    "Cloud Engineer",
    "Cybersecurity Analyst",
    "Software Engineer",
    "QA Automation Engineer",
    "Database Administrator",
    "Data Engineer",
    ".NET Developer"
  ],
  "totalRecommendedSkills": 11,
  "totalEstimatedDurationDays": 111,
  "roadmap": [
    {
      "skillName": "Java",
      "priority": "HIGH",
      "learningLevel": "BEGINNER",
      "estimatedDurationDays": 14,
      "description": "Build a foundation in modern Java syntax, object-oriented design, and core APIs.",
      "learningObjectives": [
        "Use classes, interfaces, collections, and exceptions.",
        "Write and run a small Java application."
      ],
      "learningResources": [
        {"title":"Java Learning","url":"https://dev.java/learn/"},
        {"title":"Java SE 21 Documentation","url":"https://docs.oracle.com/en/java/javase/21/"}
      ],
      "progressStatus": "NOT_STARTED",
      "mastered": false
    }
  ],
  "completedSkills": 0,
  "inProgressSkills": 0,
  "notStartedSkills": 11,
  "progressPercentage": 0.00
}
```

The example omits the remaining roadmap entries for brevity. With no target role selected, `roadmap` is empty and `availableTargetRoles` can be used to present the role selector.

Update a role-roadmap skill using `PUT /api/students/me/learning-roadmap/progress` (STUDENT, JWT required):

```json
{
  "skillName": "Java",
  "status": "IN_PROGRESS"
}
```

Allowed progress statuses are `NOT_STARTED`, `IN_PROGRESS`, and `COMPLETED`. The response is:

```json
{
  "skillName": "Java",
  "progressStatus": "IN_PROGRESS"
}
```

Successful progress updates also write a learning-progress transition-history event in the same transaction.

### Placement analytics and history examples

`GET /api/students/me/placement-analytics` requires STUDENT and a JWT. Optional query parameters are `from=YYYY-MM-DD`, `to=YYYY-MM-DD`, and `interval=DAY|WEEK|MONTH` (default `MONTH`). Date boundaries are inclusive and filter by application submission date (`appliedAt`); status counts use current statuses. The shortlisting rate is `SHORTLISTED / (SHORTLISTED + REJECTED) × 100`; pending and withdrawn applications are excluded, and both the denominator and rate are returned. Learning statistics use current recommended skills and are independent of the date range.

Example request:

```http
GET /api/students/me/placement-analytics?from=2026-12-01&to=2026-12-31&interval=WEEK
Authorization: Bearer <jwt-access-token>
```

Representative response:

```json
{
  "studentName": "<student-name>",
  "from": "2026-12-01",
  "to": "2026-12-31",
  "dateBoundariesInclusive": true,
  "dateFilterSemantics": "from and to are inclusive appliedAt dates; application status counts use current statuses for matching submissions; learning statistics use current recommended skills and are independent of these dates.",
  "interval": "WEEK",
  "totalApplications": 3,
  "pendingApplications": 1,
  "shortlistedApplications": 1,
  "rejectedApplications": 1,
  "withdrawnApplications": 0,
  "shortlistingRateDenominator": 2,
  "shortlistingRate": 50.00,
  "submissionTrends": [
    {
      "periodStart": "2026-11-30",
      "applicationCount": 2
    }
  ],
  "learningProgress": {
    "totalRecommendedSkills": 3,
    "completedSkills": 1,
    "inProgressSkills": 1,
    "notStartedSkills": 1,
    "completionPercentage": 33.33
  },
  "historyCoverage": {
    "legacyApplicationStatusTransitionsAvailable": false,
    "legacyLearningProgressTransitionsAvailable": false,
    "details": "Application submission dates remain available from appliedAt. Application status and learning progress transitions are available only from when history recording began; legacy transitions are not reconstructed."
  }
}
```

Student history endpoints require STUDENT and a JWT:

| Endpoint | Parameters | Ordering |
|---|---|---|
| `GET /api/students/me/application-history` | `page` defaults to 0; `size` defaults to 20 and must be 1–100 | Applications by `appliedAt` descending, then ID descending; each entry's transitions are oldest first. |
| `GET /api/students/me/learning-progress-history` | `page` defaults to 0; `size` defaults to 20 and must be 1–100 | `changedAt` descending, then history ID descending. |

Both return `content`, `page`, `size`, `totalElements`, `totalPages`, `hasNext`, and `hasPrevious`. History responses also include `legacyTransitionsMayBeMissing`; it is `true` because earlier transitions were not backfilled.

Representative application-history response:

```json
{
  "content": [
    {
      "applicationId": 501,
      "jobId": 101,
      "jobTitle": "<job-title>",
      "companyId": 25,
      "companyName": "<company-name>",
      "currentStatus": "SHORTLISTED",
      "appliedAt": "2026-12-07T10:15:00",
      "updatedAt": "2026-12-08T11:00:00",
      "statusHistory": [
        {
          "fromStatus": null,
          "toStatus": "PENDING",
          "changedAt": "2026-12-07T10:15:00"
        },
        {
          "fromStatus": "PENDING",
          "toStatus": "SHORTLISTED",
          "changedAt": "2026-12-08T11:00:00"
        }
      ]
    }
  ],
  "page": 0,
  "size": 20,
  "totalElements": 1,
  "totalPages": 1,
  "hasNext": false,
  "hasPrevious": false,
  "legacyTransitionsMayBeMissing": true
}
```

Representative learning-progress-history response:

```json
{
  "content": [
    {
      "skillName": "Java",
      "previousStatus": null,
      "newStatus": "IN_PROGRESS",
      "changedAt": "2026-12-07T10:30:00",
      "actorUserId": 42
    }
  ],
  "page": 0,
  "size": 20,
  "totalElements": 1,
  "totalPages": 1,
  "hasNext": false,
  "hasPrevious": false,
  "legacyTransitionsMayBeMissing": true
}
```

History coverage starts when transition recording was introduced. Legacy application or learning-progress transitions are not reconstructed.

### Common HTTP statuses and errors

Successful operations commonly return `200 OK` for reads and updates, `201 Created` for resource creation, `202 Accepted` for public student registration, and `204 No Content` for deletes.

| Status | Meaning in this API |
|---|---|
| `400 Bad Request` | Request validation failed, JSON could not be read, a date or pagination value is invalid, or the request contains an invalid business input. |
| `401 Unauthorized` | A protected request lacks authentication, the JWT is invalid or expired, or login credentials are incorrect. |
| `403 Forbidden` | The authenticated role is not permitted to perform the operation or an access check denies it. |
| `404 Not Found` | A requested student, company, job, application, or required profile does not exist. Ownership-scoped lookups may return 404 rather than disclose another user's resource. |
| `409 Conflict` | A duplicate student-profile email, duplicate application, incompatible application transition, company-owner conflict, or database integrity constraint prevents the change. Public duplicate student registration is the exception: it returns the same generic `202` response. |
| `503 Service Unavailable` | JWT signing/authentication is not configured correctly, such as a missing or too-short signing secret. |

Authentication/security handlers return a JSON `message`. Domain validation and resource handlers generally return Spring `ProblemDetail` responses with a status and detail. Error details are not uniform across all modules.

## Testing

Run the complete test suite:

```bash
mvn test
```

Run a clean production-source compile:

```bash
mvn clean compile
```

**Latest isolated verification (2026-12-14):** `mvn package` passed 280 tests (277 passed, 0 failed/errors, 3 skipped) and produced the backend JAR. Frontend `npm test` passed 9 tests and `npm run build` succeeded. Playwright passed all 3 student, company, and admin workflows against a disposable MySQL database, including profile editing and a safe code-execution submission. A production-profile startup applied Flyway migrations 1–11 and passed health/readiness probes. The unused Spring Security generated-user auto-configuration is excluded; dev/prod startup logs were verified not to emit a generated password, and JWT workflows still pass. This is not a production-readiness approval: no production deployment was available, the worktree remains dirty, and the observed Piston container is privileged and lacks memory/PID limits.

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
- Students can update their name, phone, department, graduation year, CGPA, and target career role; the account email remains read-only.
- Placement readiness and skill recommendations are heuristic, data-dependent signals based on current skills, open jobs, and application records.
- Application and learning-history coverage starts when history recording was introduced. Earlier status/progress transitions are not available and are not backfilled.
- Analytics reports current application statuses for submissions in the selected date range; it does not reconstruct historical status as-of each date.
- The model does not track selected, offer, or hired outcomes. Shortlisting metrics must not be interpreted as placement counts.
- Learning-roadmap recommendations are based on the selected career role and saved student skills, not job availability. Learning resources are curated external references and their availability may change.
- The default CORS origin is intended for local development; production deployments must configure their actual frontend origin and protect environment secrets appropriately.
