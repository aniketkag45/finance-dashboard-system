# Finance Dashboard Backend

Spring Boot backend for the finance dashboard assignment. The project implements user and role management, financial record management, dashboard summary APIs, JWT authentication, soft delete, pagination, search, and rate limiting.

Verified locally:
- PostgreSQL runtime profile works with `mvn spring-boot:run`
- H2 test profile works with `mvn test`
- `POST /auth/login`, `POST /records`, and `GET /dashboard/summary` all work with JWT

## Tech Stack

- Java 21
- Spring Boot
- Spring Security with JWT bearer tokens
- Spring Data JPA
- PostgreSQL for primary storage
- H2 for local fallback
- JWT-only authentication for protected endpoints

## Core Roles

- Admin: manage users and full record lifecycle
- Analyst: read records and dashboard insights
- Viewer: view dashboard summary only

## Features

- User creation, status updates, and role assignment
- Create, view, update, delete, filter, paginate, and search financial records
- Dashboard summary, recent activity, and monthly trend endpoints
- Soft delete for records
- JWT login flow with stateless security
- Rate limiting per IP
- Validation and structured error handling

## Prerequisites

- Java 21 JDK installed
- Maven 3.14+ installed
- PostgreSQL 16 (optional - H2 fallback available)

## Setup and Installation

### 1. Clone the Repository
```bash
git clone https://github.com/aniketkag45/finance-dashboard-system.git
cd dashboard
```

### 2. Environment Configuration
The `.env` file contains local development settings and is ignored by Git for security. Create your own `.env` file with these variables:

```bash
# .env file (LOCAL DEVELOPMENT ONLY - NEVER COMMIT TO GIT)
# This is an EXAMPLE with default/placeholder values for local testing
# In production, evaluator should use REAL secure values

DB_HOST=localhost
DB_PORT=5432
DB_NAME=dashboard_db
DB_USER=postgres
DB_PASSWORD=postgres                    # Example value - use real password in production
JWT_SECRET=your-long-random-secret-key-here    # Example - generate random 32+ char string in production
JWT_EXPIRATION_MS=86400000              # Token expiry: 24 hours
SPRING_PROFILES_ACTIVE=postgres         # Use 'postgres' for local dev with PostgreSQL
```

**Important Notes:**
- The `.env` file is NOT included in the Git repository (see `.gitignore`). This ensures real secrets are never exposed on GitHub.
- **Local development** uses `postgres` profile (requires PostgreSQL running)
- **Tests automatically use `h2` profile** (no database setup needed - see "Run Tests" section)
- **Production** uses environment variables set by the company's deployment system
- The application does **not** use HTTP Basic authentication; protected routes require a Bearer JWT from `/auth/login`

### 3. Build the Project
```bash
mvn clean install
```

### 4. Run Tests
```bash
mvn test
```

**Important:** Tests use H2 in-memory database (not PostgreSQL) for these reasons:
- Tests are **fast and isolated** - no external database needed
- Tests run reliably on any machine with Java installed
- PostgreSQL is reserved for local development (`mvn spring-boot:run`) and production
- This is **industry standard practice** - unit/integration tests don't need real databases

**Test Results:** 16 tests covering authentication, user management, record operations, and dashboard analytics - all passing.

**Test Configuration:**
- Unit tests: Use mocks and stubs (no database)
- Integration test (`DashboardApplicationTests`): Uses H2 in-memory database via `@ActiveProfiles("h2")`
- Runs in ~5-10 seconds without any external setup

### 5. Start the Application

#### Option A: PostgreSQL Profile (Recommended)
```bash
# Ensure PostgreSQL is running, then:
mvn spring-boot:run
```

#### Option B: H2 Profile (In-Memory Database)
```bash
SPRING_PROFILES_ACTIVE=h2 mvn spring-boot:run
```

#### Option C: Docker Compose (Both Database + App)
```bash
docker-compose up
```

