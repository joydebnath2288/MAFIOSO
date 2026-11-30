# MAFIOSO REST & WebSocket API Documentation

All API endpoints are served under the same origin through Nginx (`/api/v1/*` and `/ws/*`).
All mutating HTTP methods (`POST`, `PUT`, `DELETE`) require an active session and a valid `X-CSRF-Token` header (obtained via `GET /api/v1/auth/csrf`), except SSLCOMMERZ server callbacks.

## 1. Public & Health Endpoints

| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/api/v1/health` | Application liveness check |
| `GET` | `/api/v1/health/database` | MySQL `SELECT 1` connectivity and latency |
| `GET` | `/api/v1/auth/csrf` | Issue/refresh session-bound CSRF token |
| `POST` | `/api/v1/auth/register` | Register new `STUDENT` account |
| `POST` | `/api/v1/auth/login` | Authenticate user and create `HttpSession` |
| `POST` | `/api/v1/auth/logout` | Invalidate current session |
| `GET` | `/api/v1/auth/me` | Return authenticated user profile (`401` if unauthenticated) |
| `GET` | `/api/v1/public/universities` | Search/filter active UK universities (`search`, `city`, `degreeLevel`, `page`, `size`) |
| `GET` | `/api/v1/public/universities/filters` | Distinct active cities, subjects, and universities for filter dropdowns |
| `GET` | `/api/v1/public/universities/{id}` | Get active university details with active BSc/MSc courses |
| `GET` | `/api/v1/public/courses` | Search/filter active courses (`search`, `universityId`, `degreeLevel`, `subject`, `page`, `size`) |
| `GET` | `/api/v1/public/scholarships` | Search/filter active scholarships (`search`, `universityId`, `degreeLevel`, `upcomingOnly`, `page`, `size`) |

## 2. Student Endpoints (`STUDENT` role + strict ownership)

| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/api/v1/student/dashboard` | Student dashboard summary (profile completeness, recent applications, assigned consultant) |
| `GET` / `PUT` | `/api/v1/student/profile` | View or update own student academic/passport profile |
| `GET` / `POST` | `/api/v1/student/applications` | List own applications or submit a new BSc/MSc application |
| `GET` | `/api/v1/student/applications/{id}` | View owned application dossier, status history, and documents |
| `GET` | `/api/v1/student/applications/{id}/visa-checklist` | Initialize (if needed) and view owned application's UK Student Visa checklist |
| `PUT` | `/api/v1/student/applications/{id}/visa-checklist/{itemId}` | Update item status (`PENDING`, `IN_PROGRESS`, `SUBMITTED`) and `studentNotes` |
| `GET` / `POST` | `/api/v1/student/documents` | List own documents or upload general document (`multipart/form-data`) |
| `GET` / `POST` | `/api/v1/student/applications/{id}/documents` | List or upload documents linked to owned application |
| `GET` | `/api/v1/student/accommodation-guides` | Browse active UK housing guides (`search`, `city`, `type`, `page`, `size`) |
| `GET` | `/api/v1/student/accommodation-guides/cities` | List distinct cities/regions for active accommodation guides |
| `GET` / `POST` | `/api/v1/student/consultations` | List own consultations or request a new consultation (auto-associates assigned consultant) |
| `PUT` | `/api/v1/student/consultations/{id}/cancel` | Cancel own `REQUESTED`, `CONFIRMED`, or `RESCHEDULED` consultation |
| `GET` | `/api/v1/student/payments/fees` | Applicable fee schedule |
| `GET` | `/api/v1/student/payments` | List own payments |
| `POST` | `/api/v1/student/payments/initiate` | Initiate SSLCOMMERZ payment session |
| `POST` | `/api/v1/student/payments/{id}/verify` | Re-verify pending payment with SSLCOMMERZ |
| `GET` | `/api/v1/student/payments/{id}/receipt` | Get verified payment receipt JSON |
| `GET` | `/api/v1/student/payments/{id}/receipt/download` | Download verified HTML receipt |

## 3. Consultant Endpoints (`CONSULTANT` or `ADMIN`; Consultants restricted to assigned caseload)

| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/api/v1/consultant/dashboard` | Consultant caseload metrics and recent assigned items |
| `GET` | `/api/v1/consultant/assigned-students` | List students actively assigned to consultant |
| `GET` | `/api/v1/consultant/assigned-students/{id}` | View assigned student profile, apps, and documents |
| `GET` | `/api/v1/consultant/applications` | List assigned applications |
| `GET` | `/api/v1/consultant/applications/{id}` | View assigned application dossier |
| `PUT` | `/api/v1/consultant/applications/{id}/status` | Update assigned application progress status |
| `GET` | `/api/v1/consultant/applications/{id}/visa-checklist` | View/initialize visa checklist for assigned application |
| `PUT` | `/api/v1/consultant/applications/{id}/visa-checklist/{itemId}` | Update checklist verification status (`PENDING`, `IN_PROGRESS`, `SUBMITTED`, `VERIFIED`, `NOT_APPLICABLE`) and `consultantNotes` |
| `PUT` | `/api/v1/consultant/documents/{id}/review` | Approve/reject document for assigned student |
| `GET` | `/api/v1/consultant/consultations` | List consultations assigned to consultant (`search`, `status`, `dateFrom`, `dateTo`, `page`, `size`) |
| `PUT` | `/api/v1/consultant/consultations/{id}` | Confirm, reschedule, add meeting link/location, complete, or cancel assigned consultation |
| `GET` | `/api/v1/consultant/payments` | List payments for assigned students |

## 4. Admin Endpoints (`ADMIN` role strictly enforced)

| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/api/v1/admin/dashboard` | Platform-wide metrics and recent activity |
| `GET` / `PUT` | `/api/v1/admin/students`, `/students/{id}`, `/students/{id}/status` | Student directory and account status management |
| `GET` / `POST` / `PUT` | `/api/v1/admin/consultants`, `/consultants/{id}`, `/consultants/{id}/status` | Provision and manage consultant accounts |
| `GET` / `PUT` | `/api/v1/admin/applications`, `/applications/{id}`, `/applications/{id}/status` | Platform-wide application inspection and status control |
| `POST` / `DELETE` | `/api/v1/admin/applications/{id}/assign-consultant` | Assign, reassign, or remove consultant assignment |
| `GET` / `PUT` | `/api/v1/admin/applications/{id}/visa-checklist`, `.../visa-checklist/{itemId}` | Admin visa checklist verification and notes |
| `PUT` | `/api/v1/admin/documents/{id}/review` | Admin document review |
| `GET` / `POST` / `PUT` / `DELETE` | `/api/v1/admin/universities`, `/universities/{id}` | Full CRUD for UK universities |
| `GET` / `POST` / `PUT` / `DELETE` | `/api/v1/admin/courses`, `/courses/{id}` | Full CRUD for UK university BSc/MSc courses |
| `GET` / `POST` / `PUT` / `DELETE` | `/api/v1/admin/scholarships`, `/scholarships/{id}` | Full CRUD for UK scholarships |
| `GET` / `POST` / `PUT` / `DELETE` | `/api/v1/admin/visa-checklist-templates`, `/visa-checklist-templates/{id}` | Full CRUD for reusable GOV.UK visa checklist templates |
| `GET` / `POST` / `PUT` / `DELETE` | `/api/v1/admin/accommodation-guides`, `/accommodation-guides/{id}` | Full CRUD for UK accommodation guides |
| `GET` / `PUT` | `/api/v1/admin/consultations`, `/consultations/{id}` | List all consultations, assign/reassign consultants, and manage statuses |
| `GET` / `POST` | `/api/v1/admin/payments`, `/payments/{id}/verify` | Payment oversight and gateway re-verification |

## 5. Shared Protected & WebSocket Endpoints

- `GET /api/v1/documents/{id}/download`: Stream private document download (owner student, assigned consultant, or admin).
- `GET /api/v1/chat/conversations`, `POST /api/v1/chat/conversations`, `GET /api/v1/chat/conversations/{id}/messages`, `POST /api/v1/chat/conversations/{id}/read`, `GET /api/v1/chat/unread-count`.
- `WS /ws/chat`: Authenticated real-time WebSocket chat endpoint.
- `WS /ws/health`: WebSocket proxy health check.
