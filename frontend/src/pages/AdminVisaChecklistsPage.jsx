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
  createAdminVisaTemplate,
  deleteAdminVisaTemplate,
  fetchAdminVisaTemplates,
  updateAdminVisaTemplate,
} from '../services/adminService';

const PAGE_SIZE = 20;

const EMPTY_FORM = {
  itemKey: '',
  itemTitle: '',
  category: 'CAS & Admission',
  description: '',
  officialGuidanceUrl: 'https://www.gov.uk/student-visa',
  required: true,
  displayOrder: 1,
  status: 'ACTIVE',
};

export function AdminVisaChecklistsPage() {
  const [searchInput, setSearchInput] = useState('');
  const [appliedSearch, setAppliedSearch] = useState('');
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

  const loadTemplates = useCallback(async () => {
    setLoading(true);
    setError('');
    const res = await fetchAdminVisaTemplates({
      search: appliedSearch,
      status: statusFilter,
      page,
      size: PAGE_SIZE,
    });
    if (res.ok && res.data && res.data.success && res.data.data) {
      setPagedData(res.data.data);
    } else {
      setError(res.error || 'Unable to load visa checklist templates.');
    }
    setLoading(false);
  }, [appliedSearch, statusFilter, page]);

  useEffect(() => {
    document.title = 'Visa Checklist Templates — MAFIOSO Admin';
    loadTemplates();
  }, [loadTemplates]);

  function openCreate() {
    setEditingId(null);
    setForm({ ...EMPTY_FORM, displayOrder: (pagedData.totalItems || 0) + 1 });
    setFieldErrors({});
    setError('');
    setModalOpen(true);
  }

  function openEdit(row) {
    setEditingId(row.id);
    setForm({
      itemKey: row.itemKey || '',
      itemTitle: row.itemTitle || '',
      category: row.category || 'CAS & Admission',
      description: row.description || '',
      officialGuidanceUrl: row.officialGuidanceUrl || '',
      required: Boolean(row.required),
      displayOrder: row.displayOrder || 1,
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
        displayOrder: Number(form.displayOrder) || 1,
      };
      const res = editingId
        ? await updateAdminVisaTemplate(editingId, payload)
        : await createAdminVisaTemplate(payload);
      if (res.ok && res.data && res.data.success) {
        setModalOpen(false);
        setFeedback(editingId ? 'Visa checklist template updated.' : 'Visa checklist template created.');
        await loadTemplates();
      } else {
        setFieldErrors(res.fieldErrors || {});
        setError(res.error || 'Unable to save template.');
      }
    } finally {
      setSaving(false);
    }
  }

  async function handleConfirmDelete() {
    if (!deleteTarget || deleting) return;
    setDeleting(true);
    try {
      const res = await deleteAdminVisaTemplate(deleteTarget.id);
      setDeleteTarget(null);
      if (res.ok && res.data && res.data.success) {
        setFeedback('Template deleted.');
        await loadTemplates();
      } else {
        setError(res.error || 'Unable to delete template.');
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
      key: 'displayOrder',
      header: 'Order',
      render: (row) => <span className="mono-val">{row.displayOrder}</span>,
    },
    {
      key: 'itemTitle',
      header: 'Checklist Item',
      render: (row) => (
        <div>
          <div className="table-primary-text">{row.itemTitle}</div>
          <div style={{ fontSize: '12px', color: 'var(--text-muted)' }}>
            <span className="mono-val">{row.itemKey}</span> • {row.category}
          </div>
        </div>
      ),
    },
    {
      key: 'required',
      header: 'Requirement',
      render: (row) => <span className="mono-badge">{row.required ? 'Required' : 'Optional'}</span>,
    },
    {
      key: 'officialGuidanceUrl',
      header: 'GOV.UK Link',
      render: (row) => (
        <a href={row.officialGuidanceUrl} target="_blank" rel="noopener noreferrer" className="official-source-link">
          <span>GOV.UK</span>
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
          kicker="Admin Portal • UKVI Templates"
          title="UK Student Visa Checklist Templates"
          subtitle="Manage reusable GOV.UK Student Visa checklist items applied to student applications"
          actions={
            <button type="button" className="btn btn-primary btn-compact" onClick={openCreate}>
              <PlusIcon />
              <span>Add Template Item</span>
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
                placeholder="Search checklist templates"
                value={searchInput}
                onChange={(e) => setSearchInput(e.target.value)}
              />
              <button type="submit" className="btn btn-secondary btn-compact">
                <SearchIcon />
                <span>Filter</span>
              </button>
              <select
                aria-label="Filter status"
                className="form-input filter-select"
                style={{ width: '160px' }}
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
            onRetry={loadTemplates}
            emptyTitle="No checklist templates found"
            emptyMessage="Add active templates to initialize them across student application checklists."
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
                <div className="mono-label">GOV.UK Checklist Template</div>
                <h2 className="modal-title">{editingId ? 'Edit Template Item' : 'Add Template Item'}</h2>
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
                  <label htmlFor="tpl-key" className="form-label">Template key</label>
                  <input
                    id="tpl-key"
                    type="text"
                    className={`form-input${fieldErrors.itemKey ? ' form-input-error' : ''}`}
                    placeholder="BIOMETRIC_BRP_CHECK"
                    value={form.itemKey}
                    onChange={(e) => setForm({ ...form, itemKey: e.target.value.toUpperCase() })}
                    disabled={saving}
                  />
                  {fieldErrors.itemKey && <span className="field-error">{fieldErrors.itemKey}</span>}
                </div>

                <div className="form-field">
                  <label htmlFor="tpl-cat" className="form-label">Category</label>
                  <select
                    id="tpl-cat"
                    className="form-input"
                    value={form.category}
                    onChange={(e) => setForm({ ...form, category: e.target.value })}
                    disabled={saving}
                  >
                    <option value="CAS & Admission">CAS & Admission</option>
                    <option value="Identity & Passport">Identity & Passport</option>
                    <option value="Financial Evidence">Financial Evidence</option>
                    <option value="Health & TB Test">Health & TB Test</option>
                    <option value="Visa Application & IHS">Visa Application & IHS</option>
                  </select>
                </div>
              </div>

              <div className="form-field">
                <label htmlFor="tpl-title" className="form-label">Item title</label>
                <input
                  id="tpl-title"
                  type="text"
                  className={`form-input${fieldErrors.itemTitle ? ' form-input-error' : ''}`}
                  value={form.itemTitle}
                  onChange={(e) => setForm({ ...form, itemTitle: e.target.value })}
                  disabled={saving}
                />
                {fieldErrors.itemTitle && <span className="field-error">{fieldErrors.itemTitle}</span>}
              </div>

              <div className="form-grid-3">
                <div className="form-field">
                  <label htmlFor="tpl-order" className="form-label">Display order</label>
                  <input
                    id="tpl-order"
                    type="number"
                    min="1"
                    className="form-input"
                    value={form.displayOrder}
                    onChange={(e) => setForm({ ...form, displayOrder: e.target.value })}
                    disabled={saving}
                  />
                </div>

                <div className="form-field">
                  <label htmlFor="tpl-status" className="form-label">Status</label>
                  <select
                    id="tpl-status"
                    className="form-input"
                    value={form.status}
                    onChange={(e) => setForm({ ...form, status: e.target.value })}
                    disabled={saving}
                  >
                    <option value="ACTIVE">Active</option>
                    <option value="INACTIVE">Inactive</option>
                  </select>
                </div>

                <label className="checkbox-inline" style={{ alignSelf: 'end' }}>
                  <input
                    type="checkbox"
                    checked={form.required}
                    onChange={(e) => setForm({ ...form, required: e.target.checked })}
                    disabled={saving}
                  />
                  <span>Required for applicants</span>
                </label>
              </div>

              <div className="form-field">
                <label htmlFor="tpl-url" className="form-label">Official GOV.UK guidance URL</label>
                <input
                  id="tpl-url"
                  type="url"
                  className={`form-input${fieldErrors.officialGuidanceUrl ? ' form-input-error' : ''}`}
                  value={form.officialGuidanceUrl}
                  onChange={(e) => setForm({ ...form, officialGuidanceUrl: e.target.value })}
                  disabled={saving}
                />
                {fieldErrors.officialGuidanceUrl && (
                  <span className="field-error">{fieldErrors.officialGuidanceUrl}</span>
                )}
              </div>

              <div className="form-field">
                <label htmlFor="tpl-desc" className="form-label">Description</label>
                <textarea
                  id="tpl-desc"
                  rows={3}
                  className="form-input form-textarea"
                  value={form.description}
                  onChange={(e) => setForm({ ...form, description: e.target.value })}
                  disabled={saving}
                />
              </div>

              <div className="modal-footer">
                <button type="button" className="btn btn-secondary" onClick={() => setModalOpen(false)} disabled={saving}>
                  Cancel
                </button>
                <button type="submit" className="btn btn-primary" disabled={saving}>
                  {saving ? 'Saving' : 'Save Template'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        title="Delete template item"
        message={deleteTarget ? `Delete "${deleteTarget.itemTitle}"?` : ''}
        confirmLabel="Delete"
        confirmVariant="danger"
        busy={deleting}
        onConfirm={handleConfirmDelete}
        onCancel={() => setDeleteTarget(null)}
      />
    </div>
  );
}