The application starts on `http://localhost:8080`

## Swagger / OpenAPI

Swagger UI is enabled for this project.

- Swagger UI: `http://localhost:8080/swagger-ui/index.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`

Notes:
- Start the application first (`mvn spring-boot:run`) before opening Swagger UI.
- Public documentation endpoints are allowed in security config, so Swagger UI can be opened without JWT.

## Default Endpoints

### Authentication

- `POST /auth/login`

### Users

- `POST /users` - admin only
- `GET /users` - admin only
- `PATCH /users/{id}/status` - admin only

### Records

- `POST /records` - admin only
- `GET /records` - admin and analyst
- `GET /records/filter` - admin and analyst
- `GET /records/page` - admin and analyst
- `GET /records/search` - admin and analyst
- `PUT /records/{id}` - admin only
- `DELETE /records/{id}` - admin only

### Dashboard

- `GET /dashboard/summary` - admin, analyst, viewer
- `GET /dashboard/recent` - admin, analyst, viewer
- `GET /dashboard/trends/monthly` - admin, analyst, viewer

## Data Model Summary

- User: id, name, email, password, role, isActive
- FinancialRecord: id, amount, type, category, date, notes, createdBy, deleted, deletedAt

## Validation and Error Handling

- Request DTOs use bean validation annotations
- Errors return appropriate HTTP status codes
- Invalid or unauthorized requests are rejected by Spring Security and the exception handler

## Security Model

The application uses JWT bearer tokens only. Users log in with `POST /auth/login`, receive a token, and pass it in the `Authorization: Bearer <token>` header for protected endpoints. HTTP Basic auth is disabled.

## Example API Usage

### 1. Login (Get JWT Token)
Use a real user that exists in PostgreSQL. If the database is empty, create the first admin user first with `POST /users`, then log in with that admin's email and password.

```cmd
curl -X POST http://localhost:8080/auth/login ^
-H "Content-Type: application/json" ^
-d "{\"email\":\"admin@dashboard.com\",\"password\":\"Admin@123\"}"
```

The response returns a JWT token plus the user role and expiry.

Example admin creation request:
```cmd
curl -X POST http://localhost:8080/users ^
-H "Content-Type: application/json" ^
-d "{\"name\":\"Admin User\",\"email\":\"admin@dashboard.com\",\"password\":\"Admin@123\",\"role\":\"ADMIN\",\"isActive\":true}"
```

### 2. Create Financial Record (With Token)
```cmd
curl -X POST http://localhost:8080/records ^
-H "Authorization: Bearer <YOUR_TOKEN>" ^
-H "Content-Type: application/json" ^
-d "{\"amount\":5000,\"type\":\"INCOME\",\"category\":\"Salary\",\"date\":\"2026-04-05\",\"notes\":\"Monthly salary\"}"
```

### 3. View Dashboard Summary (Any Authenticated User)
```cmd
curl -i -H "Authorization: Bearer <YOUR_TOKEN>" http://localhost:8080/dashboard/summary
```

### 4. Search Records
```cmd
curl -i -H "Authorization: Bearer <YOUR_TOKEN>" "http://localhost:8080/records/search?q=salary&page=0&size=5&sortBy=date&dir=desc"
```

### 5. Update or Delete a Record
```cmd
curl -X PUT http://localhost:8080/records/3 ^
-H "Authorization: Bearer <YOUR_TOKEN>" ^
-H "Content-Type: application/json" ^
-d "{\"amount\":6000,\"type\":\"INCOME\",\"category\":\"Salary\",\"date\":\"2026-04-05\",\"notes\":\"Updated salary\"}"

curl -X DELETE http://localhost:8080/records/3 ^
  -H "Authorization: Bearer <YOUR_TOKEN>"
```

## Project Structure

