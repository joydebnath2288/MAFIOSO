import { useCallback, useEffect, useState } from 'react';
import { ConfirmDialog } from '../components/ConfirmDialog';
import { DashboardHeader } from '../components/DashboardHeader';
import { DashboardSidebar } from '../components/DashboardSidebar';
import { EmptyState } from '../components/EmptyState';
import {
  AwardIcon,
  BuildingIcon,
  CalendarIcon,
  CreditCardIcon,
  ExternalLinkIcon,
  FileTextIcon,
  FolderIcon,
  GraduationCapIcon,
  HomeIcon,
  MessageSquareIcon,
  PassportIcon,
  PlusIcon,
  UserIcon,
} from '../components/Icons';
import { LoadingSpinner } from '../components/LoadingSpinner';
import { NoticeBanner } from '../components/NoticeBanner';
import { Pagination } from '../components/Pagination';
import { StatusBadge } from '../components/StatusBadge';
import { useChat } from '../hooks/useChat';
import {
  bookStudentConsultation,
  cancelStudentConsultation,
  fetchStudentApplications,
  fetchStudentConsultations,
} from '../services/studentService';
import { formatDateOnly } from '../utils/validation';

const PAGE_SIZE = 10;
const TIME_SLOTS = [
  '10:00 - 10:30 BST',
  '11:30 - 12:00 BST',
  '14:00 - 14:30 BST',
  '15:30 - 16:00 BST',
  '17:00 - 17:30 BST',
];

