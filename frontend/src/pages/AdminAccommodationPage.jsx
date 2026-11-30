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
  createAdminAccommodationGuide,
  deleteAdminAccommodationGuide,
  fetchAdminAccommodationGuides,
  updateAdminAccommodationGuide,
} from '../services/adminService';
import { formatDateOnly } from '../utils/validation';

const PAGE_SIZE = 10;

const EMPTY_FORM = {
  title: '',
  cityOrRegion: '',
  accommodationType: 'UNIVERSITY_HALLS',
  summary: '',
  guidanceContent: '',
  estimatedWeeklyCostGbp: '',
  officialSourceUrl: '',
  status: 'ACTIVE',
};

export function AdminAccommodationPage() {
  const [searchInput, setSearchInput] = useState('');
  const [appliedSearch, setAppliedSearch] = useState('');
  const [typeFilter, setTypeFilter] = useState('ALL');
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

  const loadGuides = useCallback(async () => {
    setLoading(true);
    setError('');
    const res = await fetchAdminAccommodationGuides({
      search: appliedSearch,
      type: typeFilter,
      status: statusFilter,
      page,
      size: PAGE_SIZE,
    });
    if (res.ok && res.data && res.data.success && res.data.data) {
      setPagedData(res.data.data);
    } else {
      setError(res.error || 'Unable to load accommodation guides.');
    }
    setLoading(false);
  }, [appliedSearch, typeFilter, statusFilter, page]);

  useEffect(() => {
    document.title = 'Accommodation Guides — MAFIOSO Admin';
    loadGuides();
  }, [loadGuides]);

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
      title: row.title || '',
      cityOrRegion: row.cityOrRegion || '',
      accommodationType: row.accommodationType || 'UNIVERSITY_HALLS',
      summary: row.summary || '',
      guidanceContent: row.guidanceContent || '',
      estimatedWeeklyCostGbp: row.estimatedWeeklyCostGbp || '',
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
      const res = editingId
        ? await updateAdminAccommodationGuide(editingId, form)
        : await createAdminAccommodationGuide(form);
      if (res.ok && res.data && res.data.success) {
        setModalOpen(false);
        setFeedback(editingId ? 'Accommodation guide updated.' : 'Accommodation guide created.');
        await loadGuides();
      } else {
        setFieldErrors(res.fieldErrors || {});
        setError(res.error || 'Unable to save accommodation guide.');
      }
    } finally {
      setSaving(false);
    }
  }

  async function handleConfirmDelete() {
    if (!deleteTarget || deleting) return;
    setDeleting(true);
    try {
      const res = await deleteAdminAccommodationGuide(deleteTarget.id);
      setDeleteTarget(null);
      if (res.ok && res.data && res.data.success) {
        setFeedback('Accommodation guide deleted.');
        await loadGuides();
      } else {
        setError(res.error || 'Unable to delete accommodation guide.');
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
      header: 'Guide Title',
      render: (row) => (
        <div>
          <div className="table-primary-text">{row.title}</div>
          <div style={{ fontSize: '12px', color: 'var(--text-muted)' }}>
            {row.cityOrRegion} • {row.accommodationType.replace(/_/g, ' ')}
          </div>
        </div>
      ),
    },
    {
      key: 'estimatedWeeklyCostGbp',
      header: 'Est. Weekly Cost',
      render: (row) => <span>{row.estimatedWeeklyCostGbp || '—'}</span>,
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
      key: 'lastVerifiedAt',
      header: 'Verified',
      render: (row) => <span className="mono-val">{formatDateOnly(row.lastVerifiedAt)}</span>,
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
          kicker="Admin Portal • UK Housing"
          title="Accommodation Guidance"
          subtitle="Manage city-level UK student housing guidance, cost estimates, and official university links"
          actions={
            <button type="button" className="btn btn-primary btn-compact" onClick={openCreate}>
              <PlusIcon />
              <span>Add Guide</span>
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
                placeholder="Search accommodation guides"
                value={searchInput}
                onChange={(e) => setSearchInput(e.target.value)}
              />
              <button type="submit" className="btn btn-secondary btn-compact">
                <SearchIcon />
                <span>Filter</span>
              </button>
              <select
                aria-label="Filter type"
                className="form-input filter-select"
                style={{ width: '190px' }}
                value={typeFilter}
                onChange={(e) => {
                  setPage(1);
                  setTypeFilter(e.target.value);
                }}
              >
                <option value="ALL">All types</option>
                <option value="UNIVERSITY_HALLS">University Halls</option>
                <option value="PRIVATE_PBSA">Private PBSA</option>
                <option value="SHARED_HOUSING">Shared Housing</option>
                <option value="GENERAL_GUIDE">General Guide</option>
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
            onRetry={loadGuides}
            emptyTitle="No accommodation guides created yet"
            emptyMessage="Add UK city and housing guidance entries to publish them to the Student Portal."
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
                <div className="mono-label">UK Housing Resource</div>
                <h2 className="modal-title">
                  {editingId ? 'Edit Accommodation Guide' : 'Add Accommodation Guide'}
                </h2>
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
                  <label htmlFor="acc-title" className="form-label">Title</label>
                  <input
                    id="acc-title"
                    type="text"
                    className={`form-input${fieldErrors.title ? ' form-input-error' : ''}`}
                    value={form.title}
                    onChange={(e) => setForm({ ...form, title: e.target.value })}
                    disabled={saving}
                  />
                  {fieldErrors.title && <span className="field-error">{fieldErrors.title}</span>}
                </div>

                <div className="form-field">
                  <label htmlFor="acc-city" className="form-label">City or region</label>
                  <input
                    id="acc-city"
                    type="text"
                    className={`form-input${fieldErrors.cityOrRegion ? ' form-input-error' : ''}`}
                    placeholder="London / Manchester / UK-wide"
                    value={form.cityOrRegion}
                    onChange={(e) => setForm({ ...form, cityOrRegion: e.target.value })}
                    disabled={saving}
                  />
                  {fieldErrors.cityOrRegion && <span className="field-error">{fieldErrors.cityOrRegion}</span>}
                </div>
              </div>

              <div className="form-grid-3">
                <div className="form-field">
                  <label htmlFor="acc-type" className="form-label">Accommodation type</label>
                  <select
                    id="acc-type"
                    className="form-input"
                    value={form.accommodationType}
                    onChange={(e) => setForm({ ...form, accommodationType: e.target.value })}
                    disabled={saving}
                  >
                    <option value="UNIVERSITY_HALLS">University Halls</option>
                    <option value="PRIVATE_PBSA">Private PBSA</option>
                    <option value="SHARED_HOUSING">Shared Housing</option>
                    <option value="GENERAL_GUIDE">General Guide</option>
                  </select>
                </div>

                <div className="form-field">
                  <label htmlFor="acc-cost" className="form-label">Est. weekly cost (GBP)</label>
                  <input
                    id="acc-cost"
                    type="text"
                    className="form-input"
                    placeholder="£150 - £240 / week"
                    value={form.estimatedWeeklyCostGbp}
                    onChange={(e) => setForm({ ...form, estimatedWeeklyCostGbp: e.target.value })}
                    disabled={saving}
                  />
                </div>

                <div className="form-field">
                  <label htmlFor="acc-status" className="form-label">Status</label>
                  <select
                    id="acc-status"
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

              <div className="form-field">
                <label htmlFor="acc-url" className="form-label">Official source URL</label>
                <input
                  id="acc-url"
                  type="url"
                  className={`form-input${fieldErrors.officialSourceUrl ? ' form-input-error' : ''}`}
                  value={form.officialSourceUrl}
                  onChange={(e) => setForm({ ...form, officialSourceUrl: e.target.value })}
                  disabled={saving}
                />
                {fieldErrors.officialSourceUrl && (
                  <span className="field-error">{fieldErrors.officialSourceUrl}</span>
                )}
              </div>

              <div className="form-field">
                <label htmlFor="acc-summary" className="form-label">Summary</label>
                <input
                  id="acc-summary"
                  type="text"
                  className={`form-input${fieldErrors.summary ? ' form-input-error' : ''}`}
                  value={form.summary}
                  onChange={(e) => setForm({ ...form, summary: e.target.value })}
                  disabled={saving}
                />
                {fieldErrors.summary && <span className="field-error">{fieldErrors.summary}</span>}
              </div>

              <div className="form-field">
                <label htmlFor="acc-content" className="form-label">Guidance content</label>
                <textarea
                  id="acc-content"
                  rows={4}
                  className={`form-input form-textarea${fieldErrors.guidanceContent ? ' form-input-error' : ''}`}
                  value={form.guidanceContent}
                  onChange={(e) => setForm({ ...form, guidanceContent: e.target.value })}
                  disabled={saving}
                />
                {fieldErrors.guidanceContent && (
                  <span className="field-error">{fieldErrors.guidanceContent}</span>
                )}
              </div>

              <div className="modal-footer">
                <button type="button" className="btn btn-secondary" onClick={() => setModalOpen(false)} disabled={saving}>
                  Cancel
                </button>
                <button type="submit" className="btn btn-primary" disabled={saving}>
                  {saving ? 'Saving' : 'Save Guide'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        title="Delete accommodation guide"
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
