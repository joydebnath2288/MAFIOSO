#!/usr/bin/env bash
# =============================================================================
# MAFIOSO Safe MySQL Database Restore Script
# Restores a .sql.gz or .sql backup into the running MySQL container after
# verifying SHA-256 checksum (if present) and requiring explicit confirmation.
# =============================================================================
set -euo pipefail

usage() {
  cat <<EOF
Usage: $0 <path-to-backup.sql.gz|path-to-backup.sql> [--yes]

Options:
  --yes    Skip interactive confirmation prompt (for automated staging drills only).
EOF
}

if [[ $# -lt 1 ]]; then
  usage
  exit 1
fi

BACKUP_FILE="$1"
AUTO_CONFIRM="false"
if [[ "${2:-}" == "--yes" ]]; then
  AUTO_CONFIRM="true"
fi

if [[ ! -f "${BACKUP_FILE}" ]]; then
  echo "ERROR: Backup file not found: ${BACKUP_FILE}" >&2
  exit 1
fi

if [[ -f "${BACKUP_FILE}.sha256" ]]; then
  echo "Verifying SHA-256 checksum from ${BACKUP_FILE}.sha256..."
  if command -v sha256sum >/dev/null 2>&1; then
    sha256sum -c "${BACKUP_FILE}.sha256"
  elif command -v shasum >/dev/null 2>&1; then
    shasum -a 256 -c "${BACKUP_FILE}.sha256"
  fi
fi

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(cd "${SCRIPT_DIR}/../.." && pwd)"

COMPOSE_FILE="${COMPOSE_FILE:-${PROJECT_ROOT}/compose.prod.yaml}"
ENV_FILE="${ENV_FILE:-${PROJECT_ROOT}/.env.production}"
if [[ ! -f "${ENV_FILE}" && -f "${PROJECT_ROOT}/.env" ]]; then
  ENV_FILE="${PROJECT_ROOT}/.env"
  COMPOSE_FILE="${PROJECT_ROOT}/compose.yaml"
fi

if [[ -f "${ENV_FILE}" ]]; then
  set -a
  # shellcheck disable=SC1090
  source "${ENV_FILE}"
  set +a
fi

DB_NAME="${DB_NAME:-mafioso_db}"
DB_PASSWORD_TO_USE="${DB_ROOT_PASSWORD:-${DB_PASSWORD:-}}"
RESTORE_USER="root"
if [[ -z "${DB_ROOT_PASSWORD:-}" ]]; then
  RESTORE_USER="${DB_USER:-mafioso_user}"
fi

if [[ -z "${DB_PASSWORD_TO_USE}" ]]; then
  echo "ERROR: DB_ROOT_PASSWORD or DB_PASSWORD must be set." >&2
  exit 1
fi

if [[ "${AUTO_CONFIRM}" != "true" ]]; then
  echo "WARNING: This will overwrite tables in database '${DB_NAME}' using '${BACKUP_FILE}'."
  read -r -p "Type RESTORE to proceed: " CONFIRMATION
  if [[ "${CONFIRMATION}" != "RESTORE" ]]; then
    echo "Restore cancelled."
    exit 1
  fi
fi

echo "[$(date -u +%FT%TZ)] Restoring '${BACKUP_FILE}' into '${DB_NAME}'..."

if [[ "${BACKUP_FILE}" == *.gz ]]; then
  gzip -dc "${BACKUP_FILE}" | docker compose -f "${COMPOSE_FILE}" --env-file "${ENV_FILE}" exec -T \
    -e MYSQL_PWD="${DB_PASSWORD_TO_USE}" \
    db mysql -u "${RESTORE_USER}" "${DB_NAME}"
else
  docker compose -f "${COMPOSE_FILE}" --env-file "${ENV_FILE}" exec -T \
    -e MYSQL_PWD="${DB_PASSWORD_TO_USE}" \
    db mysql -u "${RESTORE_USER}" "${DB_NAME}" < "${BACKUP_FILE}"
fi

echo "[$(date -u +%FT%TZ)] Restore completed successfully."
