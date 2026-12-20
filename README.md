# Hospital Management System

A full-stack hospital management application:

- **`hospital-management-be/`** — Spring Boot 3.2 REST API (Java 21, MySQL, Flyway, Spring Security + JWT, Redis)
- **`hospital-management-fe/`** — Angular 17.3 single-page app (Bootstrap 5, ng-bootstrap, ng-select, ngx-translate with English/Arabic and RTL)

Each subproject has its own README with setup details:
[backend](hospital-management-be/README.md) · [frontend](hospital-management-fe/README.md)

## Repository layout

```
Hospital-System/
├── hospital-management-be/   # Spring Boot backend (Maven)
│   └── src/main/java/com/hospital/
│       ├── auth/             # login, register, logout
│       ├── patient/          # patients
│       ├── doctor/           # doctors
│       ├── speciality/       # medical specialities
│       ├── appointment/      # appointments and booking
│       ├── timeslot/         # doctor time slots
│       ├── diagnose/         # diagnoses
│       ├── treatment/        # treatments
│       ├── medicalrecord/    # medical records
│       ├── billing/          # billing
│       ├── status/           # appointment status lookup
│       ├── report/           # dashboard aggregates for the reports page
│       ├── user/             # user administration
│       ├── common/           # config, security, exceptions, shared base entity and DTOs
│       └── redis/            # Redis config and JWT token blacklist
└── hospital-management-fe/   # Angular frontend
    └── src/app/
        ├── core/             # auth, guards, interceptors, layout, shared components
        └── pages/            # one folder per feature module
```

Every backend feature package is self-contained: `controller/`, `service/`, `repository/`, `specification/` (where filtering exists), `entity/`, `dto/request/`, `dto/response/`. Only cross-cutting pieces live in `common/` (`common/entity/BaseEntity`, `common/dto` paging/base DTOs).

## Modules

| Module | Backend package | API prefix | Frontend route |
| --- | --- | --- | --- |
| Authentication | `auth` | `/auth` | `/login`, `/register` |
| Patients | `patient` | `/patient` | `/patients` |
| Doctors | `doctor` | `/doctor` | `/doctors` |
| Specialities | `speciality` | `/speciality` | `/specialities` |
| Appointments | `appointment` | `/appointment` | `/appointments` |
| Time slots | `timeslot` | `/time-slots` | `/appointment-slots` |
| Diagnoses | `diagnose` | `/diagnose` | `/diagnoses` |
| Treatments | `treatment` | `/treatment` | `/treatments` |
| Medical records | `medicalrecord` | `/medical-record` | `/medical-records` |
| Billing | `billing` | `/billing` | `/billing` |
| Users | `user` | `/user` | — |
| Reports | `report` | `/report` | `/reports` |

## Prerequisites

| Tool | Version |
| --- | --- |
| JDK | 21 |
| MySQL | 8.x |
| Redis | 7.x (recommended: JWT logout uses a Redis token blacklist; if Redis is unreachable the check is skipped with a warning) |
| Node.js | 18.19+ or 20.11+ |
| npm | 8+ |

## Quick start

### 1. Database

Create an empty schema named `hospital_data`. Flyway applies `hospital-management-be/src/main/resources/db/migration/V1__init_db.sql` on startup (`ddl-auto=none`).

### 2. Backend

`application.properties` is environment-driven: MySQL defaults to `DB_HOST=172.26.80.1`, `DB_PORT=3306`, `DB_NAME=hospital_data` (override with `DB_HOST`/`DB_PORT`/`DB_NAME`, or `SPRING_DATASOURCE_URL` for TLS), and Redis defaults to `localhost:6379` (`REDIS_HOST`/`REDIS_PORT`). Export the required credentials and JWT signing key before starting the backend:

```bash
export DB_USERNAME=root
export DB_PASSWORD=yourpassword
export JWT_SECRET="$(openssl rand -base64 32)"   # Base64 key, >= 32 bytes
```

