import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { DataTable } from '../components/DataTable';
import { EmptyState } from '../components/EmptyState';
import { ArrowLeftIcon, CreditCardIcon, RefreshIcon } from '../components/Icons';
import { LoadingSpinner } from '../components/LoadingSpinner';
import { NoticeBanner } from '../components/NoticeBanner';
import { Pagination } from '../components/Pagination';
import { PaymentDetailModal } from '../components/PaymentDetailModal';
import { formatMoney, PaymentReceiptModal } from '../components/PaymentReceiptModal';
import { StatusBadge } from '../components/StatusBadge';
import {
  fetchStudentFeeSchedule,
  fetchStudentPaymentByTx,
  fetchStudentPaymentDetail,
  fetchStudentPaymentReceipt,
  fetchStudentPayments,
  getStudentReceiptDownloadUrl,
  initiateStudentPayment,
  verifyStudentPayment,
} from '../services/paymentService';
import { formatDateTime } from '../utils/validation';

const PAGE_SIZE = 10;
const STATUS_OPTIONS = ['ALL', 'PENDING', 'SUCCESS', 'FAILED', 'CANCELLED', 'INVALID'];

export function StudentPaymentsPage() {
  const [searchParams] = useSearchParams();
  const returnTx = searchParams.get('tx') || '';
  const initialAppParam = searchParams.get('applicationId') || '';

  const [fees, setFees] = useState([]);
  const [feesLoading, setFeesLoading] = useState(true);
  const [selectedAppId, setSelectedAppId] = useState(initialAppParam);

  const [statusFilter, setStatusFilter] = useState('ALL');
  const [page, setPage] = useState(1);
  const [pagedPayments, setPagedPayments] = useState({
    items: [],
    page: 1,
    pageSize: PAGE_SIZE,
    totalItems: 0,
    totalPages: 1,
    hasNext: false,
    hasPrevious: false,
  });
  const [historyLoading, setHistoryLoading] = useState(true);

  const [initiatingKey, setInitiatingKey] = useState('');
  const [verifyingId, setVerifyingId] = useState(null);
  const [banner, setBanner] = useState(null);
  const [error, setError] = useState('');

  const [detailOpen, setDetailOpen] = useState(false);
  const [detailData, setDetailData] = useState(null);
  const [detailLoading, setDetailLoading] = useState(false);
  const [detailError, setDetailError] = useState('');

  const [receiptOpen, setReceiptOpen] = useState(false);
  const [receiptData, setReceiptData] = useState(null);
  const [receiptPaymentId, setReceiptPaymentId] = useState(null);
  const [receiptLoading, setReceiptLoading] = useState(false);
  const [receiptError, setReceiptError] = useState('');

  const loadFees = useCallback(async () => {
    setFeesLoading(true);
    const res = await fetchStudentFeeSchedule();
    if (res.ok && res.data && res.data.success && res.data.data) {
      const items = res.data.data.items || [];
      setFees(items);
      if (items.length > 0) {
        setSelectedAppId((prev) => {
          if (prev && items.some((f) => String(f.applicationId) === String(prev))) {
            return String(prev);
          }
          return String(items[0].applicationId);
        });
      }
    } else {
      setError(res.error || 'Unable to load applicable consultancy fees.');
    }
    setFeesLoading(false);
  }, []);

  const loadHistory = useCallback(async () => {
    setHistoryLoading(true);
    const res = await fetchStudentPayments({
      status: statusFilter,
      page,
      pageSize: PAGE_SIZE,
    });
    if (res.ok && res.data && res.data.success && res.data.data) {
      setPagedPayments(res.data.data);
    } else {
      setError(res.error || 'Unable to load payment history.');
    }
    setHistoryLoading(false);
  }, [statusFilter, page]);

  useEffect(() => {
    document.title = 'Payments & Receipts — MAFIOSO';
    loadFees();
  }, [loadFees]);

  useEffect(() => {
    loadHistory();
  }, [loadHistory]);

  // Always verify returned gateway transaction status directly from the backend
  useEffect(() => {
    if (!returnTx) return;
    let active = true;
    fetchStudentPaymentByTx(returnTx).then((res) => {
      if (!active) return;
      if (res.ok && res.data && res.data.success && res.data.data && res.data.data.payment) {
        const p = res.data.data.payment;
        if (p.paymentStatus === 'SUCCESS') {
          setBanner({
            type: 'success',
            text: `Payment ${p.transactionId} verified via SSLCOMMERZ Order Validation API. Receipt ${p.receiptNumber} is ready.`,
          });
        } else if (p.paymentStatus === 'PENDING') {
          setBanner({
            type: 'info',
            text: `Payment ${p.transactionId} is currently PENDING confirmation from SSLCOMMERZ.`,
          });
        } else if (p.paymentStatus === 'CANCELLED') {
          setBanner({
            type: 'info',
            text: `Payment ${p.transactionId} was cancelled. You may initiate a new payment attempt when ready.`,
          });
        } else {
          setBanner({
            type: 'error',
            text: `Payment ${p.transactionId} status: ${p.paymentStatus}. ${p.failureReason || ''}`.trim(),
          });
        }
      } else {
        setBanner({
          type: 'error',
          text: res.error || `Unable to verify status for transaction ${returnTx}.`,
        });
      }
    });
    return () => {
      active = false;
    };
  }, [returnTx]);

  const applications = useMemo(() => {
    const map = new Map();
    for (const item of fees) {
      const key = String(item.applicationId);
      if (!map.has(key)) {
        map.set(key, {
          applicationId: item.applicationId,
          applicationReference: item.applicationReference,
          degreeLevel: item.degreeLevel,
          preferredSubject: item.preferredSubject,
          preferredUniversity: item.preferredUniversity,
          applicationStatus: item.applicationStatus,
        });
      }
    }
    return Array.from(map.values());
  }, [fees]);

  const visibleFees = useMemo(() => {
    if (!selectedAppId) return [];
    return fees.filter((f) => String(f.applicationId) === String(selectedAppId));
  }, [fees, selectedAppId]);

  async function handleInitiatePayment(applicationId, feeType) {
    const key = `${applicationId}:${feeType}`;
    if (initiatingKey) return;

    setInitiatingKey(key);
    setError('');
    setBanner(null);
    try {
      const res = await initiateStudentPayment({ applicationId, feeType });
      if (res.ok && res.data && res.data.success && res.data.data) {
        const { gatewayPageUrl, payment } = res.data.data;
        if (gatewayPageUrl) {
          setBanner({
            type: 'info',
            text: `Redirecting to SSLCOMMERZ checkout for ${payment.transactionId}...`,
          });
          window.location.assign(gatewayPageUrl);
          return;
        }
        setError('Gateway checkout URL was not returned by the server.');
      } else {
        setError(res.error || 'Unable to initiate SSLCOMMERZ payment session.');
        await Promise.all([loadFees(), loadHistory()]);
      }
    } finally {
      setInitiatingKey('');
    }
  }

  async function handleVerifyPending(paymentId) {
    if (verifyingId) return;
    setVerifyingId(paymentId);
    setError('');
    try {
      const res = await verifyStudentPayment(paymentId);
      if (res.ok && res.data && res.data.success && res.data.data) {
        const updated = res.data.data;
        if (detailOpen && detailData?.payment?.id === paymentId) {
          setDetailData(updated);
        }
        const st = updated.payment?.paymentStatus;
        setBanner({
          type: st === 'SUCCESS' ? 'success' : st === 'PENDING' ? 'info' : 'error',
          text: `Transaction ${updated.payment?.transactionId} status: ${st}.`,
        });
        await Promise.all([loadFees(), loadHistory()]);
      } else {
        setError(res.error || 'Unable to verify payment status with SSLCOMMERZ.');
      }
    } finally {
      setVerifyingId(null);
    }
  }

  async function handleOpenDetail(paymentId) {
    setDetailOpen(true);
    setDetailLoading(true);
    setDetailError('');
    setDetailData(null);
    const res = await fetchStudentPaymentDetail(paymentId);
    if (res.ok && res.data && res.data.success && res.data.data) {
      setDetailData(res.data.data);
    } else {
      setDetailError(res.error || 'Unable to load payment details.');
    }
    setDetailLoading(false);
  }

  async function handleOpenReceipt(paymentId) {
    setReceiptOpen(true);
    setReceiptPaymentId(paymentId);
    setReceiptLoading(true);
    setReceiptError('');
    setReceiptData(null);
    const res = await fetchStudentPaymentReceipt(paymentId);
    if (res.ok && res.data && res.data.success && res.data.data) {
      setReceiptData(res.data.data);
    } else {
      setReceiptError(res.error || 'Receipt is not available for this payment.');
    }
    setReceiptLoading(false);
  }

  const columns = [
    {
      key: 'transactionId',
      header: 'Transaction ID',
      render: (row) => (
        <div>
          <div className="mono-val">{row.transactionId}</div>
          {row.receiptNumber && (
            <div className="mono-label" style={{ fontSize: '11px' }}>
              {row.receiptNumber}
            </div>
          )}
        </div>
      ),
    },
    {
      key: 'applicationReference',
      header: 'Application',
      render: (row) => (
        <div>
          <Link to={`/student/applications/${row.applicationId}`} className="text-link mono-val">
            {row.applicationReference}
          </Link>
          <div style={{ fontSize: '12px', color: 'var(--text-muted)' }}>
            {row.feeLabel}
          </div>
        </div>
      ),
    },
    {
      key: 'amount',
      header: 'Amount',
      render: (row) => (
        <span className="mono-val">{formatMoney(row.amount, row.currency)}</span>
      ),
    },
    {
      key: 'paymentMethod',
      header: 'Method',
      render: (row) => (
        <span>{row.paymentMethod || row.gateway}</span>
      ),
    },
    {
      key: 'createdAt',
      header: 'Date',
      render: (row) => (
        <span className="mono-val">{formatDateTime(row.paidAt || row.createdAt)}</span>
      ),
    },
    {
      key: 'paymentStatus',
      header: 'Status',
      render: (row) => <StatusBadge status={row.paymentStatus} />,
    },
    {
      key: 'actions',
      header: 'Actions',
      align: 'right',
      render: (row) => (
        <div style={{ display: 'inline-flex', gap: '8px', flexWrap: 'wrap', justifyContent: 'flex-end' }}>
          <button
            type="button"
            className="btn btn-secondary btn-compact"
            onClick={() => handleOpenDetail(row.id)}
          >
            Details
          </button>
          {row.paymentStatus === 'PENDING' && (
            <button
              type="button"
              className="btn btn-secondary btn-compact"
              onClick={() => handleVerifyPending(row.id)}
              disabled={verifyingId === row.id}
            >
              <RefreshIcon />
              <span>{verifyingId === row.id ? 'Checking...' : 'Verify'}</span>
            </button>
          )}
          {row.receiptAvailable && (
            <button
              type="button"
              className="btn btn-primary btn-compact"
              onClick={() => handleOpenReceipt(row.id)}
            >
              Receipt
            </button>
          )}
        </div>
      ),
    },
  ];

  return (
    <div className="container workspace-page">
      <div className="detail-breadcrumb">
        <Link to="/student/dashboard" className="btn btn-secondary btn-compact">
          <ArrowLeftIcon />
          <span>Back to Dashboard</span>
        </Link>
      </div>

      <header className="workspace-header">
        <div>
          <div className="mono-label">Student Portal • SSLCOMMERZ Checkout</div>
          <h1 className="page-title">Consultancy Payments & Receipts</h1>
          <p className="page-subtitle">
            Pay application and consultancy fees securely through SSLCOMMERZ and access verified receipts
          </p>
        </div>
      </header>

      {banner && <NoticeBanner type={banner.type}>{banner.text}</NoticeBanner>}
      {error && <NoticeBanner type="error">{error}</NoticeBanner>}

      <div className="admin-overview-stack">
        {/* Payment Initiation Card */}
        <section className="section-card" aria-labelledby="fee-initiation-heading">
          <div className="section-card-header">
            <div style={{ display: 'flex', alignItems: 'center', gap: '10px' }}>
              <CreditCardIcon className="card-icon" />
              <div>
                <h2 id="fee-initiation-heading" className="health-card-title">
                  Initiate Consultancy Fee Payment
                </h2>
                <div className="health-card-endpoint">
                  Amounts are computed on the server per application and verified after checkout
                </div>
              </div>
            </div>

            {applications.length > 0 && (
              <div style={{ minWidth: '280px' }}>
                <label htmlFor="payment-app-select" className="form-label" style={{ display: 'block', marginBottom: '6px' }}>
                  Select Study Application
                </label>
                <select
                  id="payment-app-select"
                  className="form-input"
                  value={selectedAppId}
                  onChange={(e) => setSelectedAppId(e.target.value)}
                  disabled={feesLoading || Boolean(initiatingKey)}
                >
                  {applications.map((app) => (
                    <option key={app.applicationId} value={String(app.applicationId)}>
                      {app.applicationReference} — {app.degreeLevel} {app.preferredSubject} ({app.applicationStatus})
                    </option>
                  ))}
                </select>
              </div>
            )}
          </div>

          {feesLoading ? (
            <LoadingSpinner label="Loading applicable fees" />
          ) : applications.length === 0 ? (
            <EmptyState
              icon={CreditCardIcon}
              title="No Study Applications Found"
              description="Submit a BSc or MSc study application first before initiating consultancy fee payments."
              action={
                <Link to="/student/applications" className="btn btn-primary btn-compact">
                  Go to My Applications
                </Link>
              }
            />
          ) : (
            <div className="fee-card-grid">
              {visibleFees.map((fee) => {
                const key = `${fee.applicationId}:${fee.feeType}`;
                const isInitiating = initiatingKey === key;
                return (
                  <article key={key} className="fee-card">
                    <div className="fee-card-top">
                      <div>
                        <div className="mono-label">{fee.applicationReference}</div>
                        <h3 className="fee-card-title">{fee.feeLabel}</h3>
                      </div>
                      <StatusBadge status={fee.eligibilityStatus} />
                    </div>

                    <p className="fee-card-desc">{fee.description}</p>

                    <div className="fee-card-bottom">
                      <div>
                        <div className="mono-label">Server-Verified Fee</div>
                        <div className="fee-card-amount">
                          {formatMoney(fee.amount, fee.currency)}
                        </div>
                      </div>

                      {fee.eligible ? (
                        <button
                          type="button"
                          className="btn btn-primary btn-compact"
                          onClick={() => handleInitiatePayment(fee.applicationId, fee.feeType)}
                          disabled={Boolean(initiatingKey)}
                        >
                          {isInitiating ? 'Starting Checkout...' : 'Pay with SSLCOMMERZ'}
                        </button>
                      ) : fee.eligibilityStatus === 'PAID' && fee.existingPaymentId ? (
                        <button
                          type="button"
                          className="btn btn-secondary btn-compact"
                          onClick={() => handleOpenReceipt(fee.existingPaymentId)}
                        >
                          View Receipt
                        </button>
                      ) : fee.eligibilityStatus === 'PENDING' && fee.existingPaymentId ? (
                        <button
                          type="button"
                          className="btn btn-secondary btn-compact"
                          onClick={() => handleVerifyPending(fee.existingPaymentId)}
                          disabled={verifyingId === fee.existingPaymentId}
                        >
                          <RefreshIcon />
                          <span>
                            {verifyingId === fee.existingPaymentId ? 'Checking...' : 'Check Status'}
                          </span>
                        </button>
                      ) : (
                        <span className="badge-muted">Unavailable</span>
                      )}
                    </div>
                  </article>
                );
              })}
            </div>
          )}
        </section>

        {/* Payment History Table */}
        <section className="section-card" aria-labelledby="payment-history-heading">
          <div className="section-card-header">
            <div>
              <h2 id="payment-history-heading" className="health-card-title">
                Payment History
              </h2>
              <div className="health-card-endpoint">
                All attempted and verified SSLCOMMERZ transactions for your account
              </div>
            </div>

            <div style={{ display: 'flex', alignItems: 'center', gap: '12px' }}>
              <label htmlFor="stu-pay-status-filter" className="form-label">
                Status
              </label>
              <select
                id="stu-pay-status-filter"
                className="form-input filter-select"
                style={{ width: '180px' }}
                value={statusFilter}
                onChange={(e) => {
                  setPage(1);
                  setStatusFilter(e.target.value);
                }}
                disabled={historyLoading}
              >
                {STATUS_OPTIONS.map((st) => (
                  <option key={st} value={st}>
                    {st === 'ALL' ? 'All statuses' : st}
                  </option>
                ))}
              </select>
            </div>
          </div>

          <DataTable
            columns={columns}
            rows={pagedPayments.items}
            loading={historyLoading}
            onRetry={loadHistory}
            emptyTitle="No payment transactions yet"
            emptyMessage="Your initiated and verified consultancy fee payments will appear here."
          />

          <Pagination
            page={pagedPayments.page}
            totalPages={pagedPayments.totalPages}
            totalItems={pagedPayments.totalItems}
            hasPrevious={pagedPayments.hasPrevious}
            hasNext={pagedPayments.hasNext}
            onPageChange={setPage}
            disabled={historyLoading}
          />
        </section>
      </div>

      <PaymentDetailModal
        open={detailOpen}
        detail={detailData}
        loading={detailLoading}
        error={detailError}
        verifying={verifyingId === detailData?.payment?.id}
        canVerify={true}
        onVerify={handleVerifyPending}
        onOpenReceipt={(id) => {
          setDetailOpen(false);
          handleOpenReceipt(id);
        }}
        onClose={() => setDetailOpen(false)}
      />

      <PaymentReceiptModal
        open={receiptOpen}
        receipt={receiptData}
        loading={receiptLoading}
        error={receiptError}
        downloadUrl={receiptPaymentId ? getStudentReceiptDownloadUrl(receiptPaymentId) : null}
        onClose={() => setReceiptOpen(false)}
      />
    </div>
  );
}
