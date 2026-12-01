import { useEffect } from 'react';
import { BrandLogo } from './BrandLogo';
import { CloseIcon, DownloadIcon } from './Icons';
import { LoadingSpinner } from './LoadingSpinner';
import { NoticeBanner } from './NoticeBanner';
import { StatusBadge } from './StatusBadge';
import { formatDateTime } from '../utils/validation';

export function formatMoney(amount, currency = 'BDT') {
  const num = Number(amount);
  if (!Number.isFinite(num)) {
    return `${currency} —`;
  }
  return `${currency} ${num.toLocaleString('en-US', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  })}`;
}

export function PaymentReceiptModal({
  open,
  receipt,
  loading,
  error,
  downloadUrl,
  onClose,
}) {
  useEffect(() => {
    if (!open) return undefined;
    function handleKeyDown(event) {
      if (event.key === 'Escape') {
        onClose();
      }
    }
    window.addEventListener('keydown', handleKeyDown);
    return () => window.removeEventListener('keydown', handleKeyDown);
  }, [open, onClose]);

  if (!open) {
    return null;
  }

  return (
    <div
      className="modal-backdrop"
      role="presentation"
      onClick={(e) => {
        if (e.target === e.currentTarget) {
          onClose();
        }
      }}
    >
      <div
        className="modal-card modal-card-wide"
        role="dialog"
        aria-modal="true"
        aria-labelledby="payment-receipt-title"
      >
        <div className="modal-header">
          <div>
            <div className="mono-label">
              {receipt ? receipt.brandName : 'MAFIOSO'} • Official Payment Receipt
            </div>
            <h2 id="payment-receipt-title" className="modal-title">
              {receipt ? receipt.receiptNumber : 'Payment Receipt'}
            </h2>
          </div>
          <button
            type="button"
            className="modal-close-btn"
            onClick={onClose}
            aria-label="Close receipt"
          >
            <CloseIcon />
          </button>
        </div>

        {loading ? (
          <LoadingSpinner label="Generating verified receipt" />
        ) : error ? (
          <NoticeBanner type="error">{error}</NoticeBanner>
        ) : receipt ? (
          <div className="receipt-sheet">
            <div className="receipt-banner">
              <div>
                <BrandLogo size="receipt" alt={receipt.brandName || 'MAFIOSO'} />
                <div className="receipt-subtitle">{receipt.brandSubtitle}</div>
              </div>
              <div style={{ textAlign: 'right' }}>
                <StatusBadge status={receipt.paymentStatus} />
                <div className="mono-val" style={{ marginTop: '6px', fontSize: '12px' }}>
                  {receipt.receiptNumber}
                </div>
              </div>
            </div>

            <div className="workspace-grid">
              <div className="receipt-box">
                <div className="mono-label" style={{ marginBottom: '8px' }}>
                  Student Information
                </div>
                <dl className="metric-list">
                  <div className="metric-row">
                    <dt>Name</dt>
                    <dd className="table-primary-text">{receipt.studentName}</dd>
                  </div>
                  <div className="metric-row">
                    <dt>Email</dt>
                    <dd className="mono-val">{receipt.studentEmail}</dd>
                  </div>
                  <div className="metric-row">
                    <dt>Student ID</dt>
                    <dd className="mono-val">#{receipt.studentId}</dd>
                  </div>
                </dl>
              </div>

              <div className="receipt-box">
                <div className="mono-label" style={{ marginBottom: '8px' }}>
                  Application Reference
                </div>
                <dl className="metric-list">
                  <div className="metric-row">
                    <dt>Reference</dt>
                    <dd className="mono-val">{receipt.applicationReference}</dd>
                  </div>
                  <div className="metric-row">
                    <dt>Program</dt>
                    <dd>
                      {receipt.applicationDegreeLevel} — {receipt.applicationSubject}
                    </dd>
                  </div>
                  <div className="metric-row">
                    <dt>University</dt>
                    <dd>{receipt.applicationUniversity}</dd>
                  </div>
                </dl>
              </div>
            </div>

            <div className="receipt-box">
              <div className="mono-label" style={{ marginBottom: '8px' }}>
                Transaction & Gateway Verification
              </div>
              <dl className="metric-list">
                <div className="metric-row">
                  <dt>Fee Description</dt>
                  <dd className="table-primary-text">{receipt.feeLabel}</dd>
                </div>
                <div className="metric-row">
                  <dt>Transaction ID</dt>
                  <dd className="mono-val">{receipt.transactionId}</dd>
                </div>
                <div className="metric-row">
                  <dt>Gateway Validation ID</dt>
                  <dd className="mono-val">{receipt.gatewayTransactionId || '—'}</dd>
                </div>
                <div className="metric-row">
                  <dt>Payment Method</dt>
                  <dd>{receipt.paymentMethod || receipt.gateway}</dd>
                </div>
                <div className="metric-row">
                  <dt>Payment Date</dt>
                  <dd className="mono-val">{formatDateTime(receipt.paidAt || receipt.validatedAt)}</dd>
                </div>
                <div className="metric-row">
                  <dt>Verified Amount</dt>
                  <dd className="receipt-amount">
                    {formatMoney(receipt.amount, receipt.currency)}
                  </dd>
                </div>
              </dl>
            </div>

            <div className="modal-footer">
              {downloadUrl && (
                <a
                  href={downloadUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="btn btn-secondary"
                >
                  <DownloadIcon />
                  <span>Download Receipt</span>
                </a>
              )}
              <button
                type="button"
                className="btn btn-primary"
                onClick={() => window.print()}
              >
                Print Receipt
              </button>
            </div>
          </div>
        ) : null}
      </div>
    </div>
  );
}