```
dashboard/
├── src/main/java/com/finance/dashboard/
│   ├── DashboardApplication.java (Entry point)
│   ├── controller/
│   │   ├── AuthController.java (Login endpoint)
│   │   ├── UserController.java (User management)
│   │   ├── RecordController.java (Financial records CRUD)
│   │   └── DashboardController.java (Analytics & insights)
│   ├── service/
│   │   ├── UserService.java
│   │   ├── RecordService.java
│   │   ├── DashboardService.java
│   │   └── JwtService.java
│   ├── model/
│   │   ├── User.java
│   │   └── FinancialRecord.java
│   ├── repository/
│   │   ├── UserRepository.java
│   │   └── RecordRepository.java
│   ├── security/
│   │   ├── SecurityConfig.java
│   │   ├── JwtAuthenticationFilter.java
│   │   ├── RateLimitFilter.java
│   │   └── DatabaseUserDetailsService.java
│   ├── dto/ (Data Transfer Objects)
│   ├── enums/ (Role, RecordType)
│   └── exception/ (Global error handling)
├── src/main/resources/
│   ├── application.yaml (Core configuration)
│   ├── application-postgres.yaml (PostgreSQL profile)
│   ├── application-h2.yaml (H2 profile)
│   └── data.sql (Sample data)
├── src/test/java/ (16 unit tests)
├── pom.xml (Maven dependencies & build config)
├── .env (Local environment variables - NEVER commit)
├── docker-compose.yml (PostgreSQL + pgAdmin setup)
└── README.md (This file)
```

## Tested Role Matrix

| Action | Admin | Analyst | Viewer |
|---|---:|---:|---:|
| Login | Yes | Yes | Yes |
| View dashboard | Yes | Yes | Yes |
| View records | Yes | Yes | No |
| Create/update/delete records | Yes | No | No |
| Manage users | Yes | No | No |

## Notes and Assumptions

- User management is admin-only by design.
- Soft-deleted records are excluded from all list and dashboard views.
- Search accepts either `q` or `keyword`.
- The project prefers correctness and clarity over unnecessary complexity.

## Assignment Mapping (Evaluator Quick View)

This project is aligned with the Finance Data Processing and Access Control Backend assignment as follows:

| Assignment Requirement | Implementation in This Project |
|---|---|
| 1. User and Role Management | `POST /users`, `GET /users`, `PATCH /users/{id}/status`; roles: ADMIN, ANALYST, VIEWER; active/inactive user status supported |
| 2. Financial Records Management | Full CRUD via `/records`; supports type/category/date/amount filtering, pagination, and search |
| 3. Dashboard Summary APIs | `/dashboard/summary`, `/dashboard/recent`, `/dashboard/trends/monthly` provide aggregate and trend data |
| 4. Access Control Logic | Enforced in Spring Security with role-based endpoint authorization and JWT-authenticated requests |
| 5. Validation and Error Handling | DTO validation, structured error responses, and HTTP status codes for invalid/unauthorized operations |
| 6. Data Persistence | PostgreSQL used for runtime data persistence; H2 in-memory profile used for tests and quick local fallback |

Optional enhancements implemented in this submission:
- JWT authentication (`/auth/login` + Bearer tokens)
- Pagination and search APIs
- Soft delete for records
- Rate limiting (per IP)
- Unit/integration tests
- Swagger/OpenAPI documentation

Tradeoffs and practical choices:
- Tests use H2 for speed and isolation instead of a shared external PostgreSQL instance.
- Runtime uses PostgreSQL to reflect real-world persistence behavior.
- Security is stateless JWT-based API auth (no HTTP session, no Basic auth).

## Requirements Checklist ✅

