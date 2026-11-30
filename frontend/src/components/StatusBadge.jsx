const STATUS_CONFIG = {
  ACTIVE: { cls: 'status-pill-up', label: 'Active' },
  APPROVED: { cls: 'status-pill-up', label: 'Approved' },
  COMPLETED: { cls: 'status-pill-up', label: 'Completed' },
  CONFIRMED: { cls: 'status-pill-up', label: 'Confirmed' },
  VERIFIED: { cls: 'status-pill-up', label: 'Verified' },
  SUCCESS: { cls: 'status-pill-up', label: 'Success' },
  PAID: { cls: 'status-pill-up', label: 'Paid' },
  VALID: { cls: 'status-pill-up', label: 'Valid' },
  VALIDATED: { cls: 'status-pill-up', label: 'Validated' },

  INACTIVE: { cls: 'status-pill-down', label: 'Inactive' },
  DISABLED: { cls: 'status-pill-down', label: 'Disabled' },
  SUSPENDED: { cls: 'status-pill-down', label: 'Suspended' },
  REJECTED: { cls: 'status-pill-down', label: 'Rejected' },
  CANCELLED: { cls: 'status-pill-down', label: 'Cancelled' },
  FAILED: { cls: 'status-pill-down', label: 'Failed' },
  INVALID: { cls: 'status-pill-down', label: 'Invalid' },
  AMOUNT_MISMATCH: { cls: 'status-pill-down', label: 'Amount Mismatch' },
  CURRENCY_MISMATCH: { cls: 'status-pill-down', label: 'Currency Mismatch' },
  TRANSACTION_MISMATCH: { cls: 'status-pill-down', label: 'Tx Mismatch' },

  SUBMITTED: { cls: 'status-pill-accent', label: 'Submitted' },
  ASSIGNED: { cls: 'status-pill-accent', label: 'Assigned' },
  IN_PROGRESS: { cls: 'status-pill-accent', label: 'In Progress' },
  UNDER_REVIEW: { cls: 'status-pill-accent', label: 'Under Review' },
  DOCUMENTS_REVIEW: { cls: 'status-pill-accent', label: 'Documents Review' },
  AVAILABLE: { cls: 'status-pill-accent', label: 'Available' },
  REQUESTED: { cls: 'status-pill-accent', label: 'Requested' },

  DOCUMENTS_PENDING: { cls: 'status-pill-pending', label: 'Documents Pending' },
  PENDING: { cls: 'status-pill-pending', label: 'Pending' },
  RESCHEDULED: { cls: 'status-pill-pending', label: 'Rescheduled' },
  UNVERIFIED: { cls: 'status-pill-pending', label: 'Unverified' },
  NOT_APPLICABLE: { cls: 'status-pill-muted', label: 'Not Applicable' },
};

export function StatusBadge({ status }) {
  const normalized = (status || 'UNKNOWN').toUpperCase();
  const cfg = STATUS_CONFIG[normalized] || {
    cls: 'status-pill-pending',
    label: normalized.replace(/_/g, ' '),
  };
  return <span className={`status-pill ${cfg.cls}`}>{cfg.label}</span>;
}
