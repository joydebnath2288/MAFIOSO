import { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ApplicationTimeline } from '../components/ApplicationTimeline';
import { DataTable } from '../components/DataTable';
import { DetailCard } from '../components/DetailCard';
import { DocumentVaultPanel } from '../components/DocumentVaultPanel';
import { ArrowLeftIcon, CreditCardIcon, FileTextIcon, MessageSquareIcon, UsersIcon } from '../components/Icons';
import { LoadingSpinner } from '../components/LoadingSpinner';
import { NoticeBanner } from '../components/NoticeBanner';
import { PaymentDetailModal } from '../components/PaymentDetailModal';
import { formatMoney, PaymentReceiptModal } from '../components/PaymentReceiptModal';
import { StatusBadge } from '../components/StatusBadge';
import { VisaChecklistPanel } from '../components/VisaChecklistPanel';
import {
  fetchStudentPaymentDetail,
  fetchStudentPaymentReceipt,
  fetchStudentPayments,
  getStudentReceiptDownloadUrl,
  verifyStudentPayment,
} from '../services/paymentService';
import { fetchStudentApplicationDetail, uploadStudentDocument } from '../services/studentService';
import { formatDateTime } from '../utils/validation';

export function StudentApplicationDetailPage() {
  const { id } = useParams();
  const [detail, setDetail] = useState(null);
  const [appPayments, setAppPayments] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [paymentDetailOpen, setPaymentDetailOpen] = useState(false);
  const [paymentDetailData, setPaymentDetailData] = useState(null);
  const [paymentDetailLoading, setPaymentDetailLoading] = useState(false);
  const [paymentDetailError, setPaymentDetailError] = useState('');
  const [verifyingId, setVerifyingId] = useState(null);

  const [receiptOpen, setReceiptOpen] = useState(false);
  const [receiptData, setReceiptData] = useState(null);
  const [receiptPaymentId, setReceiptPaymentId] = useState(null);
  const [receiptLoading, setReceiptLoading] = useState(false);
  const [receiptError, setReceiptError] = useState('');

  const loadDetail = useCallback(async () => {
    setLoading(true);
    setError('');
    const [res, payRes] = await Promise.all([
      fetchStudentApplicationDetail(id),
      fetchStudentPayments({ applicationId: id, page: 1, pageSize: 20 }),
    ]);
    if (res.ok && res.data && res.data.success && res.data.data) {
      setDetail(res.data.data);
    } else {
      setError(res.error || 'Unable to load application details');
    }
    if (payRes.ok && payRes.data && payRes.data.success && payRes.data.data) {
      setAppPayments(payRes.data.data.items || []);
    }
    setLoading(false);
  }, [id]);

  useEffect(() => {
    document.title = 'Application Details — MAFIOSO';
    loadDetail();
  }, [loadDetail]);

  const app = detail && detail.application;
  const statusHistory = (detail && detail.statusHistory) || [];
  const documents = (detail && detail.documents) || [];

  async function handleDocumentUpload({ file, category }) {
    const res = await uploadStudentDocument({
      file,
      category,
      applicationId: Number(id),
    });
    if (res.ok && res.data && res.data.success) {
      await loadDetail();
    }
    return res;
  }

  async function handleOpenPaymentDetail(paymentId) {
    setPaymentDetailOpen(true);
    setPaymentDetailLoading(true);
    setPaymentDetailError('');
    setPaymentDetailData(null);
    const res = await fetchStudentPaymentDetail(paymentId);
    if (res.ok && res.data && res.data.success && res.data.data) {
      setPaymentDetailData(res.data.data);
    } else {
      setPaymentDetailError(res.error || 'Unable to load transaction details.');
    }
    setPaymentDetailLoading(false);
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
      setReceiptError(res.error || 'Receipt is not available.');
    }
    setReceiptLoading(false);
  }

  async function handleVerifyPending(paymentId) {
    if (verifyingId) return;
    setVerifyingId(paymentId);
    try {
      const res = await verifyStudentPayment(paymentId);
      if (res.ok && res.data && res.data.success && res.data.data) {
        setPaymentDetailData(res.data.data);
        await loadDetail();
      }
    } finally {
      setVerifyingId(null);
    }
  }

  const paymentColumns = [
    {
      key: 'transactionId',
      header: 'Transaction ID',
      render: (row) => <span className="mono-val">{row.transactionId}</span>,
    },
    {
      key: 'feeLabel',
      header: 'Fee',
      render: (row) => <span>{row.feeLabel}</span>,
    },
    {
      key: 'amount',
      header: 'Amount',
      render: (row) => <span className="mono-val">{formatMoney(row.amount, row.currency)}</span>,
    },
    {
      key: 'paymentStatus',
      header: 'Status',
      render: (row) => <StatusBadge status={row.paymentStatus} />,
    },
    {
      key: 'createdAt',
      header: 'Date',
      render: (row) => <span className="mono-val">{formatDateTime(row.paidAt || row.createdAt)}</span>,
    },
    {
      key: 'actions',
      header: 'Action',
      align: 'right',
      render: (row) => (
        <div style={{ display: 'inline-flex', gap: '8px' }}>
          <button
            type="button"
            className="btn btn-secondary btn-compact"
            onClick={() => handleOpenPaymentDetail(row.id)}
          >
            Details
          </button>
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
        <Link to="/student/applications" className="btn btn-secondary btn-compact">
          <ArrowLeftIcon />
          <span>Back to Applications</span>
        </Link>
      </div>

      <header className="workspace-header">
        <div>
          <div className="mono-label">
            Application Record • {app ? app.referenceNumber : `#${id}`}
          </div>
          <h1 className="page-title">
            {app ? `${app.degreeLevel} — ${app.preferredSubject}` : 'Application Details'}
          </h1>
          <p className="page-subtitle">
            {app ? `${app.preferredUniversity} • ${app.intendedIntake}` : 'Application dossier and timeline'}
          </p>
        </div>

        {app && (
          <div className="workspace-status-group">
            <StatusBadge status={app.status} />
            {app.assignedConsultant && (
              <Link
                to={`/student/chat?consultantId=${app.assignedConsultant.id}`}
                className="btn btn-primary btn-compact"
              >
                <MessageSquareIcon />
                <span>Chat with Advisor</span>
              </Link>
            )}
          </div>
        )}
      </header>

      {error && <NoticeBanner type="error">{error}</NoticeBanner>}

      {loading ? (
        <LoadingSpinner label="Loading application dossier" />
      ) : app ? (
        <div className="admin-overview-stack">
          <div className="workspace-grid">
            <DetailCard
              title="Application Summary"
              subtitle={app.referenceNumber}
              icon={FileTextIcon}
              badge={<StatusBadge status={app.status} />}
              rows={[
                { label: 'Reference Number', value: app.referenceNumber, mono: true },
                { label: 'Degree Level', value: app.degreeLevel, mono: true },
                { label: 'Preferred Subject', value: app.preferredSubject },
                { label: 'Preferred University', value: app.preferredUniversity },
                { label: 'Intended Intake', value: app.intendedIntake },
                { label: 'Preferred City', value: app.preferredLocation || 'Not specified' },
                { label: 'Submitted At', value: formatDateTime(app.submittedAt), mono: true },
              ]}
            />

            <DetailCard
              title="Assigned Consultant"
              subtitle="Advisory pairing"
              icon={UsersIcon}
              badge={
                app.assignedConsultant ? (
                  <StatusBadge status={app.assignedConsultant.status} />
                ) : (
                  <span className="badge-muted">Unassigned</span>
                )
              }
              rows={
                app.assignedConsultant
                  ? [
                      { label: 'Consultant Name', value: app.assignedConsultant.fullName },
                      { label: 'Email Address', value: app.assignedConsultant.email, mono: true },
                      {
                        label: 'Phone Number',
                        value: app.assignedConsultant.phoneNumber || 'Available upon active contact',
                        mono: true,
                      },
                    ]
                  : [
                      {
                        label: 'Assignment Status',
                        value: 'Pending administrator assignment',
                      },
                    ]
              }
            />
          </div>

          {app.personalStatement && (
            <section className="section-card">
              <h2 className="health-card-title">Applicant Notes</h2>
              <p style={{ margin: 0, fontSize: '14px', color: 'var(--text-secondary)' }}>
                {app.personalStatement}
              </p>
            </section>
          )}

          <section className="section-card">
            <div>
              <h2 className="health-card-title">Application Progress & Status History</h2>
              <div className="health-card-endpoint">Audit trail from submission to completion</div>
            </div>
            <ApplicationTimeline currentStatus={app.status} history={statusHistory} />
          </section>

          <section className="section-card">
            <div>
              <h2 className="health-card-title">Application Documents</h2>
              <div className="health-card-endpoint">
                Upload supporting files and track consultant review feedback
              </div>
            </div>
            <DocumentVaultPanel
              documents={documents}
              canUpload={true}
              canReview={false}
              fixedApplicationId={app.id}
              onUpload={handleDocumentUpload}
            />
          </section>

          <section className="section-card">
            <div>
              <h2 className="health-card-title">UK Student Visa Checklist</h2>
              <div className="health-card-endpoint">
                Track required GOV.UK Student Visa items and advisor verification for {app.referenceNumber}
              </div>
            </div>
            <VisaChecklistPanel applicationId={app.id} role="STUDENT" />
          </section>

          <section className="section-card">
            <div className="section-card-header">
              <div>
                <h2 className="health-card-title">Consultancy Fee Payments</h2>
                <div className="health-card-endpoint">
                  SSLCOMMERZ payment attempts and verified receipts for {app.referenceNumber}
                </div>
              </div>
              {app.status !== 'CANCELLED' && (
                <Link
                  to={`/student/payments?applicationId=${app.id}`}
                  className="btn btn-primary btn-compact"
                >
                  <CreditCardIcon />
                  <span>Pay Consultancy Fee</span>
                </Link>
              )}
            </div>

            <DataTable
              columns={paymentColumns}
              rows={appPayments}
              emptyTitle="No payments recorded for this application"
              emptyMessage="Initiate a consultancy fee payment via SSLCOMMERZ when ready."
            />
          </section>
        </div>
      ) : null}

      <PaymentDetailModal
        open={paymentDetailOpen}
        detail={paymentDetailData}
        loading={paymentDetailLoading}
        error={paymentDetailError}
        verifying={verifyingId === paymentDetailData?.payment?.id}
        canVerify={true}
        onVerify={handleVerifyPending}
        onOpenReceipt={(pid) => {
          setPaymentDetailOpen(false);
          handleOpenReceipt(pid);
        }}
        onClose={() => setPaymentDetailOpen(false)}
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
