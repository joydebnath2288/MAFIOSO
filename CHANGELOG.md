# Changelog

All notable changes to MAFIOSO are documented in this file.

## [0.8.0] - 2026-12-01 — Milestone 8: Production Readiness, Security Hardening, Testing & Deployment

### Added
- Forward-only `V007__audit_logs_and_security_hardening.sql` migration creating `audit_logs` table, paired with `AuditLog`, `AuditLogResponse`, `AuditLogDAO`/`AuditLogDAOImpl`, `AuditLogService`/`AuditLogServiceImpl` (with secret redaction and fail-safe persistence), and `GET /api/v1/admin/audit-logs`.
- Audit event recording across authentication, consultant provisioning/assignment, account status changes, document reviews, payment callbacks/verifications, and UK study services CRUD.
- Production deployment stack: `compose.prod.yaml`, `.env.production.example`, `frontend/nginx/prod.conf` (HTTP->HTTPS redirect, ACME challenge, TLS 1.2/1.3, HSTS, CSP, rate limiting, `wss://` proxy), and hardened `backend/tomcat/server.xml` (`ErrorReportValve`, `RemoteIpValve`, non-root `mafioso` user in `backend/Dockerfile`).
- Fallback `ApiErrorServlet` and `WEB-INF/web.xml` `<error-page>` JSON error handlers suppressing stack traces and server version disclosures.
- Operational scripts under `scripts/ops/`: `backup-db.sh/.ps1`, `backup-documents.sh/.ps1`, `restore-db.sh/.ps1`, and `smoke-test.sh/.ps1`.
- Documentation: `docs/PRODUCTION_DEPLOYMENT.md` and `docs/SECURITY_CHECKLIST.md`.

### Security
- Enforced TLS 1.2+ (`SSLSocketFactory`), live-mode HTTPS checks, and URL credential redaction on `IOException` in `SslCommerzHttpClient`.
- Enforced strict non-empty `Origin` checks in `WebSocketOriginUtil` when `APP_ENV=production` and disabled `allowPublicKeyRetrieval` when `DB_USE_SSL=true`.
- Added `Permissions-Policy` and HTTPS `Strict-Transport-Security` in `SecurityHeadersFilter`, and moved theme initialization out of inline `<script>` to `/theme-init.js` for strict `script-src 'self'` CSP.

## [0.7.0] - 2026-11-30 — Milestone 7: UK Study Services

### Added
- Forward-only `V006__uk_study_services_schema.sql` migration adding `universities`, `courses`, `scholarships`, `visa_checklist_templates`, `application_visa_checklists`, `accommodation_guides`, and `consultations` tables, plus idempotent seeding of 10 baseline GOV.UK Student Visa checklist items.
- Layered Java 8 backend (`PublicDirectoryController`, `StudentController`, `ConsultantController`, `AdminController`, `UkDirectoryService`, `VisaChecklistService`, `AccommodationGuideService`, `ConsultationService`, and JDBC DAOs) with role-based access, ownership checks, `http://`/`https://` URL validation, and `last_verified_at` tracking.
- Public **UK Universities & Courses** directory (`/universities`, `/universities/:id`) with search, degree-level (`BSC`/`MSC`), city, and subject filters, server-side pagination, official source links, and Student quick-apply pre-fill.
- Live backend-driven public **Scholarships** directory (`/scholarships`) and Student **Scholarship Finder** (`/student/scholarships`).
- Application-linked **UK Student Visa Checklist** (`VisaChecklistPanel`, `/student/visa-checklist`, embedded in Student and Staff application details) with GOV.UK guidance links, student progress tracking, and consultant/admin verification.
- Student **UK Accommodation Guidance** (`/student/accommodation`) and **Consultation Scheduling** (`/student/consultations`) with automatic assigned-consultant pairing.
- Consultant **Consultations** management (`/staff/consultations`) and Admin CRUD consoles (`/staff/uk-directory`, `/staff/scholarships`, `/staff/visa-checklists`, `/staff/accommodation`, `/staff/consultations`).

## [0.2.0] - 2026-11-25 — Milestone 2: Authentication & Role-Based Authorization

### Added
- Forward-only `V002__users_and_auth_schema.sql` migration creating the `users` table with unique normalized email, role/status check constraints, and startup `DatabaseMigrationRunner` for already-initialized volumes.
- BCrypt password hashing (`at.favre.lib:bcrypt:0.10.2`), server-side `ValidationUtil`, `LoginRateLimiter`, and `UserDAO`/`AuthService` layered backend.
- Server-side `HttpSession` authentication (`AuthenticationFilter`), session-bound `X-CSRF-Token` validation (`CsrfFilter`), centralized role authorization (`AuthorizationFilter` / `AuthorizationPolicy`), and `SecurityHeadersFilter` ordered in `WEB-INF/web.xml`.
- Tomcat 9 `META-INF/context.xml` configuring `SameSite=Lax` cookies and `RemoteIpValve` for Nginx reverse proxy headers.
- Authentication endpoints (`GET /api/v1/auth/csrf`, `POST /api/v1/auth/register`, `POST /api/v1/auth/login`, `POST /api/v1/auth/logout`, `GET /api/v1/auth/me`) and role-protected placeholder endpoints (`/api/v1/student/dashboard`, `/api/v1/consultant/dashboard`, `/api/v1/admin/dashboard`).
- Secure one-time initial administrator bootstrap service and CLI utilities (`AdminBootstrapCli`, `ConsultantProvisionCli`) with zero hardcoded passwords.
- React `AuthContext`, `useAuth` hook, `ProtectedRoute`, `PublicOnlyRoute`, `/login`, `/register`, `/student/dashboard`, `/staff/dashboard`, and `/unauthorized` views with in-memory CSRF token management.

## [0.1.0] - 2026-11-25 — Milestone 1: Project Foundation & Dockerization

### Added
- Java 8 / Servlet 4.0 Maven WAR backend (`ROOT.war`) compatible with Apache Tomcat 9.
- Environment-driven `DatabaseConfig` and reusable JDBC `DatabaseUtil` for MySQL 8.
- Thread-safe Jackson `JsonUtil` and DTO payloads.
- Health-check endpoints (`GET /api/v1/health`, `GET /api/v1/health/database`) and WebSocket proxy probe (`WS /ws/health`).
- React + Vite + React Router frontend with initial landing page and live system health diagnostics page.
- Multi-stage Dockerfiles for backend (`maven:3.9.9-eclipse-temurin-8` -> `tomcat:9.0.124-jdk8-temurin-noble`) and frontend (`node:22.23.5-alpine3.23` -> `nginx:1.28.3-alpine3.23`).
- Nginx reverse proxy configuration for SPA fallback, `/api/`, and `/ws/` WebSocket upgrades.
- `compose.yaml` orchestrating `frontend`, `backend`, and `db` (`mysql:8.0.46-oraclelinux9`) on an isolated internal network with persistent volumes for MySQL and private student document storage.
- Minimal MySQL initialization scripts (`database/schema.sql`, `database/seed.sql`, `database/init/`, `database/migrations/`).
- Architecture, database design, Docker, and development guides under `docs/` and `docker/`.
