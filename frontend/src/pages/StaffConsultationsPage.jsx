import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { DashboardHeader } from '../components/DashboardHeader';
import { DashboardSidebar } from '../components/DashboardSidebar';
import { EmptyState } from '../components/EmptyState';
import {
  ActivityIcon,
  AwardIcon,
  BuildingIcon,
  CalendarIcon,
  CloseIcon,
  CreditCardIcon,
  ExternalLinkIcon,
  FileTextIcon,
  GraduationCapIcon,
  HomeIcon,
  MessageSquareIcon,
  PassportIcon,
  SearchIcon,
  ServerIcon,
  UsersIcon,
} from '../components/Icons';
import { LoadingSpinner } from '../components/LoadingSpinner';
import { NoticeBanner } from '../components/NoticeBanner';
import { Pagination } from '../components/Pagination';
import { StatusBadge } from '../components/StatusBadge';
import { useAuth } from '../hooks/useAuth';
import { useChat } from '../hooks/useChat';
import {
  fetchAdminConsultants,
  fetchAdminConsultations,
  updateAdminConsultation,
} from '../services/adminService';
import {
  fetchConsultantConsultations,
  updateConsultantConsultation,
} from '../services/consultantService';
import { formatDateOnly } from '../utils/validation';

const PAGE_SIZE = 10;

