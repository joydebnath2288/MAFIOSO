# MAFIOSO Security Checklist & Hardening Summary

This document summarizes the security controls implemented across Milestones 1–8 and the manual pre-launch verification checklist.

---

## 1. Implemented Application & Infrastructure Controls

| Control Area | Implementation Details |
| --- | --- |
| **Password Hashing** | BCrypt (`at.favre.lib:bcrypt:0.10.2`, configurable cost `12`) via `PasswordUtil`; timing-safe dummy verify on unknown email; `password_hash` excluded from all DTOs and logs. |
| **Session & Cookie Security** | Server-side `HttpSession` (`JSESSIONID`), `HttpOnly=true`, `SameSite=Lax` (`META-INF/context.xml`), `Secure=true` in production (`AppConfig.isSessionCookieSecure()`), session ID rotation via `request.changeSessionId()` on login (`SessionUtil`), full invalidation & cookie clearance on logout, and immediate eviction on disabled/suspended accounts (`AuthenticationFilter`, `WebSocketAuthFilter`). |
| **CSRF Protection** | `CsrfFilter` enforces session-bound `X-CSRF-Token` (`SecureRandom` 32-byte URL-safe token, constant-time `MessageDigest.isEqual`) on all `POST`/`PUT`/`PATCH`/`DELETE` routes under `/api/*`, exempting only SSLCOMMERZ server/gateway form callbacks. |
| **Role & Ownership Authorization** | Centralized `AuthorizationPolicy` + `AuthorizationFilter` enforce `STUDENT`, `CONSULTANT`, and `ADMIN` boundaries server-side; service layers enforce strict cross-student isolation, consultant assigned-student scoping, and admin-only management. |
| **SQL Injection Defense** | 100% `PreparedStatement` parameter binding across all DAO classes (`UserDAOImpl`, `ApplicationDAOImpl`, `ApplicationDocumentDAOImpl`, `PaymentDAOImpl`, `ChatDAOImpl`, `UniversityDAOImpl`, `CourseDAOImpl`, `ScholarshipDAOImpl`, `VisaChecklistDAOImpl`, `AccommodationGuideDAOImpl`, `ConsultationDAOImpl`, `AuditLogDAOImpl`). |
| **Document Vault Security** | Extension allowlist (`pdf`, `png`, `jpg`, `jpeg`, `docx`), executable signature rejection, magic-byte & DOCX ZIP validation, randomized UUID storage filenames, path traversal protection (`DocumentStorageUtil`), storage outside web root (`/var/mafioso/storage/documents`), and authorized streaming downloads (`DocumentController`). |
| **WebSocket (`/ws/chat`) Security** | `WebSocketAuthFilter` + `ChatWebSocketConfigurator` + `ChatWebSocketEndpoint` enforce `Origin` validation (strict in production), `HttpSession` + MySQL active-status check, conversation participation checks, message length/rate limits, and idle timeouts. |
| **Payment (SSLCOMMERZ) Security** | Credentials read exclusively from server environment (`SSLCOMMERZ_STORE_ID`, `SSLCOMMERZ_STORE_PASSWORD`); `SslCommerzHttpClient` enforces TLS 1.2+ and HTTPS in live mode and suppresses query credentials from error messages/logs; payment becomes `SUCCESS` only after server-side Order Validation API confirms `tran_id`, `currency`, and `amount`. |
| **Audit Logging** | `V007` adds `audit_logs` table; `AuditLogServiceImpl` records login successes/failures/lockouts, logout, consultant creation/assignment, account status updates, document reviews, payment callbacks/verifications, and UK directory/template CRUD while redacting sensitive keys (`password`, `store_passwd`, `token`, `csrf`, `secret`). |
| **Error & Header Hardening** | Tomcat `ErrorReportValve` (`showReport="false"`, `showServerInfo="false"`), `RemoteIpValve`, non-root `mafioso` container user (`10001:10001`), `ApiErrorServlet` JSON error fallback in `web.xml`, `SecurityHeadersFilter`, and Nginx `prod.conf` (`HSTS`, `CSP`, `X-Frame-Options`, `X-Content-Type-Options`, `Referrer-Policy`, `Permissions-Policy`, rate limiting). |
| **Network & Volume Isolation** | `compose.prod.yaml` keeps `db:3306` and `backend:8080` unexposed on host interfaces; only Nginx `80`/`443` are published. |

---

## 2. Pre-Launch Manual Verification Checklist

- [ ] `.env.production` created with unique high-entropy `DB_PASSWORD`, `DB_ROOT_PASSWORD`, and live `SSLCOMMERZ_STORE_ID` / `SSLCOMMERZ_STORE_PASSWORD` (not committed to Git).
- [ ] `APP_ENV=production`, `SESSION_COOKIE_SECURE=true`, `SSLCOMMERZ_SANDBOX=false`, `MAFIOSO_BOOTSTRAP_ADMIN_ENABLED=false`, and `WS_ALLOW_EMPTY_ORIGIN=false` verified.
- [ ] DNS `A`/`AAAA` records resolve to the production server and TLS certificate issued via Certbot.
- [ ] Host firewall (`ufw`) permits only `22/tcp`, `80/tcp`, and `443/tcp`.
- [ ] `docker compose -f compose.prod.yaml --env-file .env.production ps` shows `db`, `backend`, and `frontend` healthy with no host ports bound for `3306` or `8080`.
- [ ] `./scripts/ops/smoke-test.sh` passes all checks against `https://<APP_DOMAIN>`.
- [ ] Initial `./scripts/ops/backup-db.sh` and `./scripts/ops/backup-documents.sh` executed and verified, plus cron schedules and off-host backup sync configured.
- [ ] One end-to-end live/sandbox test transaction verified via SSLCOMMERZ Order Validation API and receipt downloaded cleanly.
