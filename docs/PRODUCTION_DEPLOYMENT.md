# MAFIOSO Production Deployment Guide

This guide covers deploying **MAFIOSO** using `compose.prod.yaml`, hardened Apache Tomcat 9 (Java 8), Nginx HTTPS/WSS reverse proxy, MySQL 8, and automated backup scripts while preserving persistent Docker volumes.

---

## 1. Server & Host Prerequisites

- **OS:** Linux VPS / Cloud VM (Ubuntu 22.04 LTS or 24.04 LTS recommended), minimum 2 vCPU, 4 GB RAM, 40 GB SSD.
- **Software:**
  - Docker Engine (`>= 24.x`) and Docker Compose plugin (`docker compose version`)
  - Certbot (`certbot`) for Let's Encrypt TLS certificate issuance and renewal
  - `curl`, `gzip`, `sha256sum`, `ufw`
- **Firewall (`ufw`):**
  Allow only SSH (`22`), HTTP (`80`, for ACME challenge & HTTPS redirect), and HTTPS (`443`):
  ```bash
  sudo ufw allow OpenSSH
  sudo ufw allow 80/tcp
  sudo ufw allow 443/tcp
  sudo ufw enable
  ```
  Never open ports `3306`, `3307`, or `8080` to the public internet.

---

## 2. DNS & Domain Configuration

1. Create DNS `A` (and optional `AAAA`) records pointing your production domain (for example `app.mafioso-edu.example`) to your server's public IPv4/IPv6 address.
2. Verify propagation before requesting certificates:
   ```bash
   dig +short A app.mafioso-edu.example
   ```

---

## 3. Configure `.env.production`

1. Clone or pull the repository onto the server (e.g., `/opt/mafioso`).
2. Copy the production template and restrict permissions:
   ```bash
   cp .env.production.example .env.production
   chmod 600 .env.production
   ```
3. Edit `.env.production` and set strong, unique values:
   - `APP_ENV=production`
   - `APP_DOMAIN=<your-domain>`
   - `APP_PUBLIC_BASE_URL=https://<your-domain>`
   - `WS_ALLOWED_ORIGINS=https://<your-domain>`
   - `WS_ALLOW_EMPTY_ORIGIN=false`
   - `SESSION_COOKIE_SECURE=true`
   - `DB_PASSWORD` and `DB_ROOT_PASSWORD` (high-entropy random strings)
   - `SSLCOMMERZ_SANDBOX=false`
   - `SSLCOMMERZ_STORE_ID` and `SSLCOMMERZ_STORE_PASSWORD` (Live Merchant credentials)
   - Keep `MAFIOSO_BOOTSTRAP_ADMIN_ENABLED=false` (use `AdminBootstrapCli` inside the running backend container for initial admin creation).

---

## 4. Obtain Let's Encrypt TLS Certificate

Before starting `compose.prod.yaml` for the first time, issue the certificate so `/etc/letsencrypt/live/<APP_DOMAIN>/fullchain.pem` exists:

```bash
sudo certbot certonly --standalone \
  -d app.mafioso-edu.example \
  --agree-tos -m admin@mafioso-edu.example --non-interactive
```

Once the stack is running, configure a renewal hook (cron or systemd timer) using the Nginx webroot volume or standalone reload:

```bash
# Example monthly/daily cron check in /etc/cron.d/mafioso-certbot
0 3 * * * root certbot renew --quiet --deploy-hook "docker compose -f /opt/mafioso/compose.prod.yaml --env-file /opt/mafioso/.env.production exec -T frontend nginx -s reload"
```

---

## 5. Switching SSLCOMMERZ from Sandbox to Live

1. In your SSLCOMMERZ Merchant Panel, ensure your live domain (`https://<your-domain>`) and IPN URL (`https://<your-domain>/api/v1/payments/sslcommerz/ipn`) are whitelisted/approved.
2. In `.env.production`, verify:
   ```ini
   SSLCOMMERZ_SANDBOX=false
   SSLCOMMERZ_STORE_ID=<live_store_id>
   SSLCOMMERZ_STORE_PASSWORD=<live_store_password>
   APP_PUBLIC_BASE_URL=https://<your-domain>
   ```