export function StaffConsultationsPage() {
  const { user } = useAuth();
  const { totalUnreadCount } = useChat();
  const isAdmin = user && user.role === 'ADMIN';

  const [searchInput, setSearchInput] = useState('');
  const [appliedSearch, setAppliedSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [unassignedOnly, setUnassignedOnly] = useState(false);
  const [dateFrom, setDateFrom] = useState('');
  const [dateTo, setDateTo] = useState('');
  const [page, setPage] = useState(1);

  const [consultants, setConsultants] = useState([]);
  const [pagedData, setPagedData] = useState({
    items: [],
    page: 1,
    pageSize: PAGE_SIZE,
    totalItems: 0,
    totalPages: 1,
    hasNext: false,
    hasPrevious: false,
  });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [feedback, setFeedback] = useState('');

  const [editing, setEditing] = useState(null);
  const [formConsultantId, setFormConsultantId] = useState('');
  const [formStatus, setFormStatus] = useState('CONFIRMED');
  const [formDate, setFormDate] = useState('');
  const [formSlot, setFormSlot] = useState('');
  const [formMode, setFormMode] = useState('ONLINE');
  const [formLink, setFormLink] = useState('');
  const [formLocation, setFormLocation] = useState('');
  const [formNotes, setFormNotes] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    document.title = 'Consultations — MAFIOSO Staff';
    if (isAdmin) {
      fetchAdminConsultants({ status: 'ACTIVE', page: 1, pageSize: 50 }).then((res) => {
        if (res.ok && res.data && res.data.success && res.data.data) {
          setConsultants(res.data.data.items || []);
        }
      });
    }
  }, [isAdmin]);

  const loadConsultations = useCallback(async () => {
    setLoading(true);
    setError('');
    const res = isAdmin
      ? await fetchAdminConsultations({
          search: appliedSearch,
          status: statusFilter,
          unassignedOnly,
          dateFrom,
          dateTo,
          page,
          size: PAGE_SIZE,
        })
      : await fetchConsultantConsultations({
          search: appliedSearch,
          status: statusFilter,
          dateFrom,
          dateTo,
          page,
          size: PAGE_SIZE,
        });

    if (res.ok && res.data && res.data.success && res.data.data) {
      setPagedData(res.data.data);
    } else {
      setError(res.error || 'Unable to load consultations.');
    }
    setLoading(false);
  }, [isAdmin, appliedSearch, statusFilter, unassignedOnly, dateFrom, dateTo, page]);

  useEffect(() => {
    loadConsultations();
  }, [loadConsultations]);

  function openManageModal(item) {
    setEditing(item);
    setFormConsultantId(item.consultantId ? String(item.consultantId) : '');
    setFormStatus(item.status === 'REQUESTED' ? 'CONFIRMED' : item.status);
    setFormDate(item.preferredDate || '');
    setFormSlot(item.preferredTimeSlot || '');
    setFormMode(item.mode || 'ONLINE');
    setFormLink(item.meetingLink || '');
    setFormLocation(item.locationDetails || '');
    setFormNotes(item.consultantNotes || '');
    setFieldErrors({});
  }

  async function handleSaveUpdate(e) {
    e.preventDefault();
    if (!editing || saving) return;
    setSaving(true);
    setError('');
    setFeedback('');
    setFieldErrors({});
    try {
      const payload = {
        status: formStatus,
        preferredDate: formDate || null,
        preferredTimeSlot: formSlot.trim() || null,
        mode: formMode,
        meetingLink: formLink.trim() || null,
        locationDetails: formLocation.trim() || null,
        consultantNotes: formNotes.trim() || null,
      };
      if (isAdmin && formConsultantId) {
        payload.consultantId = Number(formConsultantId);
      }

      const res = isAdmin
        ? await updateAdminConsultation(editing.id, payload)
        : await updateConsultantConsultation(editing.id, payload);

      if (res.ok && res.data && res.data.success) {
        setFeedback(`Consultation #${editing.id} updated.`);
        setEditing(null);
        await loadConsultations();
      } else {
        setFieldErrors(res.fieldErrors || {});
        setError(res.error || 'Unable to update consultation.');
      }
    } finally {
      setSaving(false);
    }
  }

  const sidebarSections = isAdmin
    ? [
        {
          title: 'Administration',
          items: [
            { to: '/staff/dashboard', label: 'Overview', icon: ActivityIcon },
            { to: '/staff/applications', label: 'Applications', icon: FileTextIcon },
            { to: '/staff/students', label: 'Students', icon: GraduationCapIcon },
            { to: '/staff/consultants', label: 'Consultants', icon: UsersIcon },
            { to: '/staff/payments', label: 'Payments', icon: CreditCardIcon },
            { to: '/staff/chat', label: 'Chat Oversight', icon: MessageSquareIcon },
          ],
        },
        {
          title: 'UK study services',
          items: [
            { to: '/staff/uk-directory', label: 'Universities & Courses', icon: BuildingIcon },
            { to: '/staff/scholarships', label: 'Scholarships', icon: AwardIcon },
            { to: '/staff/visa-checklists', label: 'Visa Checklists', icon: PassportIcon },
            { to: '/staff/accommodation', label: 'Accommodation', icon: HomeIcon },
            { to: '/staff/consultations', label: 'Consultations', icon: CalendarIcon },
            { to: '/health', label: 'System Health', icon: ServerIcon },
          ],
        },
      ]
    : [
        {
          title: 'Advisory caseload',
          items: [
            { to: '/staff/dashboard', label: 'Overview', icon: ActivityIcon },
            { to: '/staff/assigned-students', label: 'Assigned Students', icon: UsersIcon },
            { to: '/staff/applications', label: 'Assigned Applications', icon: FileTextIcon },
            { to: '/staff/consultations', label: 'Consultations', icon: CalendarIcon },
            { to: '/staff/payments', label: 'Payments', icon: CreditCardIcon },
            { to: '/staff/chat', label: 'Live Chat', icon: MessageSquareIcon, badgeCount: totalUnreadCount },
          ],
        },
      ];

  return (
    <div className="dashboard-container">
      <DashboardSidebar sections={sidebarSections} />

      <main className="dashboard-main-content">
        <DashboardHeader
          kicker={isAdmin ? 'Admin Portal • Consultation Oversight' : 'Consultant Portal • Advisory Schedule'}
          title="Consultation Schedule"
          subtitle={
            isAdmin
              ? 'Assign advisors and manage student consultation requests across the platform'
              : 'Confirm, reschedule, and complete consultations assigned to your caseload'
          }
        />

        {feedback && <NoticeBanner type="success">{feedback}</NoticeBanner>}
        {error && <NoticeBanner type="error">{error}</NoticeBanner>}

        <form
          className="directory-filter-bar"
          style={{ marginBottom: '20px' }}
          onSubmit={(e) => {
            e.preventDefault();
            setPage(1);
            setAppliedSearch(searchInput.trim());
          }}
        >
          <div className="directory-filter-field directory-filter-search">
            <label htmlFor="staff-consult-search" className="form-label">Search</label>
            <div style={{ display: 'flex', gap: '8px' }}>
              <input
                id="staff-consult-search"
                type="text"
                className="form-input"
                placeholder="Search student, topic, or reference"
                value={searchInput}
                onChange={(e) => setSearchInput(e.target.value)}
              />
              <button type="submit" className="btn btn-secondary btn-compact" style={{ height: '42px' }}>
                <SearchIcon />
                <span>Filter</span>
              </button>
            </div>
          </div>

          <div className="directory-filter-field">
            <label htmlFor="staff-consult-status" className="form-label">Status</label>
            <select
              id="staff-consult-status"
              className="form-input"
              value={statusFilter}
              onChange={(e) => {
                setPage(1);
                setStatusFilter(e.target.value);
              }}
            >
              <option value="ALL">All statuses</option>
              <option value="REQUESTED">Requested</option>
              <option value="CONFIRMED">Confirmed</option>
              <option value="RESCHEDULED">Rescheduled</option>
              <option value="COMPLETED">Completed</option>
              <option value="CANCELLED">Cancelled</option>
            </select>
          </div>

          <div className="directory-filter-field">
            <label htmlFor="staff-consult-from" className="form-label">From date</label>
            <input
              id="staff-consult-from"
              type="date"
              className="form-input"
              value={dateFrom}
              onChange={(e) => {
                setPage(1);
                setDateFrom(e.target.value);
              }}
            />
          </div>

          <div className="directory-filter-field">
            <label htmlFor="staff-consult-to" className="form-label">To date</label>
            <input
              id="staff-consult-to"
              type="date"
              className="form-input"
              value={dateTo}
              onChange={(e) => {
                setPage(1);
                setDateTo(e.target.value);
              }}
            />
          </div>

          {isAdmin && (
            <label className="checkbox-inline" style={{ paddingBottom: '2px' }}>
              <input
                type="checkbox"
                checked={unassignedOnly}
                onChange={(e) => {
                  setPage(1);
                  setUnassignedOnly(e.target.checked);
                }}
              />
              <span>Unassigned only</span>
            </label>
          )}
        </form>

        {loading ? (
          <LoadingSpinner label="Loading consultations" />
        ) : pagedData.items.length === 0 ? (
          <EmptyState
            icon={CalendarIcon}
            title="No consultations found"
            description={
              isAdmin
                ? 'Student consultation requests will appear here for consultant assignment and scheduling.'
                : 'Consultations assigned to you will appear here when students book advisory sessions.'
            }
          />
        ) : (
          <div style={{ display: 'flex', flexDirection: 'column', gap: '16px' }}>
            <div className="directory-cards-grid">
              {pagedData.items.map((c) => (
                <article key={c.id} className="directory-card">
                  <div className="directory-card-head">
                    <div>
                      <h2 className="directory-card-title">{c.topic}</h2>
                      <div className="directory-card-sub">
                        <span>{c.studentName}</span>
                        <span>•</span>
                        <span className="mono-val">{c.studentEmail}</span>
                      </div>
                    </div>
                    <StatusBadge status={c.status} />
                  </div>

                  <div className="directory-card-meta-grid">
                    <div className="directory-meta-item">
                      <span className="directory-meta-label">Schedule</span>
                      <span className="directory-meta-value">
                        {formatDateOnly(c.preferredDate)} • {c.preferredTimeSlot}
                      </span>
                    </div>
                    <div className="directory-meta-item">
                      <span className="directory-meta-label">Mode</span>
                      <span className="directory-meta-value">
                        {c.mode === 'IN_PERSON' ? 'In Person' : 'Online'}
                      </span>
                    </div>
                    <div className="directory-meta-item">
                      <span className="directory-meta-label">Consultant</span>
                      <span className="directory-meta-value">
                        {c.consultantName || 'Unassigned'}
                      </span>
                    </div>
                    <div className="directory-meta-item">
                      <span className="directory-meta-label">Application</span>
                      <span className="directory-meta-value">
                        {c.applicationId ? (
                          <Link to={`/staff/applications/${c.applicationId}`} className="text-link">
                            {c.applicationReference || `#${c.applicationId}`}
                          </Link>
                        ) : (
                          'General'
                        )}
                      </span>
                    </div>
                  </div>

                  {c.studentNotes && (
                    <div style={{ fontSize: '13px', color: 'var(--text-secondary)' }}>
                      <span style={{ fontWeight: 600 }}>Student notes:</span> {c.studentNotes}
                    </div>
                  )}

                  {c.meetingLink && (
                    <a
                      href={c.meetingLink}
                      target="_blank"
                      rel="noopener noreferrer"
                      className="official-source-link"
                    >
                      <span>Meeting link</span>
                      <ExternalLinkIcon />
                    </a>
                  )}

                  {c.locationDetails && (
                    <div style={{ fontSize: '13px', color: 'var(--text-secondary)' }}>
                      <span style={{ fontWeight: 600 }}>Location:</span> {c.locationDetails}
                    </div>
                  )}

                  <div className="directory-card-foot">
                    <span className="verified-stamp">Session #{c.id}</span>
                    <button
                      type="button"
                      className="btn btn-primary btn-compact"
                      onClick={() => openManageModal(c)}
                    >
                      Manage session
                    </button>
                  </div>
                </article>
              ))}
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
      </main>

      {editing && (
        <div
          className="modal-backdrop"
          role="presentation"
          onClick={(e) => {
            if (e.target === e.currentTarget && !saving) setEditing(null);
          }}
        >
          <div className="modal-card modal-card-wide" role="dialog" aria-modal="true" aria-labelledby="manage-consult-title">
            <div className="modal-header">
              <div>
                <div className="mono-label">Consultation #{editing.id} • {editing.studentName}</div>
                <h2 id="manage-consult-title" className="modal-title">{editing.topic}</h2>
              </div>
              <button
                type="button"
                className="modal-close-btn"
                onClick={() => setEditing(null)}
                disabled={saving}
                aria-label="Close modal"
              >
                <CloseIcon />
              </button>
            </div>

            <form className="auth-form" onSubmit={handleSaveUpdate}>
              {isAdmin && (
                <div className="form-field">
                  <label htmlFor="edit-consult-advisor" className="form-label">Assigned consultant</label>
                  <select
                    id="edit-consult-advisor"
                    className={`form-input${fieldErrors.consultantId ? ' form-input-error' : ''}`}
                    value={formConsultantId}
                    onChange={(e) => setFormConsultantId(e.target.value)}
                    disabled={saving}
                  >
                    <option value="">Unassigned</option>
                    {consultants.map((c) => (
                      <option key={c.id} value={String(c.id)}>
                        {c.fullName} ({c.email})
                      </option>
                    ))}
                  </select>
                  {fieldErrors.consultantId && <span className="field-error">{fieldErrors.consultantId}</span>}
                </div>
              )}

              <div className="form-grid-2">
                <div className="form-field">
                  <label htmlFor="edit-consult-status" className="form-label">Status</label>
                  <select
                    id="edit-consult-status"
                    className={`form-input${fieldErrors.status ? ' form-input-error' : ''}`}
                    value={formStatus}
                    onChange={(e) => setFormStatus(e.target.value)}
                    disabled={saving}
                  >
                    {isAdmin && <option value="REQUESTED">Requested</option>}
                    <option value="CONFIRMED">Confirmed</option>
                    <option value="RESCHEDULED">Rescheduled</option>
                    <option value="COMPLETED">Completed</option>
                    <option value="CANCELLED">Cancelled</option>
                  </select>
                  {fieldErrors.status && <span className="field-error">{fieldErrors.status}</span>}
                </div>

                <div className="form-field">
                  <label htmlFor="edit-consult-mode" className="form-label">Mode</label>
                  <select
                    id="edit-consult-mode"
                    className="form-input"
                    value={formMode}
                    onChange={(e) => setFormMode(e.target.value)}
                    disabled={saving}
                  >
                    <option value="ONLINE">Online</option>
                    <option value="IN_PERSON">In Person</option>
                  </select>
                </div>
              </div>

              <div className="form-grid-2">
                <div className="form-field">
                  <label htmlFor="edit-consult-date" className="form-label">Date</label>
                  <input
                    id="edit-consult-date"
                    type="date"
                    className="form-input"
                    value={formDate}
                    onChange={(e) => setFormDate(e.target.value)}
                    disabled={saving}
                  />
                </div>

                <div className="form-field">
                  <label htmlFor="edit-consult-slot" className="form-label">Time slot</label>
                  <input
                    id="edit-consult-slot"
                    type="text"
                    className="form-input"
                    value={formSlot}
                    onChange={(e) => setFormSlot(e.target.value)}
                    disabled={saving}
                  />
                </div>
              </div>

              <div className="form-field">
                <label htmlFor="edit-consult-link" className="form-label">
                  Meeting link <span className="form-label-optional">(for online sessions)</span>
                </label>
                <input
                  id="edit-consult-link"
                  type="url"
                  className={`form-input${fieldErrors.meetingLink ? ' form-input-error' : ''}`}
                  placeholder="https://meet.google.com/..."
                  value={formLink}
                  onChange={(e) => setFormLink(e.target.value)}
                  disabled={saving}
                />
                {fieldErrors.meetingLink && <span className="field-error">{fieldErrors.meetingLink}</span>}
              </div>

              <div className="form-field">
                <label htmlFor="edit-consult-loc" className="form-label">
                  Office location <span className="form-label-optional">(for in-person sessions)</span>
                </label>
                <input
                  id="edit-consult-loc"
                  type="text"
                  className="form-input"
                  placeholder="Dhaka Advisory Office, Room / Floor"
                  value={formLocation}
                  onChange={(e) => setFormLocation(e.target.value)}
                  disabled={saving}
                />
              </div>

              <div className="form-field">
                <label htmlFor="edit-consult-notes" className="form-label">Consultant notes</label>
                <textarea
                  id="edit-consult-notes"
                  rows={2}
                  className="form-input form-textarea"
                  placeholder="Agenda, reschedule reason, or post-session summary"
                  value={formNotes}
                  onChange={(e) => setFormNotes(e.target.value)}
                  disabled={saving}
                />
              </div>

              <div className="modal-footer">
                <button
                  type="button"
                  className="btn btn-secondary"
                  onClick={() => setEditing(null)}
                  disabled={saving}
                >
                  Cancel
                </button>
                <button type="submit" className="btn btn-primary" disabled={saving}>
                  {saving ? 'Saving' : 'Save Changes'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
