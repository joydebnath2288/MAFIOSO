# MAFIOSO — Milestone 8 Plan: Production Deployment, Automated Backups & Security Hardening

> **Status:** Planned (Next Milestone)  
> **Scope:** Production HTTPS/domain deployment, automated database & private document volume backups, and end-to-end security audit hardening for the MAFIOSO modular monolith.

---

## 1. Objectives

Milestone 8 transitions MAFIOSO from a local Docker development stack (`http://localhost`, sandbox payment mode) into a production-ready deployment while preserving all Milestone 1–7 features and persistent data.

---

## 2. Production HTTPS & Domain Deployment

### 2.1 TLS / Edge Termination
- Configure an official domain name (e.g., `app.mafioso-edu.example`) with DNS A/AAAA records pointing to the production host.
- Terminate TLS 1.2 / 1.3 at Nginx (or upstream load balancer) using automated Let's Encrypt / Certbot certificates with HTTP-to-HTTPS (`301`) redirection.
- Enable HSTS (`Strict-Transport-Security: max-age=31536000; includeSubDomains`) only over verified HTTPS.
- Forward `X-Forwarded-Proto: https`, `X-Forwarded-Host`, and `X-Forwarded-For` cleanly to Apache Tomcat 9 (`RemoteIpValve` in `META-INF/context.xml`).

### 2.2 WebSocket (`wss://`) & Reverse Proxy Hardening
- Verify Nginx upgrades `/ws/chat` and `/ws/health` over `wss://` with proper `proxy_read_timeout`, `Origin` validation in `WebSocketAuthFilter` / `ChatWebSocketEndpoint`, and client connection limits.
- Configure Nginx rate limiting (`limit_req_zone`) on `/api/v1/auth/*` and upload endpoints, plus bounded `client_max_body_size` matching `STORAGE_MAX_FILE_BYTES`.

### 2.3 Environment & Secret Hygiene
- Set `APP_ENV=production` and `SESSION_COOKIE_SECURE=true` in production `.env`.
- Disable `MAFIOSO_BOOTSTRAP_ADMIN_ENABLED` after initial admin provisioning.
- Configure live SSLCOMMERZ credentials (`SSLCOMMERZ_SANDBOX=false`, `SSLCOMMERZ_STORE_ID`, `SSLCOMMERZ_STORE_PASSWORD`) and explicit HTTPS `APP_PUBLIC_BASE_URL` / callback URLs.
- Remove host-exposed MySQL port mappings in production (`compose.prod.yaml`) so `db:3306` remains strictly isolated on `mafioso_internal`.

---

## 3. Automated Server Backups & Disaster Recovery

### 3.1 MySQL 8 Automated Backups (`mafioso_mysql_data`)
- Schedule daily `mysqldump --single-transaction --routines --triggers` backups compressed with `gzip` and checksummed (`sha256sum`), retaining daily (7d), weekly (4w), and monthly (6m) snapshots off-host.
- Never mount or run `docker compose down -v` in production scripts.

### 3.2 Private Document Vault Backups (`mafioso_student_documents`)
- Back up `/var/mafioso/storage/documents` incrementally (e.g., encrypted `tar`/snapshot or `rclone`/`restic` sync to off-site object storage) synchronized with the MySQL `application_documents` metadata backups.

### 3.3 Restore Drill Verification
- Document and periodically test a full restore procedure onto a staging container:
  1. Restore `mafioso_db` SQL dump.
  2. Restore `/var/mafioso/storage/documents`.
  3. Verify `DatabaseMigrationRunner` checksums, SHA-256 document downloads, and existing user login/sessions.

---

## 4. Security Audit & Hardening Checklist

1. **Authentication & Session Security**
   - Verify `HttpOnly`, `Secure`, `SameSite=Lax` session cookies under HTTPS.
   - Audit `LoginRateLimiter` thresholds and IP extraction behind trusted proxies.
   - Verify disabled/suspended accounts are evicted immediately on next HTTP or WebSocket action.
2. **CSRF & CORS / Origin Controls**
   - Confirm all mutating `/api/v1/*` endpoints require `X-CSRF-Token` (except SSLCOMMERZ server callbacks validated via SSLCOMMERZ Order Validation API).
   - Restrict WebSocket `Origin` checks in `ChatWebSocketEndpoint` / `WebSocketAuthFilter` strictly to configured production origin(s).
3. **Authorization & IDOR Audit**
   - Re-verify role isolation (`STUDENT`, `CONSULTANT`, `ADMIN`), student ownership checks, and consultant-assignment checks across all Milestone 4–7 endpoints.
4. **HTTP Security Headers & CSP**
   - Tighten `SecurityHeadersFilter` (`Content-Security-Policy`, `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy: strict-origin-when-cross-origin`).
5. **Container & Host Hardening**
   - Run Tomcat and Nginx processes as non-root users where feasible, pin base image digests, configure Docker log rotation (`max-size`, `max-file`), and enable host firewall (`ufw` allowing only `22`, `80`, `443`).
6. **Observability & Alerting**
   - Monitor `/api/v1/health`, `/api/v1/health/database`, container healthchecks, disk usage on `mafioso_mysql_data` / `mafioso_student_documents`, and SSL certificate expiry.

---

## 5. Exit Criteria for Milestone 8

- Application served exclusively over HTTPS with valid TLS certificate and working `wss://` WebSocket chat.
- Automated backup + verified staging restore drill completed with zero data loss.
- Full security audit checklist signed off with zero critical/high findings.
