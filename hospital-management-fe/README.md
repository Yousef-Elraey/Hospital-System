# Hospital Management – Angular Frontend

Angular 17.3 single-page app for the Hospital Management backend (Spring Boot). See the [root README](../README.md) for the full-stack overview and module table.

## Requirements

- **Node.js** v18.19+ (or v20.11+ / v22+)
- **npm** 8+
- The backend running on **http://localhost:8080** (with MySQL and Redis)

## Setup

```bash
npm install
```

## Development

```bash
npm start
```

The dev server runs on **http://localhost:4200**. Requests to `/api/*` are proxied to `http://localhost:8080` with the `/api` prefix stripped (configured in `proxy.conf.json`, enabled in `angular.json` under the `development` configuration).

## Build

```bash
npm run build
```

Output goes to `dist/hospital-management-fe/`.

## Features

- **Authentication** – Login against `POST /auth/login` and registration via `POST /auth/register`; the JWT is stored in `sessionStorage`, attached by `auth-token.interceptor.ts`, and all app routes are protected by `authGuard`. Signing out clears the local session only (it does not call `POST /auth/logout`, so the token stays valid until it expires). No role-based UI yet.
- **Dashboard** – Links to every module (patients, doctors, appointments, appointment slots, reports, billing, medical records, treatments, diagnoses).
- **Patients** – Search, list, view, add, edit, delete.
- **Doctors** – Search, list, view, add, edit, delete.
- **Specialities** – List, view, add, edit, delete.
- **Appointments** – Search, list, view, add, edit, delete; **Add** and **Book** flows pick a doctor's available time slot from `GET /time-slots/available/{doctorId}` (filtered by appointment type) instead of entering a free date/time, and submit its `timeSlotsId`. The Book flow creates the patient + appointment, including a "book with paid" option. The service also wraps the backend queue endpoints (`current-patient` / `next`), but no UI uses them yet.
- **Appointment slots** – Generate slots (real `POST /time-slots/generate`), and a list page for doctor time slots.
- **Diagnoses** – List, view, add, edit, delete.
- **Treatments** – List, view, add, edit, delete.
- **Medical records** – Search, list, view, add, edit, delete (linked to patients and doctors).
- **Billing** – Search, list, view, add, edit, delete (linked to patients).
- **Reports** – Live analytics dashboard from `GET /report/summary`: KPI cards, patient registrations, gender/speciality breakdowns, top doctors, monthly revenue, appointments by status, and recent billing. Rendered with Chart.js.
- **Localization** – English and Arabic with RTL support (`assets/i18n/en.json`, `ar.json`, language toggle in the layout).

## UI stack

- Angular 17.3 standalone components with lazy-loaded routes
- Bootstrap 5, ng-bootstrap, ng-select, Angular CDK/Material
- Font Awesome icons
- Chart.js via ng2-charts for the reports dashboard
- `@ngx-translate/core` for i18n
- Interceptors in `core/interceptors/`: token attachment, global loading indicator, and API error feedback

## Project structure

```
src/app/
├── core/
│   ├── auth/           # auth service, guard, request/response models
│   ├── components/     # layout, breadcrumb, dialogs, pagination, etc.
│   ├── interceptors/   # auth token, loading, API feedback
│   ├── models/         # shared pagination DTO
│   ├── services/       # api-http wrapper, loading, locale, confirm dialog
│   └── utils/          # date and error helpers
└── pages/
    ├── login/, register/, dashboard/, reports/
    ├── patients/, doctors/, specialities/, treatments/, diagnoses/
    ├── appointments/, time-slots/, billing/, medical-records/
    └── common/         # hospital datepicker and audit fields DTO
```

Each feature page under `pages/` contains:

- `components/` — list, view, add, edit components (some also have `book` or shared form components)
- `models/request/` and `models/response/` — typed DTOs
- `services/` — `HttpClient`-based API service
- `utils/` — feature-specific formatting/date helpers

## Known limitations

- **Appointment slots list still uses dummy data** — `AppointmentSlotService.getSlots` / `deleteSlot` / `deleteSlotsByDoctor` return an in-memory array (only `generateSlots` calls the API). The appointment create/book flows use the real `GET /time-slots/available/{doctorId}` endpoint.
- **Registration depends on a backend fix** — the API currently requires authentication for `POST /auth/register`.
- **No unit or component tests** (no `*.spec.ts` files), despite the Karma builder being configured.
- No environment files — the API base path is hard-coded to `/api` in the services.
