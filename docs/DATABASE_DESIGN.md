# MAFIOSO Database Design & Strategy

## 1. Engine & Encoding

- **RDBMS:** MySQL `8.0.46` (`mysql:8.0.46-oraclelinux9`)
- **Database Name:** `mafioso_db`
- **Character Set / Collation:** `utf8mb4` / `utf8mb4_unicode_ci`
- **Network Access:** Exposed only inside the private `mafioso_internal` Docker network (`db:3306`, with optional local override port mapping in `compose.override.yaml`).

## 2. Schema Evolution Overview (`V001` – `V006`)

### Foundation & Auth (`V001`, `V002`)
- `schema_migrations`: Tracks applied forward-only SQL migrations (`version`, `description`, `script_name`, `checksum`, `applied_at`).
- `system_metadata`: Stores platform metadata (`platform.name`, `platform.milestone`, `platform.target_corridor`).
- `users`: Stores `STUDENT`, `CONSULTANT`, and `ADMIN` accounts with BCrypt password hashes, status (`ACTIVE`, `DISABLED`, `SUSPENDED`), and `last_login_at`.

### Consultancy Workflow & Documents (`V003`)
- `student_profiles`: Academic, passport, English score, and UK study preferences linked 1:1 to `users`.
- `application_reference_sequences`: Year-scoped sequence table generating unique `MAF-YYYY-NNNNNN` reference numbers under row locks.
- `applications`: Student BSc/MSc applications with workflow status (`SUBMITTED`..`COMPLETED`/`CANCELLED`) and `assigned_consultant_id`.
- `application_status_history`: Transactional audit log of application status changes.
- `consultant_assignments`: Assignment/reassignment/removal history between applications, students, and consultants.
- `application_documents`: Metadata for private volume files (`PASSPORT`, `ACADEMIC_CERTIFICATE`, `ACADEMIC_TRANSCRIPT`, `ENGLISH_CERTIFICATE`, `CV`, `FINANCIAL_DOCUMENT`, `OTHER`) with SHA-256 checksums and review status.

### SSLCOMMERZ Payments (`V004`)
- `payment_receipt_sequences`: Year-scoped receipt sequence table.
- `payments`: Consultancy/application/visa fee orders with SSLCOMMERZ session keys, validation status, and receipt numbers.
- `payment_transactions`: Audit trail for SSLCOMMERZ initiation, IPN, callbacks, and server-side validation responses.

### Real-Time Chat (`V005`)
- `chat_conversations`: Student–consultant conversation threads with unread tracking (`student_last_read_message_id`, `consultant_last_read_message_id`).
- `chat_messages`: Persistent messages with millisecond timestamps (`TIMESTAMP(3)`) and idempotent `client_message_uid`.

### UK Study Services (`V006`)
- `universities`: Admin-managed UK university directory (`name`, `city`, `region`, `country`, `official_source_url`, `overview`, `entry_requirements_summary`, `tuition_range_gbp`, `status`, `last_verified_at`).
- `courses`: UK BSc/MSc courses linked via FK to `universities` (`ON DELETE CASCADE`) with `degree_level` (`BSC`/`MSC`), `subject_area`, `duration`, `intake_months`, `tuition_fee_gbp`, `ielts_requirement`, `academic_requirement`, `official_source_url`, `status`, `last_verified_at`.
- `scholarships`: UK scholarships (optional FK to `universities` `ON DELETE SET NULL` for university awards or `NULL` for national/external schemes) with `degree_level` (`BSC`/`MSC`/`BOTH`), `funding_type`, `amount_summary`, `eligibility_summary`, `application_deadline`, `official_source_url`, `status`, `last_verified_at`.
- `visa_checklist_templates`: Reusable GOV.UK Student Visa checklist templates (`item_key` unique, `item_title`, `category`, `description`, `official_guidance_url`, `is_required`, `display_order`, `status`). Seeded idempotently in `V006` with 10 baseline GOV.UK items.
- `application_visa_checklists`: Application-linked visa checklist items initialized transactionally from active templates (`UNIQUE KEY uk_app_visa_template (application_id, template_id)`), tracking `status` (`PENDING`, `IN_PROGRESS`, `SUBMITTED`, `VERIFIED`, `NOT_APPLICABLE`), `student_notes`, `consultant_notes`, `updated_by_user_id`, `verified_by_user_id`, and `verified_at`.
- `accommodation_guides`: Admin-managed UK housing resources (`title`, `city_or_region`, `accommodation_type` in `UNIVERSITY_HALLS`, `PRIVATE_PBSA`, `SHARED_HOUSING`, `GENERAL_GUIDE`, `summary`, `guidance_content`, `estimated_weekly_cost_gbp`, `official_source_url`, `status`, `last_verified_at`).
- `consultations`: Student–consultant consultation sessions (`student_id`, `consultant_id`, optional `application_id`, `topic`, `preferred_date`, `preferred_time_slot`, `mode` `ONLINE`/`IN_PERSON`, `status` `REQUESTED`/`CONFIRMED`/`RESCHEDULED`/`COMPLETED`/`CANCELLED`, `student_notes`, `consultant_notes`, `meeting_link`, `location_details`).

## 3. Initialization & Migration Strategy

- `database/init/01-init-mafioso.sh`: Executed automatically by MySQL's `/docker-entrypoint-initdb.d/` on first boot when `mafioso_mysql_data` is empty. Applies `database/schema.sql` and `database/seed.sql`.
- `database/migrations/` & `backend/src/main/resources/db/migrations/`: House forward-only versioned SQL scripts (`V001` through `V006`).
- `DatabaseMigrationRunner`: Executes automatically on Tomcat startup via `AppStartupListener` under a MySQL advisory lock (`mafioso_schema_migration_lock`), applying any pending migration idempotently without erasing existing data.

## 4. Persistence & Backup Strategy

- Database data persists in the named Docker volume `mafioso_mysql_data`.
- Standard shutdown (`docker compose down`) preserves all data.
- **Never run `docker compose down -v`** in environments where data must be retained, as `-v` removes named volumes.

### Backup & Restore Example

```bash
# Create compressed SQL backup from running db container
docker compose exec -T db sh -c 'mysqldump -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" "$MYSQL_DATABASE"' | gzip > mafioso_backup_$(date +%F).sql.gz

# Restore from SQL backup
gunzip -c mafioso_backup_YYYY-MM-DD.sql.gz | docker compose exec -T db sh -c 'mysql -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" "$MYSQL_DATABASE"'
```
