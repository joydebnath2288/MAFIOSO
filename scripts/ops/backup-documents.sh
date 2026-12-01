#!/usr/bin/env bash
# =============================================================================
# MAFIOSO Private Student Document Vault Backup Script
# Archives the Docker volume `mafioso_student_documents` (read-only mount)
# to a timestamped .tar.gz + SHA-256 checksum with retention cleanup.
# =============================================================================
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(cd "${SCRIPT_DIR}/../.." && pwd)"

VOLUME_NAME="${DOCUMENTS_VOLUME_NAME:-mafioso_mafioso_student_documents}"
if ! docker volume inspect "${VOLUME_NAME}" >/dev/null 2>&1; then
  VOLUME_NAME="mafioso_student_documents"
fi

BACKUP_DIR="${BACKUP_DIR:-${PROJECT_ROOT}/backups/documents}"
RETENTION_DAYS="${RETENTION_DAYS:-14}"

if ! docker volume inspect "${VOLUME_NAME}" >/dev/null 2>&1; then
  echo "ERROR: Docker volume '${VOLUME_NAME}' not found. Set DOCUMENTS_VOLUME_NAME explicitly." >&2
  exit 1
fi

mkdir -p "${BACKUP_DIR}"
chmod 700 "${BACKUP_DIR}"

TIMESTAMP="$(date -u +%Y%m%d_%H%M%SZ)"
ARCHIVE_NAME="mafioso_documents_${TIMESTAMP}.tar.gz"
TARGET_FILE="${BACKUP_DIR}/${ARCHIVE_NAME}"

echo "[$(date -u +%FT%TZ)] Archiving document volume '${VOLUME_NAME}'..."

docker run --rm \
  -v "${VOLUME_NAME}:/source:ro" \
  -v "${BACKUP_DIR}:/backup" \
  alpine:3.20 \
  tar -czf "/backup/${ARCHIVE_NAME}" -C /source .

chmod 600 "${TARGET_FILE}"

if command -v sha256sum >/dev/null 2>&1; then
  sha256sum "${TARGET_FILE}" > "${TARGET_FILE}.sha256"
elif command -v shasum >/dev/null 2>&1; then
  shasum -a 256 "${TARGET_FILE}" > "${TARGET_FILE}.sha256"
fi

echo "[$(date -u +%FT%TZ)] Document backup completed: ${TARGET_FILE} ($(du -h "${TARGET_FILE}" | cut -f1))"

if [[ "${RETENTION_DAYS}" =~ ^[0-9]+$ ]] && [[ "${RETENTION_DAYS}" -gt 0 ]]; then
  find "${BACKUP_DIR}" -maxdepth 1 -type f \( -name 'mafioso_documents_*.tar.gz' -o -name 'mafioso_documents_*.tar.gz.sha256' \) \
    -mtime "+${RETENTION_DAYS}" -delete
  echo "[$(date -u +%FT%TZ)] Retention cleanup complete (kept last ${RETENTION_DAYS} days)."
fi
