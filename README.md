# StaffSphere – Employee Management System

StaffSphere is a full-stack employee management application built with **Java 17**, **Spring Boot 3.5**, **Spring Data JPA / Hibernate**, **MySQL 8**, and a responsive **Bootstrap 5** admin dashboard served directly by Spring Boot on **http://localhost:8080**.

It supports creating, viewing, searching, filtering, editing and deleting employees, with dashboard statistics calculated live from the database. No employee records or dashboard numbers are hardcoded.

## Features

- **Employee CRUD** — add, list, view details, update and delete employees; auto-generated numeric IDs.
- **Search & filter** — keyword search across first name, last name, full name and email; filter by exact department (case-insensitive); combine both.
- **Live dashboard** — total employees, distinct departments, average salary, total payroll, new hires in the last 30 days, department breakdown and recent employees — all computed from MySQL via `/api/employees/statistics`.
- **Validation** — Jakarta Validation on every incoming payload (`@NotBlank`, `@Email`, `@Positive`, `@NotNull`, `@PastOrPresent`, `@Digits`, `@Size`) plus case-insensitive duplicate-email prevention.
- **Meaningful error responses** — structured JSON for 400 (including per-field `validationErrors`), 404, 409 and 500.
- **Professional Bootstrap 5 UI** — sidebar navigation, responsive mobile drawer, loading indicators, field-level validation messages, success/error toasts, delete confirmation modal, HTML-escaped dynamic content.
- **REST + Fetch API integration** — the frontend calls the Spring Boot REST endpoints using the browser Fetch API and refreshes the view after every successful operation.

## Technology Stack

| Layer | Technology |
| --- | --- |
| Backend | Java 17, Spring Boot 3.5.16, Spring Web (MVC), Spring Data JPA, Hibernate 6, Jakarta Validation, Maven (Maven Wrapper included) |
| Frontend | HTML5, CSS3, vanilla JavaScript (Fetch API), Bootstrap 5.3.3 (CDN) |
| Database | MySQL 8 (`staff_sphere` schema, `employees` table) |
| Testing | JUnit 5, Mockito, MockMvc, TestRestTemplate, H2 (test profile only), optional real-MySQL integration test |
| API tooling | Postman collection in `postman/StaffSphere.postman_collection.json` |

No React, Angular, Node.js or Lombok is used.

## Architecture

```text
Browser (index.html + css/style.css + js/app.js)
        │  Fetch API (JSON)
        ▼
EmployeeController  (/api/employees)          ← REST layer: HTTP status codes, @Valid
        │
        ▼
EmployeeService / EmployeeServiceImpl         ← Business rules, DTO mapping, duplicate-email checks
        │
        ▼
EmployeeRepository (JpaRepository)            ← JPQL search, filters, aggregate statistics
        │
        ▼
MySQL 8  (database: staff_sphere, table: employees)
```

- Constructor injection throughout; no field injection.
- `EmployeeRequest` / `EmployeeResponse` / `EmployeeStatistics` / `DepartmentStats` DTOs keep the API contract separate from the `Employee` JPA entity.
- `GlobalExceptionHandler` (`@RestControllerAdvice`) translates `EmployeeNotFoundException`, `ResourceNotFoundException`, `DuplicateEmailException`, validation errors, malformed JSON and unexpected exceptions into `ErrorResponse` JSON.
- `EntityManager` is not held open during rendering (`spring.jpa.open-in-view=false`).

### Project Structure

```text
StaffSphere/
├── .env.example                        # Template for local DB environment variables (no secrets)
├── .gitignore                          # Ignores target/, .env, logs, IDE files
├── mvnw / mvnw.cmd, .mvn/wrapper/       # Maven Wrapper (Maven 3.10.2)
├── pom.xml                             # Spring Boot parent, dependencies, build
├── README.md
├── database/schema.sql                 # Optional manual MySQL DDL script
├── postman/StaffSphere.postman_collection.json
├── src/main/java/com/staffsphere/
│   ├── StaffSphereApplication.java
│   ├── entity/Employee.java
│   ├── repository/EmployeeRepository.java, DepartmentSummary.java
│   ├── dto/EmployeeRequest.java, EmployeeResponse.java,
│   │      EmployeeStatistics.java, DepartmentStats.java
│   ├── service/EmployeeService.java, impl/EmployeeServiceImpl.java
│   ├── controller/EmployeeController.java
│   └── exception/EmployeeNotFoundException.java, ResourceNotFoundException.java,
│              DuplicateEmailException.java, ErrorResponse.java, GlobalExceptionHandler.java
├── src/main/resources/
│   ├── application.properties          # MySQL datasource config via env vars
│   └── static/index.html, css/style.css, js/app.js
└── src/test/
    ├── resources/application-test.properties       # H2 in-memory (default test profile)
    ├── resources/application-mysql-test.properties # Real MySQL (opt-in profile)
    └── java/com/staffsphere/
        ├── ApplicationSmokeTest.java
        ├── controller/EmployeeControllerIntegrationTest.java
        ├── controller/MySqlIntegrationTest.java
        └── service/impl/EmployeeServiceImplTest.java
```

