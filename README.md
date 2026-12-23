# Department Management API

Small Spring Boot service for managing a directory of departments. Callers register and log in to receive a stateless JWT. A `USER` can read departments. An `ADMIN` can create, update, and delete them.

The Maven artifact is `department-management-api`. Package: `com.gunasekhar.departmentapi`.

## Tech stack

- Java 17, Spring Boot 3.2
- Spring Security with stateless JWTs (jjwt) and BCrypt passwords
- Spring Data JPA and MySQL 8
- Bean Validation and JSON error responses
- springdoc OpenAPI (Swagger UI)
- JUnit 5, Mockito, MockMvc, and H2 for tests
- Docker Compose and GitHub Actions

## Roles

| Action | USER | ADMIN |
| --- | --- | --- |
| `POST /api/auth/register` and `POST /api/auth/login` | public | public |
| `GET /api/auth/me` | yes | yes |
| `GET /api/departments` and `GET /api/departments/{id}` | yes | yes |
| `POST`, `PUT`, and `DELETE` on `/api/departments` | no | yes |

Registration always creates a `USER`. It does not accept a role. An admin account is created at startup only when both `APP_ADMIN_USERNAME` and `APP_ADMIN_PASSWORD` are set. The seeded admin's email is `{username}@localhost`.

The JWT identifies the user (`sub` is the username). On each request the filter loads that user from the database, so the current role is what gets enforced. The `role` claim in the token is informational. There is no server-side session.

## Configuration

Secrets and database credentials come from the environment. None are committed. Copy `.env.example` when you want a starting point.

| Variable | Required | Purpose |
| --- | --- | --- |
| `SPRING_DATASOURCE_URL` | yes | JDBC URL, for example `jdbc:mysql://localhost:3306/departmentdb` |
| `SPRING_DATASOURCE_USERNAME` | yes | Database user |
| `SPRING_DATASOURCE_PASSWORD` | yes | Database password |
| `JWT_SECRET` | yes | HMAC secret, at least 32 characters. `openssl rand -base64 48` |
| `JWT_EXPIRATION_MS` | no | Token lifetime in milliseconds. Default `86400000` (24 hours) |
| `APP_ADMIN_USERNAME` | no | Bootstrap admin username |
| `APP_ADMIN_PASSWORD` | no | Bootstrap admin password, 8–72 characters |
| `PORT` | no | HTTP port. Default `8080` |

Hibernate updates the schema on startup (`ddl-auto: update`). This sample does not ship versioned migrations.

## Run with Docker Compose

Requires Docker.

```bash
cp .env.example .env
# Replace every placeholder in .env, including JWT_SECRET and the passwords.

docker compose up --build
```

The API listens on http://localhost:8080. MySQL is published on port 3306 with database `departmentdb` and user `department`.

## Run locally

Requires JDK 17 or newer and MySQL 8.

```sql
CREATE DATABASE departmentdb CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'department'@'localhost' IDENTIFIED BY 'your-db-password';
GRANT ALL PRIVILEGES ON departmentdb.* TO 'department'@'localhost';
```

```bash
export SPRING_DATASOURCE_URL=jdbc:mysql://localhost:3306/departmentdb
export SPRING_DATASOURCE_USERNAME=department
export SPRING_DATASOURCE_PASSWORD=your-db-password
export JWT_SECRET=$(openssl rand -base64 48)
export APP_ADMIN_USERNAME=admin
export APP_ADMIN_PASSWORD=your-admin-password

./mvnw spring-boot:run
```

Swagger UI: http://localhost:8080/swagger-ui.html

OpenAPI document: http://localhost:8080/v3/api-docs

Health: http://localhost:8080/actuator/health

In Swagger, click **Authorize** and paste the raw JWT. The UI adds the `Bearer` prefix.

## Auth flow

1. `POST /api/auth/register` with a username, email, and password. The response includes a Bearer token and the role `USER`.
2. `POST /api/auth/login` with the username and password to get a new token.
3. Send `Authorization: Bearer <token>` on later requests.
4. `GET /api/auth/me` returns the current username, email, and role. The password hash is never returned.

Usernames and emails are stored in lowercase. Department codes are stored in uppercase and must be unique.

```bash
curl -s -X POST http://localhost:8080/api/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"username":"ada","email":"ada@example.com","password":"correct-horse"}'

curl -s -X POST http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"ada","password":"correct-horse"}'

curl -s http://localhost:8080/api/departments \
  -H "Authorization: Bearer $TOKEN"
```

An admin login uses the bootstrap username and password:

```bash
curl -s -X POST http://localhost:8080/api/departments \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"name":"Engineering","address":"Austin, TX","code":"eng"}'
```

The stored code is `ENG`. `PUT /api/departments/{id}` replaces the department. Every field is required. `DELETE /api/departments/{id}` returns `204`.

List results are paged:

`GET /api/departments?page=0&size=20&sort=name&direction=asc`

`sort` is one of `address`, `code`, `id`, or `name`. `size` is 1–100.

## Errors

Failures return JSON and no stack trace:

```json
{
  "timestamp": "2026-01-01T00:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/departments",
  "fieldErrors": [
    { "field": "code", "message": "Code must be 2-20 letters, digits, underscores, or hyphens" }
  ]
}
```

`fieldErrors` is empty when the failure is not a field validation error. Typical statuses: `400` validation or malformed JSON, `401` missing or invalid credentials/token, `403` wrong role, `404` unknown department, `409` duplicate username, email, or department code.

## Tests

Tests do not need MySQL. They use an in-memory H2 database and a fixed test-only JWT secret.

```bash
./mvnw verify
```

- `DepartmentServiceTest`, `AuthServiceTest`, `JwtServiceTest`, and `AdminSeederTest` are JUnit 5 and Mockito unit tests.
- `DepartmentApiIntegrationTest` boots the application and calls the HTTP API with MockMvc, including register, login, role checks, validation, and OpenAPI.

GitHub Actions runs `./mvnw verify` on pull requests and on pushes to `main`.

## Layout

```
src/main/java/com/gunasekhar/departmentapi
  auth/            register, login, current user
  department/      department CRUD and pagination
  security/        JWT creation and the stateless filter
  user/            accounts, roles, admin bootstrap
  config/          Spring Security and OpenAPI
  exception/       JSON errors
```

## Limitations

- Tokens are not revoked. Logout and password changes do not invalidate a token that has not expired yet. A deleted user fails the next request because the filter loads the account from the database.
- Registration is open. Protect it with a network policy or an invite flow if you expose this service publicly.
- The schema is managed by Hibernate `ddl-auto=update`, which is fine for this sample and a poor fit for production data.
- Tests run on H2 in MySQL compatibility mode. The runtime dialect is MySQL.
