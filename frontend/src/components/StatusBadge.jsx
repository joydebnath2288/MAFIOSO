const STATUS_CONFIG = {
  ACTIVE: { cls: 'status-pill-up', label: 'ACTIVE' },
  APPROVED: { cls: 'status-pill-up', label: 'APPROVED' },
  COMPLETED: { cls: 'status-pill-up', label: 'COMPLETED' },
  SUCCESS: { cls: 'status-pill-up', label: 'SUCCESS' },
  PAID: { cls: 'status-pill-up', label: 'PAID' },
  VALID: { cls: 'status-pill-up', label: 'VALID' },
  VALIDATED: { cls: 'status-pill-up', label: 'VALIDATED' },

  DISABLED: { cls: 'status-pill-down', label: 'DISABLED' },
  SUSPENDED: { cls: 'status-pill-down', label: 'SUSPENDED' },
  REJECTED: { cls: 'status-pill-down', label: 'REJECTED' },
  CANCELLED: { cls: 'status-pill-down', label: 'CANCELLED' },
  FAILED: { cls: 'status-pill-down', label: 'FAILED' },
  INVALID: { cls: 'status-pill-down', label: 'INVALID' },
  AMOUNT_MISMATCH: { cls: 'status-pill-down', label: 'AMOUNT MISMATCH' },
  CURRENCY_MISMATCH: { cls: 'status-pill-down', label: 'CURRENCY MISMATCH' },
  TRANSACTION_MISMATCH: { cls: 'status-pill-down', label: 'TX MISMATCH' },

  SUBMITTED: { cls: 'status-pill-accent', label: 'SUBMITTED' },
  ASSIGNED: { cls: 'status-pill-accent', label: 'ASSIGNED' },
  IN_PROGRESS: { cls: 'status-pill-accent', label: 'IN PROGRESS' },
  UNDER_REVIEW: { cls: 'status-pill-accent', label: 'UNDER REVIEW' },
  DOCUMENTS_REVIEW: { cls: 'status-pill-accent', label: 'DOCUMENTS REVIEW' },
  AVAILABLE: { cls: 'status-pill-accent', label: 'AVAILABLE' },

  DOCUMENTS_PENDING: { cls: 'status-pill-pending', label: 'DOCUMENTS PENDING' },
  PENDING: { cls: 'status-pill-pending', label: 'PENDING' },
  UNVERIFIED: { cls: 'status-pill-pending', label: 'UNVERIFIED' },
};

export function StatusBadge({ status }) {
  const normalized = (status || 'UNKNOWN').toUpperCase();
  const cfg = STATUS_CONFIG[normalized] || { cls: 'status-pill-pending', label: normalized.replace(/_/g, ' ') };
  return <span className={`status-pill ${cfg.cls}`}>{cfg.label}</span>;
}
