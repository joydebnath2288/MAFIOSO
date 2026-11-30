import { useCallback, useEffect, useState } from 'react';
import { ConfirmDialog } from '../components/ConfirmDialog';
import { DashboardHeader } from '../components/DashboardHeader';
import { DashboardSidebar } from '../components/DashboardSidebar';
import { DataTable } from '../components/DataTable';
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
  PlusIcon,
  SearchIcon,
  ServerIcon,
  UsersIcon,
} from '../components/Icons';
import { NoticeBanner } from '../components/NoticeBanner';
import { Pagination } from '../components/Pagination';
import { StatusBadge } from '../components/StatusBadge';
import {
  createAdminScholarship,
  deleteAdminScholarship,
  fetchAdminScholarships,
  fetchAdminUniversities,
  updateAdminScholarship,
} from '../services/adminService';
import { formatDateOnly } from '../utils/validation';

const PAGE_SIZE = 10;

const EMPTY_FORM = {
  universityId: '',
  title: '',
  provider: '',
  degreeLevel: 'BOTH',
  fundingType: '',
  amountSummary: '',
  eligibilitySummary: '',
  applicationDeadline: '',
  officialSourceUrl: '',
  status: 'ACTIVE',
};

export function AdminScholarshipsPage() {
  const [searchInput, setSearchInput] = useState('');
  const [appliedSearch, setAppliedSearch] = useState('');
  const [degreeFilter, setDegreeFilter] = useState('ALL');
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [page, setPage] = useState(1);

  const [universities, setUniversities] = useState([]);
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

  const [modalOpen, setModalOpen] = useState(false);
  const [editingId, setEditingId] = useState(null);
  const [form, setForm] = useState(EMPTY_FORM);
  const [fieldErrors, setFieldErrors] = useState({});
  const [saving, setSaving] = useState(false);
  const [deleteTarget, setDeleteTarget] = useState(null);
  const [deleting, setDeleting] = useState(false);

  useEffect(() => {
    document.title = 'Manage Scholarships — MAFIOSO Admin';
    fetchAdminUniversities({ page: 1, size: 50 }).then((res) => {
      if (res.ok && res.data && res.data.success && res.data.data) {
        setUniversities(res.data.data.items || []);
      }
    });
  }, []);

  const loadScholarships = useCallback(async () => {
    setLoading(true);
    setError('');
    const res = await fetchAdminScholarships({
      search: appliedSearch,
      degreeLevel: degreeFilter,
      status: statusFilter,
      page,
      size: PAGE_SIZE,
    });
    if (res.ok && res.data && res.data.success && res.data.data) {
      setPagedData(res.data.data);
    } else {
      setError(res.error || 'Unable to load scholarships.');
    }
    setLoading(false);
  }, [appliedSearch, degreeFilter, statusFilter, page]);

  useEffect(() => {
    loadScholarships();
  }, [loadScholarships]);

  function openCreate() {
    setEditingId(null);
    setForm(EMPTY_FORM);
    setFieldErrors({});
    setError('');
    setModalOpen(true);
  }

  function openEdit(row) {
    setEditingId(row.id);
    setForm({
      universityId: row.universityId ? String(row.universityId) : '',
      title: row.title || '',
      provider: row.provider || '',
      degreeLevel: row.degreeLevel || 'BOTH',
      fundingType: row.fundingType || '',
      amountSummary: row.amountSummary || '',
      eligibilitySummary: row.eligibilitySummary || '',
      applicationDeadline: row.applicationDeadline || '',
      officialSourceUrl: row.officialSourceUrl || '',
      status: row.status || 'ACTIVE',
    });
    setFieldErrors({});
    setError('');
    setModalOpen(true);
  }

  async function handleSave(e) {
    e.preventDefault();
    if (saving) return;
    setSaving(true);
    setError('');
    setFeedback('');
    setFieldErrors({});
    try {
      const payload = {
        ...form,
        universityId: form.universityId ? Number(form.universityId) : null,
        applicationDeadline: form.applicationDeadline || null,
      };
      const res = editingId
        ? await updateAdminScholarship(editingId, payload)
        : await createAdminScholarship(payload);
      if (res.ok && res.data && res.data.success) {
        setModalOpen(false);
        setFeedback(editingId ? 'Scholarship updated.' : 'Scholarship created.');
        await loadScholarships();
      } else {
        setFieldErrors(res.fieldErrors || {});
        setError(res.error || 'Unable to save scholarship.');
      }
    } finally {
      setSaving(false);
    }
  }

  async function handleConfirmDelete() {
    if (!deleteTarget || deleting) return;
    setDeleting(true);
    try {
      const res = await deleteAdminScholarship(deleteTarget.id);
      setDeleteTarget(null);
      if (res.ok && res.data && res.data.success) {
        setFeedback('Scholarship deleted.');
        await loadScholarships();
      } else {
        setError(res.error || 'Unable to delete scholarship.');
      }
    } finally {
      setDeleting(false);
    }
  }

  const sidebarSections = [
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
  ];

  const columns = [
    {
      key: 'title',
      header: 'Scholarship',
      render: (row) => (
        <div>
          <div className="table-primary-text">{row.title}</div>
          <div style={{ fontSize: '12px', color: 'var(--text-muted)' }}>
            {row.provider}{row.universityName ? ` • ${row.universityName}` : ' • National / External'}
          </div>
        </div>
      ),
    },
    {
      key: 'degreeLevel',
      header: 'Level',
      render: (row) => <span className="mono-badge">{row.degreeLevel}</span>,
    },
    {
      key: 'amountSummary',
      header: 'Award',
      render: (row) => <span>{row.amountSummary}</span>,
    },
    {
      key: 'applicationDeadline',
      header: 'Deadline',
      render: (row) => (
        <span className="mono-val">
          {row.applicationDeadline ? formatDateOnly(row.applicationDeadline) : 'Rolling'}
        </span>
      ),
    },
    {
      key: 'officialSourceUrl',
      header: 'Source',
      render: (row) => (
        <a href={row.officialSourceUrl} target="_blank" rel="noopener noreferrer" className="official-source-link">
          <span>Official</span>
          <ExternalLinkIcon />
        </a>
      ),
    },
    {
      key: 'status',
      header: 'Status',
      render: (row) => <StatusBadge status={row.status} />,
    },
    {
      key: 'actions',
      header: 'Actions',
      align: 'right',
      render: (row) => (
        <div style={{ display: 'inline-flex', gap: '8px' }}>
          <button type="button" className="btn btn-secondary btn-compact" onClick={() => openEdit(row)}>
            Edit
          </button>
          <button type="button" className="btn btn-danger btn-compact" onClick={() => setDeleteTarget(row)}>
            Delete
          </button>
        </div>
      ),
    },
  ];

  return (
    <div className="dashboard-container">
      <DashboardSidebar sections={sidebarSections} />

      <main className="dashboard-main-content">
        <DashboardHeader
          kicker="Admin Portal • UK Funding"
          title="Scholarship Management"
          subtitle="Publish verified university-specific and national UK scholarships"
          actions={
            <button type="button" className="btn btn-primary btn-compact" onClick={openCreate}>
              <PlusIcon />
              <span>Add Scholarship</span>
            </button>
          }
        />

        {feedback && <NoticeBanner type="success">{feedback}</NoticeBanner>}
        {error && !modalOpen && <NoticeBanner type="error">{error}</NoticeBanner>}

        <section className="section-card">
          <form
            className="section-card-header"
            onSubmit={(e) => {
              e.preventDefault();
              setPage(1);
              setAppliedSearch(searchInput.trim());
            }}
          >
            <div style={{ display: 'flex', gap: '10px', flexWrap: 'wrap', flex: 1 }}>
              <input
                type="text"
                className="form-input"
                style={{ maxWidth: '280px' }}
                placeholder="Search scholarships"
                value={searchInput}
                onChange={(e) => setSearchInput(e.target.value)}
              />
              <button type="submit" className="btn btn-secondary btn-compact">
                <SearchIcon />
                <span>Filter</span>
              </button>
              <select
                aria-label="Filter degree"
                className="form-input filter-select"
                style={{ width: '160px' }}
                value={degreeFilter}
                onChange={(e) => {
                  setPage(1);
                  setDegreeFilter(e.target.value);
                }}
              >
                <option value="ALL">All levels</option>
                <option value="BSC">BSc</option>
                <option value="MSC">MSc</option>
                <option value="BOTH">Both</option>
              </select>
              <select
                aria-label="Filter status"
                className="form-input filter-select"
                style={{ width: '150px' }}
                value={statusFilter}
                onChange={(e) => {
                  setPage(1);
                  setStatusFilter(e.target.value);
                }}
              >
                <option value="ALL">All statuses</option>
                <option value="ACTIVE">Active</option>
                <option value="INACTIVE">Inactive</option>
              </select>
            </div>
            <span className="mono-label">{pagedData.totalItems} total</span>
          </form>

          <DataTable
            columns={columns}
            rows={pagedData.items}
            loading={loading}
            onRetry={loadScholarships}
            emptyTitle="No scholarships created yet"
            emptyMessage="Add verified UK scholarships to publish them on the public Scholarships page and Student Scholarship Finder."
          />

          <Pagination
            page={pagedData.page}
            totalPages={pagedData.totalPages}
            totalItems={pagedData.totalItems}
            hasPrevious={pagedData.hasPrevious}
            hasNext={pagedData.hasNext}
            onPageChange={setPage}
            disabled={loading}
          />
        </section>
      </main>

      {modalOpen && (
        <div
          className="modal-backdrop"
          role="presentation"
          onClick={(e) => {
            if (e.target === e.currentTarget && !saving) setModalOpen(false);
          }}
        >
          <div className="modal-card modal-card-wide" role="dialog" aria-modal="true">
            <div className="modal-header">
              <div>
                <div className="mono-label">UK Funding Record</div>
                <h2 className="modal-title">{editingId ? 'Edit Scholarship' : 'Add Scholarship'}</h2>
              </div>
              <button
                type="button"
                className="modal-close-btn"
                onClick={() => setModalOpen(false)}
                disabled={saving}
                aria-label="Close modal"
              >
                <CloseIcon />
              </button>
            </div>

            {error && <NoticeBanner type="error">{error}</NoticeBanner>}

            <form className="auth-form" onSubmit={handleSave} noValidate>
              <div className="form-grid-2">
                <div className="form-field">
                  <label htmlFor="sch-form-title" className="form-label">Scholarship title</label>
                  <input
                    id="sch-form-title"
                    type="text"
                    className={`form-input${fieldErrors.title ? ' form-input-error' : ''}`}
                    value={form.title}
                    onChange={(e) => setForm({ ...form, title: e.target.value })}
                    disabled={saving}
                  />
                  {fieldErrors.title && <span className="field-error">{fieldErrors.title}</span>}
                </div>

                <div className="form-field">
                  <label htmlFor="sch-form-provider" className="form-label">Provider / awarding body</label>
                  <input
                    id="sch-form-provider"
                    type="text"
                    className={`form-input${fieldErrors.provider ? ' form-input-error' : ''}`}
                    value={form.provider}
                    onChange={(e) => setForm({ ...form, provider: e.target.value })}
                    disabled={saving}
                  />
                  {fieldErrors.provider && <span className="field-error">{fieldErrors.provider}</span>}
                </div>
              </div>

              <div className="form-grid-3">
                <div className="form-field">
                  <label htmlFor="sch-form-uni" className="form-label">Linked university</label>
                  <select
                    id="sch-form-uni"
                    className="form-input"
                    value={form.universityId}
                    onChange={(e) => setForm({ ...form, universityId: e.target.value })}
                    disabled={saving}
                  >
                    <option value="">National / External (No university)</option>
                    {universities.map((u) => (
                      <option key={u.id} value={String(u.id)}>
                        {u.name}
                      </option>
                    ))}
                  </select>
                </div>

                <div className="form-field">
                  <label htmlFor="sch-form-degree" className="form-label">Degree level</label>
                  <select
                    id="sch-form-degree"
                    className="form-input"
                    value={form.degreeLevel}
                    onChange={(e) => setForm({ ...form, degreeLevel: e.target.value })}
                    disabled={saving}
                  >
                    <option value="BOTH">BSc & MSc</option>
                    <option value="BSC">BSc Only</option>
                    <option value="MSC">MSc Only</option>
                  </select>
                </div>

                <div className="form-field">
                  <label htmlFor="sch-form-status" className="form-label">Status</label>
                  <select
                    id="sch-form-status"
                    className="form-input"
                    value={form.status}
                    onChange={(e) => setForm({ ...form, status: e.target.value })}
                    disabled={saving}
                  >
                    <option value="ACTIVE">Active</option>
                    <option value="INACTIVE">Inactive</option>
                  </select>
                </div>
              </div>

              <div className="form-grid-3">
                <div className="form-field">
                  <label htmlFor="sch-form-type" className="form-label">Funding type</label>
                  <input
                    id="sch-form-type"
                    type="text"
                    className={`form-input${fieldErrors.fundingType ? ' form-input-error' : ''}`}
                    placeholder="Merit Scholarship / Fellowship"
                    value={form.fundingType}
                    onChange={(e) => setForm({ ...form, fundingType: e.target.value })}
                    disabled={saving}
                  />
                  {fieldErrors.fundingType && <span className="field-error">{fieldErrors.fundingType}</span>}
                </div>

                <div className="form-field">
                  <label htmlFor="sch-form-amount" className="form-label">Amount summary</label>
                  <input
                    id="sch-form-amount"
                    type="text"
                    className={`form-input${fieldErrors.amountSummary ? ' form-input-error' : ''}`}
                    placeholder="£5,000 tuition fee reduction"
                    value={form.amountSummary}
                    onChange={(e) => setForm({ ...form, amountSummary: e.target.value })}
                    disabled={saving}
                  />
                  {fieldErrors.amountSummary && <span className="field-error">{fieldErrors.amountSummary}</span>}
                </div>

                <div className="form-field">
                  <label htmlFor="sch-form-deadline" className="form-label">Deadline</label>
                  <input
                    id="sch-form-deadline"
                    type="date"
                    className="form-input"
                    value={form.applicationDeadline}
                    onChange={(e) => setForm({ ...form, applicationDeadline: e.target.value })}
                    disabled={saving}
                  />
                </div>
              </div>

              <div className="form-field">
                <label htmlFor="sch-form-url" className="form-label">Official source URL</label>
                <input
                  id="sch-form-url"
                  type="url"
                  className={`form-input${fieldErrors.officialSourceUrl ? ' form-input-error' : ''}`}
                  placeholder="https://www.chevening.org/"
                  value={form.officialSourceUrl}
                  onChange={(e) => setForm({ ...form, officialSourceUrl: e.target.value })}
                  disabled={saving}
                />
                {fieldErrors.officialSourceUrl && (
                  <span className="field-error">{fieldErrors.officialSourceUrl}</span>
                )}
              </div>

              <div className="form-field">
                <label htmlFor="sch-form-elig" className="form-label">Eligibility summary</label>
                <textarea
                  id="sch-form-elig"
                  rows={3}
                  className="form-input form-textarea"
                  value={form.eligibilitySummary}
                  onChange={(e) => setForm({ ...form, eligibilitySummary: e.target.value })}
                  disabled={saving}
                />
              </div>

              <div className="modal-footer">
                <button type="button" className="btn btn-secondary" onClick={() => setModalOpen(false)} disabled={saving}>
                  Cancel
                </button>
                <button type="submit" className="btn btn-primary" disabled={saving}>
                  {saving ? 'Saving' : 'Save Scholarship'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        title="Delete scholarship"
        message={deleteTarget ? `Delete "${deleteTarget.title}"?` : ''}
        confirmLabel="Delete"
        confirmVariant="danger"
        busy={deleting}
        onConfirm={handleConfirmDelete}
        onCancel={() => setDeleteTarget(null)}
      />
    </div>
  );
}