On PowerShell use `$env:DB_USERNAME = "root"` etc.; see [backend README](hospital-management-be/README.md#configuration) for all supported variables. Ensure Redis is running if you need token revocation.

Run:

```bash
cd hospital-management-be
./mvnw spring-boot:run      # Windows: mvnw.cmd spring-boot:run
```

The API listens on **http://localhost:8080**. Swagger UI: **http://localhost:8080/swagger-ui.html**.

### 3. Frontend

```bash
cd hospital-management-fe
npm install
npm start
```

The app runs on **http://localhost:4200**; `/api/*` is proxied to `http://localhost:8080` by `proxy.conf.json` (the `/api` prefix is stripped).

## Authentication

- `POST /auth/login` is the only public endpoint (plus Swagger and `/error`).
- Every other endpoint requires `Authorization: Bearer <token>`.
- Tokens are JWTs signed with `jwt.secret` (from the `JWT_SECRET` env var) and valid for `jwt.expiration` (`JWT_EXPIRATION_MS`, 20 hours by default). Logged-out tokens are blacklisted in Redis until they expire.
- Redis is only checked for revocation. If it is unreachable, the API logs a warning and continues without the blacklist check, so revoked tokens stay valid until they expire.
- The frontend stores the token in `sessionStorage` and attaches it via `auth-token.interceptor.ts`; `authGuard` protects all application routes.
- There is no role-based authorization yet: all authenticated users can call every endpoint.

## API overview

Full, always-current documentation is available through Swagger UI. Summary of the controller paths:

| Area | Endpoints |
| --- | --- |
| Auth | `POST /auth/register`, `POST /auth/login`, `POST /auth/logout` |
| Patients | `POST /patient/search`, `GET /patient/{id}`, `POST /patient/patients`, `PUT /patient/update`, `DELETE /patient/{id}`, `GET /patient/history/{id}` |
| Doctors | `POST /doctor/search`, `GET /doctor/{id}`, `POST /doctor/doctors`, `PUT /doctor/update`, `DELETE /doctor/{id}`, `POST /doctor/start` |
| Specialities | `POST /speciality/search`, `GET /speciality/{id}`, `POST /specialities`, `PUT /speciality/update`, `DELETE /speciality/{id}` |
| Appointments | `POST /appointment/search`, `GET /appointment/{id}`, `POST /appointment/appointments`, `PUT /appointment/update`, `DELETE /appointment/{id}`, `POST /appointment/book`, `POST /appointment/book-with-paid`, `PUT /appointment/confirm/{phoneNumber}`, `GET /appointment/current-patient`, `PUT /appointment/next` |
| Time slots | `POST /time-slots/search`, `GET /time-slots/{id}`, `POST /time-slots/time-slots`, `PUT /time-slots/update`, `DELETE /time-slots/{id}`, `POST /time-slots/generate`, `GET /time-slots/available/{doctorId}` |
| Diagnoses | `GET /diagnose/diagnoses`, `GET /diagnose/{id}`, `POST /diagnose/diagnoses`, `PUT /diagnose/update`, `DELETE /diagnose/{id}` |
| Treatments | `GET /treatment/treatments`, `GET /treatment/{id}`, `POST /treatment/treatments`, `PUT /treatment/update`, `DELETE /treatment/{id}` |
| Medical records | `POST /medical-record/search`, `GET /medical-record/{id}`, `POST /medical-record/medical-records`, `PUT /medical-record/update`, `DELETE /medical-record/{id}`, `GET /medical-record/medical-record-patient-id/{id}` |
| Billing | `POST /billing/search`, `GET /billing/{id}`, `POST /billing/billings`, `PUT /billing/update`, `DELETE /billing/{id}` |
| Status lookup | `GET /status/statuses` |
| Users | `GET /user/users`, `GET /user/{id}`, `PUT /user/update`, `DELETE /user/{id}` |
| Reports | `GET /report/summary` |

Conventions: list/search endpoints are `POST …/search` with filter + paging bodies; create endpoints are `POST` on the plural collection path; updates are `PUT …/update` with the id in the body; deletes are `DELETE /{id}`.

## Known limitations

- **`POST /auth/register` is not permitted by `SecurityConfig`** (only `/auth/login`, Swagger and `/error` are public), so self-registration currently fails with 401.
- **Test coverage is still thin** — the backend has a context-load test plus unit tests for the reports service; the frontend has no spec files.
- **No `.env` loader or secrets manager** — DB credentials and `JWT_SECRET` must be exported in the process environment; the local JDBC default also uses `useSSL=false` (override `SPRING_DATASOURCE_URL` for TLS).
- **No CI pipeline, Docker setup, or root build script**; the two projects are built and run independently.
