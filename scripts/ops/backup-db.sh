#!/usr/bin/env bash
# =============================================================================
# MAFIOSO MySQL 8 Automated Backup Script
# Creates a consistent, gzip-compressed SQL dump + SHA-256 checksum and
# enforces retention (default: 14 days).
# =============================================================================
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(cd "${SCRIPT_DIR}/../.." && pwd)"

COMPOSE_FILE="${COMPOSE_FILE:-${PROJECT_ROOT}/compose.prod.yaml}"
ENV_FILE="${ENV_FILE:-${PROJECT_ROOT}/.env.production}"
if [[ ! -f "${ENV_FILE}" && -f "${PROJECT_ROOT}/.env" ]]; then
  ENV_FILE="${PROJECT_ROOT}/.env"
  COMPOSE_FILE="${PROJECT_ROOT}/compose.yaml"
fi

BACKUP_DIR="${BACKUP_DIR:-${PROJECT_ROOT}/backups/db}"
RETENTION_DAYS="${RETENTION_DAYS:-14}"

if [[ -f "${ENV_FILE}" ]]; then
  set -a
  # shellcheck disable=SC1090
  source "${ENV_FILE}"
  set +a
fi

DB_NAME="${DB_NAME:-mafioso_db}"
DB_USER="${DB_USER:-mafioso_user}"
DB_BACKUP_PASSWORD="${DB_ROOT_PASSWORD:-${DB_PASSWORD:-}}"
BACKUP_USER="root"
if [[ -z "${DB_ROOT_PASSWORD:-}" ]]; then
  BACKUP_USER="${DB_USER}"
fi

if [[ -z "${DB_BACKUP_PASSWORD}" ]]; then
  echo "ERROR: DB_ROOT_PASSWORD or DB_PASSWORD must be set in ${ENV_FILE} or environment." >&2
  exit 1
fi

mkdir -p "${BACKUP_DIR}"
chmod 700 "${BACKUP_DIR}"

TIMESTAMP="$(date -u +%Y%m%d_%H%M%SZ)"
TARGET_FILE="${BACKUP_DIR}/mafioso_${DB_NAME}_${TIMESTAMP}.sql.gz"
TMP_FILE="${TARGET_FILE}.tmp"

echo "[$(date -u +%FT%TZ)] Starting MySQL backup for '${DB_NAME}'..."

docker compose -f "${COMPOSE_FILE}" --env-file "${ENV_FILE}" exec -T \
  -e MYSQL_PWD="${DB_BACKUP_PASSWORD}" \
  db mysqldump \
    --single-transaction \
    --routines \
    --triggers \
    --events \
    --hex-blob \
    --no-tablespaces \
    -u "${BACKUP_USER}" \
    "${DB_NAME}" | gzip -9 > "${TMP_FILE}"

if [[ ! -s "${TMP_FILE}" ]]; then
  rm -f "${TMP_FILE}"
  echo "ERROR: Backup output file is empty." >&2
  exit 1
fi

mv "${TMP_FILE}" "${TARGET_FILE}"
chmod 600 "${TARGET_FILE}"

if command -v sha256sum >/dev/null 2>&1; then
  sha256sum "${TARGET_FILE}" > "${TARGET_FILE}.sha256"
elif command -v shasum >/dev/null 2>&1; then
  shasum -a 256 "${TARGET_FILE}" > "${TARGET_FILE}.sha256"
fi

echo "[$(date -u +%FT%TZ)] Backup completed: ${TARGET_FILE} ($(du -h "${TARGET_FILE}" | cut -f1))"

# Enforce retention policy
if [[ "${RETENTION_DAYS}" =~ ^[0-9]+$ ]] && [[ "${RETENTION_DAYS}" -gt 0 ]]; then
  find "${BACKUP_DIR}" -maxdepth 1 -type f \( -name 'mafioso_*.sql.gz' -o -name 'mafioso_*.sql.gz.sha256' \) \
    -mtime "+${RETENTION_DAYS}" -delete
  echo "[$(date -u +%FT%TZ)] Retention cleanup complete (kept last ${RETENTION_DAYS} days)."
fi