### Core Requirements
- ✅ **User & Role Management** - Create users with roles (Admin/Analyst/Viewer), status updates
- ✅ **Financial Records CRUD** - Create, read, update, delete financial records
- ✅ **Dashboard APIs** - Summary, recent activity, monthly trends
- ✅ **JWT Authentication** - Login with JWT bearer tokens
- ✅ **Soft Delete** - Records marked as deleted but not removed from DB
- ✅ **Pagination** - /records/page endpoint with page/size parameters
- ✅ **Search** - /records/search endpoint with keyword/q parameter
- ✅ **Rate Limiting** - 60 requests per minute per IP
- ✅ **Input Validation** - Bean validation on all DTOs
- ✅ **Error Handling** - Structured error responses with HTTP status codes

### Enhanced Features (Beyond Requirements)
- ✅ **Role-Based Access Control (RBAC)** - Different endpoints for different roles
- ✅ **Filtering** - /records/filter endpoint with amount, type, category filters
- ✅ **Stateless Security** - SessionCreationPolicy.STATELESS for API design
- ✅ **Comprehensive Tests** - 16 unit tests covering all core functionality
- ✅ **Docker Support** - docker-compose.yml for containerized development
- ✅ **H2 Fallback** - Works without PostgreSQL using in-memory database
- ✅ **Environment Configuration** - .env file for local development secrets

## Test Coverage

**Total Tests: 16** (All Passing ✅)

| Test Class | Tests | Coverage |
|---|---:|---|
| AuthControllerTest | 3 | Login success/failure, JWT token generation |
| DashboardApplicationTests | 1 | Spring Boot application startup |
| DashboardServiceTest | 3 | Summary aggregation, recent transactions, monthly trends |
| RecordServiceTest | 5 | CRUD operations, soft delete, filtering, pagination |
| UserServiceTest | 4 | User creation, email uniqueness, password encoding, status updates |

**Run Tests:**
```bash
mvn test                              # Run all tests
mvn test -Dtest=RecordServiceTest    # Run specific test class
mvn test -Dtest=RecordServiceTest#createRecord* # Run specific test method
```

## Troubleshooting

### Login Returns 500 or 401
```bash
# Make sure you are using a real user that exists in PostgreSQL.
# Also ensure the JSON body is escaped correctly in Windows cmd.
```

### Basic Auth Returns 403
```bash
# This is expected. The application uses JWT bearer tokens, not HTTP Basic.
```

### Port Already in Use
```bash
# Use different port
mvn spring-boot:run -Dspring-boot.run.arguments="--server.port=8090"
```

### PostgreSQL Connection Error
```bash
# Switch to H2 in-memory database
SPRING_PROFILES_ACTIVE=h2 mvn spring-boot:run
```

### JWT Token Expired
```bash
# Increase expiration time in .env
JWT_EXPIRATION_MS=604800000  # 7 days instead of 1 day
```

### Maven Build Issues
```bash
mvn clean                           # Clean build artifacts
mvn dependency:resolve              # Resolve dependencies
mvn dependency:tree                 # View dependency tree
```

## Additional Notes for Evaluator

- **Security - CRITICAL:** All secrets use environment variables. The `.env` file is in `.gitignore` and **NEVER committed to GitHub**. The example `.env` values shown in README are **placeholders only for local testing** - not real secrets. You must create your own `.env` file with secure values before running in any environment.
- **Authentication:** No HTTP Basic auth. Use `/auth/login` to obtain a JWT and send it as `Authorization: Bearer <token>`.
- **Build:** Maven 3.14+ with Java 21 JDK required. Run `mvn clean verify` for full validation.
- **Database:** PostgreSQL 16 recommended, but H2 fallback works for quick testing without database setup.
- **Code Quality:** Follows Spring Boot best practices with proper layer separation (Controller → Service → Repository).
- **Testing:** Each test is independent, uses mocks/stubs, and verifies specific behavior. Run `mvn test` to execute all 16 tests.
- **No Hardcoded Secrets:** All sensitive values (passwords, API keys, JWT secrets) are externalized as environment variables. Production deployment should use secure secret management (Azure Key Vault, AWS Secrets Manager, etc.).