export function StudentConsultationsPage() {
  const { totalUnreadCount } = useChat();
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [page, setPage] = useState(1);
  const [pagedData, setPagedData] = useState({
    items: [],
    page: 1,
    pageSize: PAGE_SIZE,
    totalItems: 0,
    totalPages: 1,
    hasNext: false,
    hasPrevious: false,
  });
  const [applications, setApplications] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [feedback, setFeedback] = useState('');

  const [showBookingForm, setShowBookingForm] = useState(false);
  const [topic, setTopic] = useState('');
  const [preferredDate, setPreferredDate] = useState('');
  const [preferredTimeSlot, setPreferredTimeSlot] = useState(TIME_SLOTS[0]);
  const [mode, setMode] = useState('ONLINE');
  const [applicationId, setApplicationId] = useState('');
  const [studentNotes, setStudentNotes] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});
  const [submitting, setSubmitting] = useState(false);

  const [cancelTarget, setCancelTarget] = useState(null);
  const [cancelling, setCancelling] = useState(false);

  const loadConsultations = useCallback(async () => {
    setLoading(true);
    setError('');
    const res = await fetchStudentConsultations({ status: statusFilter, page, size: PAGE_SIZE });
    if (res.ok && res.data && res.data.success && res.data.data) {
      setPagedData(res.data.data);
    } else {
      setError(res.error || 'Unable to load consultations.');
    }
    setLoading(false);
  }, [statusFilter, page]);

  useEffect(() => {
    document.title = 'Consultations — MAFIOSO';
    loadConsultations();
  }, [loadConsultations]);

  useEffect(() => {
    fetchStudentApplications({ page: 1, pageSize: 50 }).then((res) => {
      if (res.ok && res.data && res.data.success && res.data.data) {
        setApplications((res.data.data.items || []).filter((a) => a.status !== 'CANCELLED'));
      }
    });
  }, []);

  const sidebarSections = [
    {
      title: 'Admissions portal',
      items: [
        { to: '/student/dashboard', label: 'Overview', icon: GraduationCapIcon },
        { to: '/student/profile', label: 'My Profile', icon: UserIcon },
        { to: '/student/applications', label: 'My Applications', icon: FileTextIcon },
        { to: '/student/documents', label: 'My Documents', icon: FolderIcon },
        { to: '/student/payments', label: 'Payments & Receipts', icon: CreditCardIcon },
        { to: '/student/chat', label: 'Live Chat', icon: MessageSquareIcon, badgeCount: totalUnreadCount },
      ],
    },
    {
      title: 'UK study services',
      items: [
        { to: '/universities', label: 'UK Universities', icon: BuildingIcon },
        { to: '/student/scholarships', label: 'Scholarship Finder', icon: AwardIcon },
        { to: '/student/visa-checklist', label: 'Visa Checklist', icon: PassportIcon },
        { to: '/student/accommodation', label: 'Accommodation', icon: HomeIcon },
        { to: '/student/consultations', label: 'Consultations', icon: CalendarIcon },
      ],
    },
  ];

  async function handleBookSubmit(e) {
    e.preventDefault();
    if (submitting) return;
    setSubmitting(true);
    setError('');
    setFeedback('');
    setFieldErrors({});
    try {
      const res = await bookStudentConsultation({
        applicationId: applicationId ? Number(applicationId) : null,
        topic: topic.trim(),
        preferredDate,
        preferredTimeSlot,
        mode,
        studentNotes: studentNotes.trim() || null,
      });
      if (res.ok && res.data && res.data.success) {
        setFeedback('Consultation request submitted.');
        setTopic('');
        setPreferredDate('');
        setStudentNotes('');
        setApplicationId('');
        setShowBookingForm(false);
        setPage(1);
        await loadConsultations();
      } else {
        setFieldErrors(res.fieldErrors || {});
        setError(res.error || 'Unable to submit consultation request.');
      }
    } finally {
      setSubmitting(false);
    }
  }

  async function handleConfirmCancel() {
    if (!cancelTarget || cancelling) return;
    setCancelling(true);
    setError('');
    setFeedback('');
    try {
      const res = await cancelStudentConsultation(cancelTarget.id);
      if (res.ok && res.data && res.data.success) {
        setFeedback('Consultation cancelled.');
        setCancelTarget(null);
        await loadConsultations();
      } else {
        setError(res.error || 'Unable to cancel consultation.');
        setCancelTarget(null);
      }
    } finally {
      setCancelling(false);
    }
  }

  return (
    <div className="dashboard-container">
      <DashboardSidebar sections={sidebarSections} />

      <main className="dashboard-main-content">
        <DashboardHeader
          kicker="Student Portal • Advisory Sessions"
          title="Consultation Scheduling"
          subtitle="Request online or in-person UK advisory meetings and track confirmed session details"
          actions={
            <button
              type="button"
              className="btn btn-primary btn-compact"
              onClick={() => setShowBookingForm((prev) => !prev)}
            >
              <PlusIcon />
              <span>{showBookingForm ? 'Close Form' : 'Request Consultation'}</span>
            </button>
          }
        />

        {feedback && <NoticeBanner type="success">{feedback}</NoticeBanner>}
        {error && <NoticeBanner type="error">{error}</NoticeBanner>}

        {showBookingForm && (
          <section className="section-card" style={{ marginBottom: '24px' }}>
            <div>
              <h2 className="health-card-title">Request a Consultation</h2>
              <div className="health-card-endpoint">
                If you have an assigned consultant, they are automatically paired with your request
              </div>
            </div>

            <form className="auth-form" onSubmit={handleBookSubmit} noValidate>
              <div className="form-grid-2">
                <div className="form-field">
                  <label htmlFor="consult-topic" className="form-label">Topic / purpose</label>
                  <input
                    id="consult-topic"
                    type="text"
                    className={`form-input${fieldErrors.topic ? ' form-input-error' : ''}`}
                    placeholder="e.g. MSc course shortlist & CAS financial review"
                    value={topic}
                    onChange={(e) => setTopic(e.target.value)}
                    disabled={submitting}
                  />
                  {fieldErrors.topic && <span className="field-error">{fieldErrors.topic}</span>}
                </div>

                <div className="form-field">
                  <label htmlFor="consult-app" className="form-label">
                    Linked application <span className="form-label-optional">(optional)</span>
                  </label>
                  <select
                    id="consult-app"
                    className="form-input"
                    value={applicationId}
                    onChange={(e) => setApplicationId(e.target.value)}
                    disabled={submitting}
                  >
                    <option value="">General advisory (use assigned consultant if any)</option>
                    {applications.map((app) => (
                      <option key={app.id} value={String(app.id)}>
                        {app.referenceNumber} — {app.preferredSubject}
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              <div className="form-grid-3">
                <div className="form-field">
                  <label htmlFor="consult-date" className="form-label">Preferred date</label>
                  <input
                    id="consult-date"
                    type="date"
                    className={`form-input${fieldErrors.preferredDate ? ' form-input-error' : ''}`}
                    value={preferredDate}
                    onChange={(e) => setPreferredDate(e.target.value)}
                    disabled={submitting}
                  />
                  {fieldErrors.preferredDate && <span className="field-error">{fieldErrors.preferredDate}</span>}
                </div>

                <div className="form-field">
                  <label htmlFor="consult-slot" className="form-label">Preferred time slot</label>
                  <select
                    id="consult-slot"
                    className={`form-input${fieldErrors.preferredTimeSlot ? ' form-input-error' : ''}`}
                    value={preferredTimeSlot}
                    onChange={(e) => setPreferredTimeSlot(e.target.value)}
                    disabled={submitting}
                  >
                    {TIME_SLOTS.map((slot) => (
                      <option key={slot} value={slot}>
                        {slot}
                      </option>
                    ))}
                  </select>
                  {fieldErrors.preferredTimeSlot && (
                    <span className="field-error">{fieldErrors.preferredTimeSlot}</span>
                  )}
                </div>

                <div className="form-field">
                  <label htmlFor="consult-mode" className="form-label">Meeting mode</label>
                  <select
                    id="consult-mode"
                    className={`form-input${fieldErrors.mode ? ' form-input-error' : ''}`}
                    value={mode}
                    onChange={(e) => setMode(e.target.value)}
                    disabled={submitting}
                  >
                    <option value="ONLINE">Online (Video Call)</option>
                    <option value="IN_PERSON">In Person</option>
                  </select>
                  {fieldErrors.mode && <span className="field-error">{fieldErrors.mode}</span>}
                </div>
              </div>

              <div className="form-field">
                <label htmlFor="consult-notes" className="form-label">
                  Notes for advisor <span className="form-label-optional">(optional)</span>
                </label>
                <textarea
                  id="consult-notes"
                  rows={2}
                  className="form-input form-textarea"
                  placeholder="Share specific questions, universities, or visa topics to cover"
                  value={studentNotes}
                  onChange={(e) => setStudentNotes(e.target.value)}
                  disabled={submitting}
                />
              </div>

              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: '10px' }}>
                <button
                  type="button"
                  className="btn btn-secondary"
                  onClick={() => setShowBookingForm(false)}
                  disabled={submitting}
                >
                  Cancel
                </button>
                <button type="submit" className="btn btn-primary" disabled={submitting}>
                  {submitting ? 'Submitting' : 'Submit Request'}
                </button>
              </div>
            </form>
          </section>
        )}

        <section className="section-card">
          <div className="section-card-header">
            <div style={{ display: 'flex', alignItems: 'center', gap: '12px' }}>
              <label htmlFor="stu-consult-filter" className="form-label">Filter status</label>
              <select
                id="stu-consult-filter"
                className="form-input filter-select"
                style={{ width: '200px' }}
                value={statusFilter}
                onChange={(e) => {
                  setPage(1);
                  setStatusFilter(e.target.value);
                }}
              >
                <option value="ALL">All consultations</option>
                <option value="REQUESTED">Requested</option>
                <option value="CONFIRMED">Confirmed</option>
                <option value="RESCHEDULED">Rescheduled</option>
                <option value="COMPLETED">Completed</option>
                <option value="CANCELLED">Cancelled</option>
              </select>
            </div>
            <span className="mono-label" style={{ fontVariantNumeric: 'tabular-nums' }}>
              {pagedData.totalItems} total
            </span>
          </div>

          {loading ? (
            <LoadingSpinner label="Loading consultations" />
          ) : pagedData.items.length === 0 ? (
            <EmptyState
              icon={CalendarIcon}
              title="No consultation sessions yet"
              description="Request a consultation to discuss UK university shortlisting, scholarship applications, or student visa readiness."
              action={
                <button
                  type="button"
                  className="btn btn-primary btn-compact"
                  onClick={() => setShowBookingForm(true)}
                >
                  Request Consultation
                </button>
              }
            />
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: '14px' }}>
              <div className="directory-cards-grid">
                {pagedData.items.map((c) => {
                  const canCancel = ['REQUESTED', 'CONFIRMED', 'RESCHEDULED'].includes(c.status);
                  return (
                    <article key={c.id} className="directory-card">
                      <div className="directory-card-head">
                        <div>
                          <h3 className="directory-card-title">{c.topic}</h3>
                          <div className="directory-card-sub">
                            <span className="mono-val">{formatDateOnly(c.preferredDate)}</span>
                            <span>•</span>
                            <span className="mono-val">{c.preferredTimeSlot}</span>
                            <span>•</span>
                            <span>{c.mode === 'IN_PERSON' ? 'In Person' : 'Online'}</span>
                          </div>
                        </div>
                        <StatusBadge status={c.status} />
                      </div>

                      <div className="directory-card-meta-grid">
                        <div className="directory-meta-item">
                          <span className="directory-meta-label">Assigned advisor</span>
                          <span className="directory-meta-value">
                            {c.consultantName || 'Pending admin assignment'}
                          </span>
                        </div>
                        <div className="directory-meta-item">
                          <span className="directory-meta-label">Application</span>
                          <span className="directory-meta-value">
                            {c.applicationReference || 'General advisory'}
                          </span>
                        </div>
                      </div>

                      {c.meetingLink && (
                        <a
                          href={c.meetingLink}
                          target="_blank"
                          rel="noopener noreferrer"
                          className="official-source-link"
                        >
                          <span>Join meeting link</span>
                          <ExternalLinkIcon />
                        </a>
                      )}

                      {c.locationDetails && (
                        <div style={{ fontSize: '13px', color: 'var(--text-secondary)' }}>
                          <span style={{ fontWeight: 600 }}>Location:</span> {c.locationDetails}
                        </div>
                      )}

                      {c.consultantNotes && (
                        <div className="notice-banner notice-banner-info" style={{ padding: '10px 12px' }}>
                          <span style={{ fontWeight: 600 }}>Advisor note:</span> {c.consultantNotes}
                        </div>
                      )}

                      <div className="directory-card-foot">
                        <span className="verified-stamp">Session #{c.id}</span>
                        {canCancel && (
                          <button
                            type="button"
                            className="btn btn-danger btn-compact"
                            onClick={() => setCancelTarget(c)}
                          >
                            Cancel session
                          </button>
                        )}
                      </div>
                    </article>
                  );
                })}
              </div>

              <Pagination
                page={pagedData.page}
                totalPages={pagedData.totalPages}
                totalItems={pagedData.totalItems}
                hasPrevious={pagedData.hasPrevious}
                hasNext={pagedData.hasNext}
                onPageChange={setPage}
                disabled={loading}
              />
            </div>
          )}
        </section>
      </main>

      <ConfirmDialog
        open={Boolean(cancelTarget)}
        title="Cancel consultation"
        message={
          cancelTarget
            ? `Cancel your consultation "${cancelTarget.topic}" scheduled for ${cancelTarget.preferredDate}?`
            : ''
        }
        confirmLabel="Cancel consultation"
        confirmVariant="danger"
        busy={cancelling}
        onConfirm={handleConfirmCancel}
        onCancel={() => setCancelTarget(null)}
      />
    </div>
  );
}
