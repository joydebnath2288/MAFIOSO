import { useEffect } from 'react';
import { CloseIcon, RefreshIcon } from './Icons';
import { LoadingSpinner } from './LoadingSpinner';
import { NoticeBanner } from './NoticeBanner';
import { formatMoney } from './PaymentReceiptModal';
import { StatusBadge } from './StatusBadge';
import { formatDateTime } from '../utils/validation';

export function PaymentDetailModal({
  open,
  detail,
  loading,
  error,
  verifying,
  canVerify,
  onVerify,
  onOpenReceipt,
  onClose,
}) {
  useEffect(() => {
    if (!open) return undefined;
    function handleKeyDown(event) {
      if (event.key === 'Escape' && !verifying) {
        onClose();
      }
    }
    window.addEventListener('keydown', handleKeyDown);
    return () => window.removeEventListener('keydown', handleKeyDown);
  }, [open, verifying, onClose]);

  if (!open) {
    return null;
  }

  const payment = detail && detail.payment;
  const events = (detail && detail.events) || [];

  return (
    <div
      className="modal-backdrop"
      role="presentation"
      onClick={(e) => {
        if (e.target === e.currentTarget && !verifying) {
          onClose();
        }
      }}
    >
      <div
        className="modal-card modal-card-wide"
        role="dialog"
        aria-modal="true"
        aria-labelledby="payment-detail-title"
      >
        <div className="modal-header">
          <div>
            <div className="mono-label">
              Payment Record • {payment ? payment.transactionId : 'Transaction Details'}
            </div>
            <h2 id="payment-detail-title" className="modal-title">
              {payment ? payment.feeLabel : 'Transaction Details'}
            </h2>
          </div>
          <button
            type="button"
            className="modal-close-btn"
            onClick={onClose}
            disabled={verifying}
            aria-label="Close details"
          >
            <CloseIcon />
          </button>
        </div>

        {loading ? (
          <LoadingSpinner label="Loading transaction details" />
        ) : error ? (
          <NoticeBanner type="error">{error}</NoticeBanner>
        ) : payment ? (
          <div style={{ display: 'flex', flexDirection: 'column', gap: '20px' }}>
            <div className="workspace-grid">
              <div className="receipt-box">
                <div className="mono-label" style={{ marginBottom: '8px' }}>
                  Transaction Summary
                </div>
                <dl className="metric-list">
                  <div className="metric-row">
                    <dt>Status</dt>
                    <dd>
                      <StatusBadge status={payment.paymentStatus} />
                    </dd>
                  </div>
                  <div className="metric-row">
                    <dt>Validation</dt>
                    <dd>
                      <StatusBadge status={payment.validationStatus} />
                    </dd>
                  </div>
                  <div className="metric-row">
                    <dt>Amount</dt>
                    <dd className="mono-val">{formatMoney(payment.amount, payment.currency)}</dd>
                  </div>
                  <div className="metric-row">
                    <dt>Transaction ID</dt>
                    <dd className="mono-val">{payment.transactionId}</dd>
                  </div>
                  <div className="metric-row">
                    <dt>Payment UID</dt>
                    <dd className="mono-val" style={{ fontSize: '12px' }}>{payment.paymentUid}</dd>
                  </div>
                  <div className="metric-row">
                    <dt>Gateway Val ID</dt>
                    <dd className="mono-val">{payment.gatewayTransactionId || '—'}</dd>
                  </div>
                  <div className="metric-row">
                    <dt>Payment Method</dt>
                    <dd>{payment.paymentMethod || payment.gateway}</dd>
                  </div>
                </dl>
              </div>

              <div className="receipt-box">
                <div className="mono-label" style={{ marginBottom: '8px' }}>
                  Student & Application
                </div>
                <dl className="metric-list">
                  <div className="metric-row">
                    <dt>Student</dt>
                    <dd className="table-primary-text">{payment.studentName}</dd>
                  </div>
                  <div className="metric-row">
                    <dt>Email</dt>
                    <dd className="mono-val">{payment.studentEmail}</dd>
                  </div>
                  <div className="metric-row">
                    <dt>Application Ref</dt>
                    <dd className="mono-val">{payment.applicationReference}</dd>
                  </div>
                  <div className="metric-row">
                    <dt>Program</dt>
                    <dd>
                      {payment.applicationDegreeLevel} — {payment.applicationSubject}
                    </dd>
                  </div>
                  <div className="metric-row">
                    <dt>Initiated</dt>
                    <dd className="mono-val">{formatDateTime(payment.createdAt)}</dd>
                  </div>
                  <div className="metric-row">
                    <dt>Paid At</dt>
                    <dd className="mono-val">{formatDateTime(payment.paidAt)}</dd>
                  </div>
                  {payment.receiptNumber && (
                    <div className="metric-row">
                      <dt>Receipt #</dt>
                      <dd className="mono-val">{payment.receiptNumber}</dd>
                    </div>
                  )}
                </dl>
              </div>
            </div>

            {payment.failureReason && (
              <NoticeBanner type="error">{payment.failureReason}</NoticeBanner>
            )}

            <div>
              <div className="timeline-history-heading">Gateway & Verification Audit Log</div>
              {events.length === 0 ? (
                <div className="mono-label">No audit events recorded yet.</div>
              ) : (
                <ul className="timeline-list">
                  {events.map((ev) => (
                    <li key={ev.id} className="timeline-entry">
                      <span className="timeline-entry-dot" aria-hidden="true" />
                      <div className="timeline-entry-body">
                        <div className="timeline-entry-top">
                          <div className="timeline-entry-statuses">
                            <span className="mono-badge">{ev.eventType}</span>
                            <span className="mono-label">{ev.eventSource}</span>
                            {ev.duplicate && <span className="badge-muted">Duplicate Ignored</span>}
                          </div>
                          <span className="mono-val" style={{ fontSize: '12px' }}>
                            {formatDateTime(ev.createdAt)}
                          </span>
                        </div>
                        {ev.note && <div className="timeline-entry-meta">{ev.note}</div>}
                      </div>
                    </li>
                  ))}
                </ul>
              )}
            </div>

            <div className="modal-footer">
              {canVerify && payment.paymentStatus === 'PENDING' && (
                <button
                  type="button"
                  className="btn btn-secondary"
                  onClick={() => onVerify(payment.id)}
                  disabled={verifying}
                >
                  <RefreshIcon />
                  <span>{verifying ? 'Checking SSLCOMMERZ...' : 'Verify with SSLCOMMERZ'}</span>
                </button>
              )}
              {payment.receiptAvailable && onOpenReceipt && (
                <button
                  type="button"
                  className="btn btn-primary"
                  onClick={() => onOpenReceipt(payment.id)}
                >
                  View Official Receipt
                </button>
              )}
              <button
                type="button"
                className="btn btn-secondary"
                onClick={onClose}
                disabled={verifying}
              >
                Close
              </button>
            </div>
          </div>
        ) : null}
      </div>
    </div>
  );
}