3. Leave `SSLCOMMERZ_SUCCESS_URL`, `SSLCOMMERZ_FAIL_URL`, `SSLCOMMERZ_CANCEL_URL`, `SSLCOMMERZ_IPN_URL`, and `PAYMENT_FRONTEND_RETURN_URL` blank to auto-derive `https://<your-domain>/...`, or set explicit HTTPS URLs.
4. `SslCommerzHttpClient` enforces **TLS 1.2+** and requires `https://` endpoints in live mode. Payment statuses only transition to `SUCCESS` after server-side Order Validation API verification.

---

## 6. Build & Launch `compose.prod.yaml`

```bash
docker compose -f compose.prod.yaml --env-file .env.production up --build -d
docker compose -f compose.prod.yaml --env-file .env.production ps
```

> [!IMPORTANT]
> **Upgrading an existing Milestone 1–7 `mafioso_student_documents` volume:**
> Tomcat runs as non-root UID/GID `10001:10001` (`mafioso`). If upgrading an older volume previously owned by `root`, preserve all files and fix directory ownership once before starting:
> ```bash
> docker compose -f compose.prod.yaml --env-file .env.production run --rm --user root --no-deps backend \
>   chown -R 10001:10001 /var/mafioso/storage/documents
> ```
> Never run `docker compose down -v` in production—doing so destroys MySQL data and student documents.

### Database Migrations (`V001`–`V007`)

`AppStartupListener` automatically runs `DatabaseMigrationRunner.migrate()` on backend startup under a MySQL advisory lock (`GET_LOCK`). Pending forward-only scripts (including `V007__audit_logs_and_security_hardening.sql`) are applied idempotently without modifying existing data.

To verify applied migrations:
```bash
docker compose -f compose.prod.yaml --env-file .env.production exec db \
  mysql -u mafioso_user -p"${DB_PASSWORD}" -e "SELECT version, script_name, applied_at FROM schema_migrations ORDER BY id;" mafioso_db
```

### Initial Administrator Account (If Not Already Created)

```bash
docker compose -f compose.prod.yaml --env-file .env.production exec backend \
  java -cp "/usr/local/tomcat/webapps/ROOT/WEB-INF/classes:/usr/local/tomcat/webapps/ROOT/WEB-INF/lib/*" \
  com.mafioso.bootstrap.AdminBootstrapCli
```

---

## 7. Automated Backups & Restore Drills

Make operational scripts executable on Linux:
```bash
chmod +x scripts/ops/*.sh
```

Run manual backups anytime:
```bash
./scripts/ops/backup-db.sh
./scripts/ops/backup-documents.sh
```

Schedule daily cron backups (02:00 UTC DB dump, 02:30 UTC document archive, 14-day local retention):
```cron
0 2 * * * cd /opt/mafioso && COMPOSE_FILE=/opt/mafioso/compose.prod.yaml ENV_FILE=/opt/mafioso/.env.production /opt/mafioso/scripts/ops/backup-db.sh >> /var/log/mafioso-backup-db.log 2>&1
30 2 * * * cd /opt/mafioso && /opt/mafioso/scripts/ops/backup-documents.sh >> /var/log/mafioso-backup-docs.log 2>&1
```

Replicate `backups/db/` and `backups/documents/` off-host (e.g., encrypted `rclone` / `restic` / object storage).

To restore from a verified backup onto a target environment:
```bash
./scripts/ops/restore-db.sh ./backups/db/mafioso_mafioso_db_YYYYMMDD_HHMMSSZ.sql.gz
```

---

## 8. Post-Deploy Smoke Test & Monitoring

Run the automated smoke test against the live HTTPS domain:
```bash
BASE_URL=https://app.mafioso-edu.example ./scripts/ops/smoke-test.sh
```

Monitor:
- `GET https://<domain>/api/v1/health` (`status: UP`)
- `GET https://<domain>/api/v1/health/database` (`status: UP`, `schemaVersion: V007`)
- Container health (`docker compose -f compose.prod.yaml ps`) and logs (`docker compose -f compose.prod.yaml logs --tail=100 backend frontend`)
- Disk usage on Docker volumes and TLS certificate expiration (`certbot certificates`).
