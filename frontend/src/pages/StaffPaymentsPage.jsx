import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { DataTable } from '../components/DataTable';
import { ArrowLeftIcon, RefreshIcon, SearchIcon } from '../components/Icons';
import { NoticeBanner } from '../components/NoticeBanner';
import { Pagination } from '../components/Pagination';
import { PaymentDetailModal } from '../components/PaymentDetailModal';
import { formatMoney, PaymentReceiptModal } from '../components/PaymentReceiptModal';
import { StatCard } from '../components/StatCard';
import { StatusBadge } from '../components/StatusBadge';
import { useAuth } from '../hooks/useAuth';
import {
  fetchStaffPaymentDetail,
  fetchStaffPaymentReceipt,
  fetchStaffPayments,
  getStaffReceiptDownloadUrl,
  verifyAdminPayment,
} from '../services/paymentService';
import { formatDateTime } from '../utils/validation';

const PAGE_SIZE = 10;
const STATUS_OPTIONS = ['ALL', 'SUCCESS', 'PENDING', 'FAILED', 'CANCELLED', 'INVALID'];

export function StaffPaymentsPage() {
  const { user } = useAuth();
  const isAdmin = user && user.role === 'ADMIN';

  const [searchInput, setSearchInput] = useState('');
  const [activeSearch, setActiveSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [dateFrom, setDateFrom] = useState('');
  const [dateTo, setDateTo] = useState('');
  const [page, setPage] = useState(1);

  const [data, setData] = useState({
    items: [],
    page: 1,
    pageSize: PAGE_SIZE,
    totalItems: 0,
    totalPages: 1,
    hasNext: false,
    hasPrevious: false,
    metrics: null,
    currency: 'BDT',
  });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [feedback, setFeedback] = useState('');
  const [verifyingId, setVerifyingId] = useState(null);

  const [detailOpen, setDetailOpen] = useState(false);
  const [detailData, setDetailData] = useState(null);
  const [detailLoading, setDetailLoading] = useState(false);
  const [detailError, setDetailError] = useState('');

  const [receiptOpen, setReceiptOpen] = useState(false);
  const [receiptData, setReceiptData] = useState(null);
  const [receiptPaymentId, setReceiptPaymentId] = useState(null);
  const [receiptLoading, setReceiptLoading] = useState(false);
  const [receiptError, setReceiptError] = useState('');

  const loadPayments = useCallback(async () => {
    setLoading(true);
    setError('');
    const res = await fetchStaffPayments({
      isAdmin,
      search: activeSearch,
      status: statusFilter,
      dateFrom,
      dateTo,
      page,
      pageSize: PAGE_SIZE,
    });
    if (res.ok && res.data && res.data.success && res.data.data) {
      setData(res.data.data);
    } else {
      setError(res.error || 'Unable to load payment records.');
    }
    setLoading(false);
  }, [isAdmin, activeSearch, statusFilter, dateFrom, dateTo, page]);

  useEffect(() => {
    document.title = isAdmin ? 'Payments Overview — MAFIOSO' : 'Assigned Student Payments — MAFIOSO';
    loadPayments();
  }, [isAdmin, loadPayments]);

  function handleSearchSubmit(e) {
    e.preventDefault();
    setPage(1);
    setActiveSearch(searchInput.trim());
  }

  function handleReset() {
    setSearchInput('');
    setActiveSearch('');
    setStatusFilter('ALL');
    setDateFrom('');
    setDateTo('');
    setPage(1);
  }

  async function handleOpenDetail(paymentId) {
    setDetailOpen(true);
    setDetailLoading(true);
    setDetailError('');
    setDetailData(null);
    const res = await fetchStaffPaymentDetail(isAdmin, paymentId);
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
    const res = await fetchStaffPaymentReceipt(isAdmin, paymentId);
    if (res.ok && res.data && res.data.success && res.data.data) {
      setReceiptData(res.data.data);
    } else {
      setReceiptError(res.error || 'Unable to load verified receipt.');
    }
    setReceiptLoading(false);
  }

  async function handleVerifyWithGateway(paymentId) {
    if (!isAdmin || verifyingId) return;
    setVerifyingId(paymentId);
    setError('');
    setFeedback('');
    try {
      const res = await verifyAdminPayment(paymentId);
      if (res.ok && res.data && res.data.success && res.data.data) {
        const updated = res.data.data;
        if (detailOpen && detailData?.payment?.id === paymentId) {
          setDetailData(updated);
        }
        setFeedback(
          `Gateway check completed for ${updated.payment?.transactionId}: ${updated.payment?.paymentStatus}.`
        );
        await loadPayments();
      } else {
        setError(res.error || 'Gateway verification check failed.');
      }
    } finally {
      setVerifyingId(null);
    }
  }

  const metrics = data.metrics || null;
  const currency = data.currency || 'BDT';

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
      key: 'studentName',
      header: 'Student',
      render: (row) => (
        <div>
          <Link
            to={isAdmin ? `/staff/students/${row.studentId}` : `/staff/assigned-students/${row.studentId}`}
            className="text-link table-primary-text"
          >
            {row.studentName}
          </Link>
          <div style={{ fontSize: '12px', color: 'var(--text-muted)' }}>{row.studentEmail}</div>
        </div>
      ),
    },
    {
      key: 'applicationReference',
      header: 'Application & Fee',
      render: (row) => (
        <div>
          <Link to={`/staff/applications/${row.applicationId}`} className="text-link mono-val">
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
      render: (row) => <span>{row.paymentMethod || row.gateway}</span>,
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
          {isAdmin && row.paymentStatus === 'PENDING' && (
            <button
              type="button"
              className="btn btn-secondary btn-compact"
              onClick={() => handleVerifyWithGateway(row.id)}
              disabled={verifyingId === row.id}
            >
              <RefreshIcon />
              <span>{verifyingId === row.id ? 'Checking...' : 'Check Gateway'}</span>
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
        <Link to="/staff/dashboard" className="btn btn-secondary btn-compact">
          <ArrowLeftIcon />
          <span>Back to Staff Dashboard</span>
        </Link>
      </div>

      <header className="workspace-header">
        <div>
          <div className="mono-label">
            {isAdmin ? 'Administration • Payment Ledger' : 'Consultant Caseload • Payments'}
          </div>
          <h1 className="page-title">
            {isAdmin ? 'Student Payments & Verification' : 'Assigned Student Payments'}
          </h1>
          <p className="page-subtitle">
            {isAdmin
              ? 'Audit SSLCOMMERZ transactions across students; statuses are strictly controlled by gateway Order Validation'
              : 'Inspect payment statuses, transaction details, and verified receipts for your assigned applications'}
          </p>
        </div>
      </header>

      {feedback && <NoticeBanner type="success">{feedback}</NoticeBanner>}
      {error && <NoticeBanner type="error">{error}</NoticeBanner>}

      <div className="admin-overview-stack">
        {metrics && (
          <section aria-label="Payment overview statistics">
            <div className="stat-card-row">
              <StatCard
                label="Total Transactions"
                value={metrics.totalPayments || 0}
                meta="Initiated payment records"
              />
              <StatCard
                label="Verified Success"
                value={metrics.successfulPayments || 0}
                meta="Validated by SSLCOMMERZ"
              />
              <StatCard
                label="Pending Verification"
                value={metrics.pendingPayments || 0}
                meta="Awaiting gateway confirmation"
              />
              <StatCard
                label="Verified Collected"
                value={formatMoney(metrics.totalCollectedAmount || 0, currency)}
                meta="Verified SUCCESS total"
              />
            </div>
          </section>
        )}

        <section className="section-card">
          <form className="filter-bar-payments" onSubmit={handleSearchSubmit} role="search">
            <div className="filter-search-wrap">
              <SearchIcon className="filter-search-icon" />
              <input
                type="search"
                className="form-input filter-search-input"
                placeholder="Search tx ID, receipt #, application ref, student name or email"
                value={searchInput}
                onChange={(e) => setSearchInput(e.target.value)}
                disabled={loading}
              />
            </div>

            <select
              aria-label="Filter by payment status"
              className="form-input filter-select"
              value={statusFilter}
              onChange={(e) => {
                setPage(1);
                setStatusFilter(e.target.value);
              }}
              disabled={loading}
            >
              {STATUS_OPTIONS.map((st) => (
                <option key={st} value={st}>
                  {st === 'ALL' ? 'All statuses' : st}
                </option>
              ))}
            </select>

            <input
              type="date"
              aria-label="Filter from date"
              className="form-input"
              value={dateFrom}
              onChange={(e) => {
                setPage(1);
                setDateFrom(e.target.value);
              }}
              disabled={loading}
            />

            <input
              type="date"
              aria-label="Filter to date"
              className="form-input"
              value={dateTo}
              onChange={(e) => {
                setPage(1);
                setDateTo(e.target.value);
              }}
              disabled={loading}
            />

            <div className="filter-actions">
              <button type="submit" className="btn btn-secondary btn-compact" disabled={loading}>
                Search
              </button>
              {(activeSearch || statusFilter !== 'ALL' || dateFrom || dateTo) && (
                <button type="button" className="btn btn-ghost btn-compact" onClick={handleReset}>
                  Reset
                </button>
              )}
            </div>
          </form>

          <DataTable
            columns={columns}
            rows={data.items}
            loading={loading}
            onRetry={loadPayments}
            emptyTitle="No matching payment records"
            emptyMessage="Adjust your search term, status, or date range."
          />

          <Pagination
            page={data.page}
            totalPages={data.totalPages}
            totalItems={data.totalItems}
            hasPrevious={data.hasPrevious}
            hasNext={data.hasNext}
            onPageChange={setPage}
            disabled={loading}
          />
        </section>
      </div>

      <PaymentDetailModal
        open={detailOpen}
        detail={detailData}
        loading={detailLoading}
        error={detailError}
        verifying={verifyingId === detailData?.payment?.id}
        canVerify={Boolean(isAdmin)}
        onVerify={handleVerifyWithGateway}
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
        downloadUrl={receiptPaymentId ? getStaffReceiptDownloadUrl(isAdmin, receiptPaymentId) : null}
        onClose={() => setReceiptOpen(false)}
      />
    </div>
  );
}