## Database Setup

1. Ensure **MySQL 8** is running locally on port `3306` (override with `DB_HOST` / `DB_PORT` if needed).
2. The JDBC URL uses `createDatabaseIfNotExist=true`, and `spring.jpa.hibernate.ddl-auto=update` creates/updates the `employees` table automatically on startup. If your MySQL account cannot create databases, create `staff_sphere` manually and run `database/schema.sql`.
3. Supply credentials via environment variables — **never commit real passwords**:

**PowerShell (current session):**
```powershell
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "your_mysql_password"
```

**Windows Command Prompt:**
```cmd
set DB_USERNAME=root
set DB_PASSWORD=your_mysql_password
```

Optional variables: `DB_HOST` (default `localhost`), `DB_PORT` (default `3306`), `DB_NAME` (default `staff_sphere`). You can also set them as OS environment variables or load them from an untracked `.env` file (see `.env.example`).

## Installation & Running

Prerequisites: **JDK 17+**, **MySQL 8**, and internet access for Maven Central dependencies (first build) and Bootstrap 5 CDN (browser).

```powershell
# 1. Build (runs the automated test suite)
.\mvnw.cmd clean package

# 2. Set your MySQL credentials
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "your_mysql_password"

# 3. Start with one Spring Boot command
java -jar target\staff-sphere-1.0.0.jar
```

Open **http://localhost:8080** in your browser.

Alternative single-command run without packaging:
```powershell
.\mvnw.cmd spring-boot:run
```

> Bootstrap CSS and JS load from jsDelivr CDN. Without internet access, Bootstrap styling and the delete modal/toasts will not load; the app falls back to native `confirm()` / `alert()` dialogs.

## API Documentation

Base URL: `http://localhost:8080`. All endpoints return/accept `application/json`.

| Method | Endpoint | Status | Description |
| --- | --- | --- | --- |
| `POST` | `/api/employees` | `201 Created` | Create an employee; includes `Location: /api/employees/{id}` |
| `GET` | `/api/employees` | `200 OK` | List all employees; optional `?keyword=&department=` |
| `GET` | `/api/employees/{id}` | `200 OK` | Get one employee by ID |
| `PUT` | `/api/employees/{id}` | `200 OK` | Update an employee by ID |
| `DELETE` | `/api/employees/{id}` | `204 No Content` | Delete an employee by ID |
| `GET` | `/api/employees/search?keyword=value` | `200 OK` | Search by first name, last name, full name or email (case-insensitive) |
| `GET` | `/api/employees/department/{department}` | `200 OK` | Filter employees by exact department name (case-insensitive) |
| `GET` | `/api/employees/departments` | `200 OK` | Distinct department names from stored records |
| `GET` | `/api/employees/statistics` | `200 OK` | Live dashboard metrics and per-department breakdown |

### Example Request & Response

`POST /api/employees`

```json
{
  "firstName": "Aarav",
  "lastName": "Sharma",
  "email": "aarav.sharma@example.com",
  "phone": "+1 555 010 2345",
  "department": "Engineering",
  "designation": "Software Engineer",
  "salary": 85000.50,
  "joiningDate": "2026-01-15"
}
```

`201 Created`

```json
{
  "id": 1,
  "firstName": "Aarav",
  "lastName": "Sharma",
  "email": "aarav.sharma@example.com",
  "phone": "+1 555 010 2345",
  "department": "Engineering",
  "designation": "Software Engineer",
  "salary": 85000.50,
  "joiningDate": "2026-01-15"
}
```

`GET /api/employees/statistics`

```json
{
  "totalEmployees": 3,
  "departmentCount": 2,
  "averageSalary": 80000.00,
  "totalPayroll": 240000.00,
  "newHiresLast30Days": 1,
  "departmentBreakdown": [
    { "department": "Engineering", "employeeCount": 2, "averageSalary": 85000.00 },
    { "department": "Finance", "employeeCount": 1, "averageSalary": 70000.00 }
  ]
}
```

### Error Responses

All errors share this shape:

```json
{
  "status": 400,
  "error": "Validation Failed",
  "message": "Please correct the highlighted fields.",
  "validationErrors": {
    "firstName": "First name is required",
    "email": "Email must be a valid email address",
    "salary": "Salary must be greater than zero"
  }
}
```

