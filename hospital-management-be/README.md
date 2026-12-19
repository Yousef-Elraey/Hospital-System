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

Settings live in `src/main/resources/application.properties`:

| Property | Notes |
| --- | --- |
| `spring.datasource.url` | Defaults to `jdbc:mysql://172.26.80.1:3306/hospital_data` — change to your host |
| `spring.datasource.username` / `password` | Read from env vars `DB_USERNAME` / `DB_PASSWORD` |
| `spring.data.redis.host` / `port` | Defaults to `localhost:6379` — change to your host |
| `spring.data.redis.timeout` / `connect-timeout` | `2s` so an unreachable Redis fails fast instead of hanging requests |
| `jwt.secret`, `jwt.expiration` | Signing key and token lifetime (ms); default 20 hours |
| `spring.flyway.enabled` | `true`; schema is managed by `db/migration/V1__init_db.sql`, `ddl-auto=none` |

## Running

```bash
export DB_USERNAME=root
export DB_PASSWORD=yourpassword
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```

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

Run without a database: `./mvnw -Dtest=ReportServiceTest,JwtFilterTest test`.

## Known limitations

- Token revocation is fail-open: when Redis is down, requests are allowed without the blacklist check and revocations are not enforced.
- No role-based access control.
- `jwt.secret` and the DB/Redis hosts are hard-coded in `application.properties`.
- No Docker or CI configuration.
