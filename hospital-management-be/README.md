# Hospital Management – Backend API

Spring Boot 3.2 REST API for the Hospital Management System. See the [root README](../README.md) for the full-stack overview, module table and API summary.

## Tech stack

- Java 21
- Spring Boot 3.2.5 (Web, Data JPA, Validation, Security)
- MySQL 8 + Flyway migrations + Hibernate/JPA
- Redis (JWT token blacklist for logout)
- JWT via `jjwt` 0.12.6
- springdoc-openapi (Swagger UI)
- Lombok
- Maven (`mvnw` wrapper included)

## Requirements

- JDK 21
- MySQL 8 with a schema named `hospital_data`
Redis is recommended, not strictly required at runtime: the JWT blacklist check is skipped with a warning if Redis cannot be reached, and logout revocation is not enforced until Redis is back.

## Configuration

Settings live in `src/main/resources/application.properties`. Every environment-specific value can be overridden with an environment variable; secrets have no defaults and must be provided at runtime:

| Property | Env var / default | Notes |
| --- | --- | --- |
| `spring.datasource.url` | `DB_HOST` (`172.26.80.1`), `DB_PORT` (`3306`), `DB_NAME` (`hospital_data`) | MySQL 8 URL with `useSSL=false`, `allowPublicKeyRetrieval=true`, `serverTimezone=UTC`, `characterEncoding=UTF-8` for local development; override `SPRING_DATASOURCE_URL` where TLS is required |
| `spring.datasource.username` / `password` | `DB_USERNAME` / `DB_PASSWORD` (required) | No defaults |
| `spring.datasource.hikari.*` | `DB_POOL_MAX_SIZE` (`10`), `DB_POOL_MIN_IDLE` (`2`), `DB_CONNECTION_TIMEOUT_MS` (`30000`) | Connection pool tuning |
| `spring.data.redis.host` / `port` | `REDIS_HOST` (`localhost`), `REDIS_PORT` (`6379`) | |
| `spring.data.redis.timeout` / `connect-timeout` | `REDIS_TIMEOUT` / `REDIS_CONNECT_TIMEOUT` (`2s`) | Fail fast when Redis is unavailable |
| `jwt.secret` | `JWT_SECRET` (required) | Base64-encoded key that decodes to at least 32 bytes, e.g. `openssl rand -base64 32` |
| `jwt.expiration` | `JWT_EXPIRATION_MS` (`72000000`) | Token lifetime in milliseconds (20 hours) |
| `server.port` | `SERVER_PORT` (`8080`) | |
| `spring.flyway.enabled` | `true` | Schema managed by `db/migration/V1__init_db.sql`, `ddl-auto=none` |
| `spring.jpa.open-in-view` / `show-sql` | `false` / `false` | No lazy loading during rendering; SQL logging is off by default |

## Running

```bash
# bash / Git Bash
export DB_USERNAME=root
export DB_PASSWORD=yourpassword
export JWT_SECRET="$(openssl rand -base64 32)"
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```

```powershell
# PowerShell
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "yourpassword"
$env:JWT_SECRET = [Convert]::ToBase64String((1..32 | ForEach-Object { [byte](Get-Random -Maximum 256) }))
.\mvnw.cmd spring-boot:run
```

`DB_HOST`, `DB_PORT`, `DB_NAME`, `REDIS_HOST`, `REDIS_PORT`, `JWT_EXPIRATION_MS`, and `SERVER_PORT` are optional and fall back to the defaults above.

The API starts on **http://localhost:8080**.

- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI JSON: http://localhost:8080/v3/api-docs

## Authentication

- `POST /auth/register`, `POST /auth/login`, `POST /auth/logout`.
- `SecurityConfig` permits only `/auth/login`, `/error`, and the Swagger paths; everything else requires a valid `Authorization: Bearer <token>` header.
- `JwtFilter` validates the token and rejects tokens listed in the Redis blacklist; logout adds the token there until expiry.
- If Redis is unreachable, `JwtFilter` and logout log a warning and continue without the blacklist (fail-open), so a Redis outage cannot take down every page.
- Passwords are hashed with BCrypt (strength 12).
- No role-based authorization is enforced yet.

> Note: `POST /auth/register` is currently not in the `permitAll` list, so calling it unauthenticated returns 401.

## Package structure

Feature-based packages under `com.hospital`, each with `controller`, `service`, `repository`, `specification`, `entity`, and `dto/request` + `dto/response`:

`auth`, `patient`, `doctor`, `speciality`, `appointment`, `timeslot`, `diagnose`, `treatment`, `medicalrecord`, `billing`, `status`, `report`, `user`

Shared packages:

- `common/config` — JPA, Swagger, web/CORS config and the JPA `AuditorAwareImpl`
- `common/entity` — `BaseEntity`
- `common/dto` — shared paging and base DTOs (`PageResponse`, `BaseRequestDto`, `BaseResponseDto`)
- `common/security` — `SecurityConfig`, `JwtFilter`, `JwtService`, user-details integration
- `common/exception` — business exceptions and global error handler
- `redis` — Redis config and token blacklist service

Cross-feature references (e.g. an appointment pointing at a patient) are explicit imports of the owning feature's entity or DTO; `BookRequestDto`/`BookResponseDto` live in the `appointment` package alongside the other booking DTOs.

## API conventions

- List/search: `POST {prefix}/search` with filter, paging and sort fields in the body.
- Create: `POST {prefix}/{plural}` (e.g. `POST /patient/patients`).
- Update: `PUT {prefix}/update` with the id in the request body.
- Delete: `DELETE {prefix}/{id}`.
- Booking: `POST /appointment/book` and `POST /appointment/book-with-paid` require `timeSlotsId` from `GET /time-slots/available/{doctorId}`; the slot must be `AVAILABLE` and belong to the requested doctor, and booking marks it `BOOKED`.
- See Swagger UI or the root README table for the complete endpoint list.

## Database migrations

Flyway creates the schema on first start from `src/main/resources/db/migration/V1__init_db.sql` (tables: `patient`, `speciality`, `doctor`, `appointment_status`, `time_slots`, `appointment`, `diagnose`, `treatment`, `medical_record`, `billing`, `users`).

## Tests

```bash
./mvnw test
```

- `HospitalSystemApplicationTests` — context load (requires the configured MySQL and Redis instances).
- `ReportServiceTest` — unit tests for the reports aggregation and trend logic (no database required).
- `JwtFilterTest` — verifies revoked tokens are rejected and that a Redis outage does not block requests.
- `AppointmentServiceBookTest` — verifies booking links + marks the chosen slot `BOOKED` and rejects unavailable or wrong-doctor slots.

Run without a database: `./mvnw -Dtest=ReportServiceTest,JwtFilterTest,AppointmentServiceBookTest test`.

## Known limitations

- Token revocation is fail-open: when Redis is down, requests are allowed without the blacklist check and revocations are not enforced.
- No role-based access control.
- The local-development JDBC default uses `useSSL=false`; override `SPRING_DATASOURCE_URL` when connecting over TLS.
- No `.env` loader or secrets manager: credentials and `JWT_SECRET` must be exported in the process environment.
- No Docker or CI configuration.