| Situation | Status | `error` |
| --- | --- | --- |
| Invalid/missing required fields, bad date or salary format | `400 Bad Request` | `Validation Failed` or `Bad Request` |
| Employee ID not found (`GET`/`PUT`/`DELETE`) | `404 Not Found` | `Not Found` |
| Duplicate email on create or update | `409 Conflict` | `Conflict` |
| Unexpected server error | `500 Internal Server Error` | `Internal Server Error` |

Validation rules: first and last names, email, phone, department, designation, positive salary and joining date are required; email must be syntactically valid and unique (case-insensitive); joining date must not be in the future; salary has at most 2 decimal places.

### Frontend Integration

`js/app.js` uses the Fetch API against the endpoints above:

- Directory with no filters → `GET /api/employees`
- Keyword only → `GET /api/employees/search?keyword=...`
- Department only → `GET /api/employees/department/{department}`
- Both → `GET /api/employees?keyword=...&department=...`
- Dashboard → `GET /api/employees/statistics` + `GET /api/employees`
- Department dropdown / form suggestions → `GET /api/employees/departments`
- Details / edit prefill → `GET /api/employees/{id}`
- Create / update / delete → `POST`, `PUT`, `DELETE` followed by UI refresh and success toast; errors show field-level messages or error toasts.

## Testing

### Default automated suite (H2 in MySQL compatibility mode)

```powershell
.\mvnw.cmd test
```

18 tests pass:

- `EmployeeServiceImplTest` (9) — Mockito unit tests for CRUD, duplicate-email checks, not-found, search normalization and statistics rounding.
- `EmployeeControllerIntegrationTest` (8) — MockMvc tests for full CRUD lifecycle, combined search/filter, `/search`, `/department/{department}`, `/departments`, `/statistics`, validation 400, duplicate-email 409, malformed date 400, 404 on GET/PUT/DELETE, and static asset serving.
- `ApplicationSmokeTest` (1) — real embedded Tomcat HTTP check for `/`, static assets and API create/search/delete.

### Real MySQL 8 integration test (opt-in)

This test (`MySqlIntegrationTest`, 1 test) verifies live MySQL connectivity, row persistence through `EmployeeRepository`, CRUD, `/search`, `/department/{department}`, statistics, duplicate-email prevention, validation and 404 handling. It cleans up only the records it creates and is skipped by default so `mvn test` works without database credentials:

```powershell
$env:STAFFSPHERE_MYSQL_TEST = "true"
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "your_mysql_password"
.\mvnw.cmd test
```

### Postman

Import `postman/StaffSphere.postman_collection.json` into Postman; it contains all endpoints with an example JSON request body and collection variables (`baseUrl`, `employeeId`). Set `employeeId` to an existing ID before running the by-ID requests.

### Verified in this workspace

- `.\mvnw.cmd clean package` — build succeeds; `target\staff-sphere-1.0.0.jar` produced.
- `.\mvnw.cmd clean test` — 18 passed, 1 skipped (opt-in MySQL test).
- MySQL integration test with `STAFFSPHERE_MYSQL_TEST=true` against MySQL **8.0.46** — passed; `staff_sphere.employees` table created with expected columns, unique email index and `decimal(12,2)` salary.
- Live app started with `java -jar target\staff-sphere-1.0.0.jar` on `http://localhost:8080` and exercised over HTTP: frontend assets (`/`, `/css/style.css`, `/js/app.js`), `POST` 201 + `Location`, `GET` list/by-ID, `/search`, `/department/{department}`, `/departments`, `/statistics`, `PUT` 200, duplicate email 409, invalid input 400 with field errors, missing ID 404, `DELETE` 204, and database cleanup.
- `node --check src\main\resources\static\js\app.js` used once as a syntax check only (Node.js is not a project dependency).

## Remaining Manual Steps & Future Scope

**Manual steps for you**
1. Set `DB_USERNAME` and `DB_PASSWORD` for your local MySQL 8 instance (see Database Setup).
2. Start the app with the one command above and open `http://localhost:8080` in a browser to click through the UI (Bootstrap CDN requires internet).
3. Optionally import the Postman collection or run the opt-in MySQL test.

**Future enhancements**
- Authentication and role-based access control (Spring Security) to protect the admin UI and mutating endpoints.
- Pagination, sorting and bulk operations in the directory.
- Employee documents, leave/attendance tracking, or department management CRUD.
- Audit logging and soft deletes.
- CSV/PDF export, dashboard charts, configurable currency.
- Docker Compose for MySQL 8, CI pipeline, and Flyway/Liquibase migrations.
