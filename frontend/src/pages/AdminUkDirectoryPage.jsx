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
  createAdminCourse,
  createAdminUniversity,
  deleteAdminCourse,
  deleteAdminUniversity,
  fetchAdminCourses,
  fetchAdminUniversities,
  updateAdminCourse,
  updateAdminUniversity,
} from '../services/adminService';
import { formatDateOnly } from '../utils/validation';

const PAGE_SIZE = 10;

const EMPTY_UNIVERSITY = {
  name: '',
  city: '',
  region: '',
  country: 'UK',
  officialSourceUrl: '',
  overview: '',
  entryRequirementsSummary: '',
  tuitionRangeGbp: '',
  status: 'ACTIVE',
};

const EMPTY_COURSE = {
  universityId: '',
  courseName: '',
  degreeLevel: 'MSC',
  subjectArea: '',
  duration: '1 Year',
  intakeMonths: 'September',
  tuitionFeeGbp: '',
  ieltsRequirement: '',
  academicRequirement: '',
  officialSourceUrl: '',
  status: 'ACTIVE',
};

export function AdminUkDirectoryPage() {
  const [activeTab, setActiveTab] = useState('universities');
  const [searchInput, setSearchInput] = useState('');
  const [appliedSearch, setAppliedSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [page, setPage] = useState(1);

  const [allUniversities, setAllUniversities] = useState([]);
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
  const [uniForm, setUniForm] = useState(EMPTY_UNIVERSITY);
  const [courseForm, setCourseForm] = useState(EMPTY_COURSE);
  const [fieldErrors, setFieldErrors] = useState({});
  const [saving, setSaving] = useState(false);

  const [deleteTarget, setDeleteTarget] = useState(null);
  const [deleting, setDeleting] = useState(false);

  const loadUniversityOptions = useCallback(async () => {
    const res = await fetchAdminUniversities({ page: 1, size: 50 });
    if (res.ok && res.data && res.data.success && res.data.data) {
      setAllUniversities(res.data.data.items || []);
    }
  }, []);

  const loadData = useCallback(async () => {
    setLoading(true);
    setError('');
    const res =
      activeTab === 'universities'
        ? await fetchAdminUniversities({ search: appliedSearch, status: statusFilter, page, size: PAGE_SIZE })
        : await fetchAdminCourses({ search: appliedSearch, status: statusFilter, page, size: PAGE_SIZE });

    if (res.ok && res.data && res.data.success && res.data.data) {
      setPagedData(res.data.data);
    } else {
      setError(res.error || 'Unable to load directory records.');
    }
    setLoading(false);
  }, [activeTab, appliedSearch, statusFilter, page]);

  useEffect(() => {
    document.title = 'UK Universities & Courses — MAFIOSO Admin';
    loadUniversityOptions();
  }, [loadUniversityOptions]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  function openCreateModal() {
    setEditingId(null);
    setFieldErrors({});
    setError('');
    if (activeTab === 'universities') {
      setUniForm(EMPTY_UNIVERSITY);
    } else {
      setCourseForm({
        ...EMPTY_COURSE,
        universityId: allUniversities[0] ? String(allUniversities[0].id) : '',
      });
    }
    setModalOpen(true);
  }

  function openEditModal(row) {
    setEditingId(row.id);
    setFieldErrors({});
    setError('');
    if (activeTab === 'universities') {
      setUniForm({
        name: row.name || '',
        city: row.city || '',
        region: row.region || '',
        country: row.country || 'UK',
        officialSourceUrl: row.officialSourceUrl || '',
        overview: row.overview || '',
        entryRequirementsSummary: row.entryRequirementsSummary || '',
        tuitionRangeGbp: row.tuitionRangeGbp || '',
        status: row.status || 'ACTIVE',
      });
    } else {
      setCourseForm({
        universityId: row.universityId ? String(row.universityId) : '',
        courseName: row.courseName || '',
        degreeLevel: row.degreeLevel || 'MSC',
        subjectArea: row.subjectArea || '',
        duration: row.duration || '',
        intakeMonths: row.intakeMonths || '',
        tuitionFeeGbp: row.tuitionFeeGbp != null ? String(row.tuitionFeeGbp) : '',
        ieltsRequirement: row.ieltsRequirement || '',
        academicRequirement: row.academicRequirement || '',
        officialSourceUrl: row.officialSourceUrl || '',
        status: row.status || 'ACTIVE',
      });
    }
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
      let res;
      if (activeTab === 'universities') {
        res = editingId
          ? await updateAdminUniversity(editingId, uniForm)
          : await createAdminUniversity(uniForm);
      } else {
        const payload = {
          ...courseForm,
          universityId: courseForm.universityId ? Number(courseForm.universityId) : null,
        };
        res = editingId
          ? await updateAdminCourse(editingId, payload)
          : await createAdminCourse(payload);
      }

      if (res.ok && res.data && res.data.success) {
        setModalOpen(false);
        setFeedback(
          activeTab === 'universities'
            ? editingId
              ? 'University updated.'
              : 'University created.'
            : editingId
            ? 'Course updated.'
            : 'Course created.'
        );
        await Promise.all([loadData(), loadUniversityOptions()]);
      } else {
        setFieldErrors(res.fieldErrors || {});
        setError(res.error || 'Unable to save record.');
      }
    } finally {
      setSaving(false);
    }
  }

  async function handleConfirmDelete() {
    if (!deleteTarget || deleting) return;
    setDeleting(true);
    setError('');
    setFeedback('');
    try {
      const res =
        activeTab === 'universities'
          ? await deleteAdminUniversity(deleteTarget.id)
          : await deleteAdminCourse(deleteTarget.id);
      if (res.ok && res.data && res.data.success) {
        setDeleteTarget(null);
        setFeedback('Record deleted.');
        await Promise.all([loadData(), loadUniversityOptions()]);
      } else {
        setDeleteTarget(null);
        setError(res.error || 'Unable to delete record.');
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

  const universityColumns = [
    {
      key: 'name',
      header: 'University',
      render: (row) => (
        <div>
          <div className="table-primary-text">{row.name}</div>
          <div style={{ fontSize: '12px', color: 'var(--text-muted)' }}>
            {row.city}{row.region ? `, ${row.region}` : ''} • {row.country}
          </div>
        </div>
      ),
    },
    {
      key: 'activeCourseCount',
      header: 'Courses',
      render: (row) => <span className="mono-val">{row.activeCourseCount} active / {row.totalCourseCount}</span>,
    },
    {
      key: 'tuitionRangeGbp',
      header: 'Tuition Range',
      render: (row) => <span>{row.tuitionRangeGbp || '—'}</span>,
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
          <button type="button" className="btn btn-secondary btn-compact" onClick={() => openEditModal(row)}>
            Edit
          </button>
          <button type="button" className="btn btn-danger btn-compact" onClick={() => setDeleteTarget(row)}>
            Delete
          </button>
        </div>
      ),
    },
  ];

  const courseColumns = [
    {
      key: 'courseName',
      header: 'Course',
      render: (row) => (
        <div>
          <div className="table-primary-text">{row.courseName}</div>
          <div style={{ fontSize: '12px', color: 'var(--text-muted)' }}>
            {row.universityName} • {row.subjectArea}
          </div>
        </div>
      ),
    },
    {
      key: 'degreeLevel',
      header: 'Degree',
      render: (row) => <span className="mono-badge">{row.degreeLevel}</span>,
    },
    {
      key: 'tuitionFeeGbp',
      header: 'Fee (GBP)',
      render: (row) => (
        <span className="mono-val">
          {row.tuitionFeeGbp != null ? `£${Number(row.tuitionFeeGbp).toLocaleString('en-GB')}` : '—'}
        </span>
      ),
    },
    {
      key: 'intakeMonths',
      header: 'Intakes',
      render: (row) => <span>{row.intakeMonths}</span>,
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
          <button type="button" className="btn btn-secondary btn-compact" onClick={() => openEditModal(row)}>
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
          kicker="Admin Portal • UK Directory"
          title="UK Universities & Courses"
          subtitle="Manage official UK university profiles and BSc / MSc course listings stored in MySQL"
          actions={
            <button type="button" className="btn btn-primary btn-compact" onClick={openCreateModal}>
              <PlusIcon />
              <span>{activeTab === 'universities' ? 'Add University' : 'Add Course'}</span>
            </button>
          }
        />

        {feedback && <NoticeBanner type="success">{feedback}</NoticeBanner>}
        {error && !modalOpen && <NoticeBanner type="error">{error}</NoticeBanner>}

        <div className="dashboard-tabs" role="tablist">
          <button
            type="button"
            role="tab"
            aria-selected={activeTab === 'universities'}
            className={`dashboard-tab${activeTab === 'universities' ? ' dashboard-tab-active' : ''}`}
            onClick={() => {
              setActiveTab('universities');
              setPage(1);
            }}
          >
            Universities
          </button>
          <button
            type="button"
            role="tab"
            aria-selected={activeTab === 'courses'}
            className={`dashboard-tab${activeTab === 'courses' ? ' dashboard-tab-active' : ''}`}
            onClick={() => {
              setActiveTab('courses');
              setPage(1);
            }}
          >
            Courses
          </button>
        </div>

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
                style={{ maxWidth: '300px' }}
                placeholder={activeTab === 'universities' ? 'Search universities' : 'Search courses'}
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
            columns={activeTab === 'universities' ? universityColumns : courseColumns}
            rows={pagedData.items}
            loading={loading}
            error={error && !modalOpen ? error : ''}
            onRetry={loadData}
            emptyTitle={activeTab === 'universities' ? 'No universities added yet' : 'No courses added yet'}
            emptyMessage="Use the Add button above to publish verified UK university or course records."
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
                <div className="mono-label">Admin Catalog</div>
                <h2 className="modal-title">
                  {activeTab === 'universities'
                    ? editingId
                      ? 'Edit UK University'
                      : 'Add UK University'
                    : editingId
                    ? 'Edit UK Course'
                    : 'Add UK Course'}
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

            {activeTab === 'universities' ? (
              <form className="auth-form" onSubmit={handleSave} noValidate>
                <div className="form-grid-2">
                  <div className="form-field">
                    <label htmlFor="uni-name" className="form-label">University name</label>
                    <input
                      id="uni-name"
                      type="text"
                      className={`form-input${fieldErrors.name ? ' form-input-error' : ''}`}
                      value={uniForm.name}
                      onChange={(e) => setUniForm({ ...uniForm, name: e.target.value })}
                      disabled={saving}
                    />
                    {fieldErrors.name && <span className="field-error">{fieldErrors.name}</span>}
                  </div>

                  <div className="form-field">
                    <label htmlFor="uni-city" className="form-label">City</label>
                    <input
                      id="uni-city"
                      type="text"
                      className={`form-input${fieldErrors.city ? ' form-input-error' : ''}`}
                      value={uniForm.city}
                      onChange={(e) => setUniForm({ ...uniForm, city: e.target.value })}
                      disabled={saving}
                    />
                    {fieldErrors.city && <span className="field-error">{fieldErrors.city}</span>}
                  </div>
                </div>

                <div className="form-grid-3">
                  <div className="form-field">
                    <label htmlFor="uni-region" className="form-label">Region</label>
                    <input
                      id="uni-region"
                      type="text"
                      className="form-input"
                      placeholder="England / Scotland"
                      value={uniForm.region}
                      onChange={(e) => setUniForm({ ...uniForm, region: e.target.value })}
                      disabled={saving}
                    />
                  </div>
                  <div className="form-field">
                    <label htmlFor="uni-tuition" className="form-label">Tuition range (GBP)</label>
                    <input
                      id="uni-tuition"
                      type="text"
                      className="form-input"
                      placeholder="£18,000 - £32,000 / year"
                      value={uniForm.tuitionRangeGbp}
                      onChange={(e) => setUniForm({ ...uniForm, tuitionRangeGbp: e.target.value })}
                      disabled={saving}
                    />
                  </div>
                  <div className="form-field">
                    <label htmlFor="uni-status" className="form-label">Status</label>
                    <select
                      id="uni-status"
                      className="form-input"
                      value={uniForm.status}
                      onChange={(e) => setUniForm({ ...uniForm, status: e.target.value })}
                      disabled={saving}
                    >
                      <option value="ACTIVE">Active</option>
                      <option value="INACTIVE">Inactive</option>
                    </select>
                  </div>
                </div>

                <div className="form-field">
                  <label htmlFor="uni-url" className="form-label">Official source URL</label>
                  <input
                    id="uni-url"
                    type="url"
                    className={`form-input${fieldErrors.officialSourceUrl ? ' form-input-error' : ''}`}
                    placeholder="https://www.manchester.ac.uk"
                    value={uniForm.officialSourceUrl}
                    onChange={(e) => setUniForm({ ...uniForm, officialSourceUrl: e.target.value })}
                    disabled={saving}
                  />
                  {fieldErrors.officialSourceUrl && (
                    <span className="field-error">{fieldErrors.officialSourceUrl}</span>
                  )}
                </div>

                <div className="form-field">
                  <label htmlFor="uni-overview" className="form-label">Overview</label>
                  <textarea
                    id="uni-overview"
                    rows={3}
                    className="form-input form-textarea"
                    value={uniForm.overview}
                    onChange={(e) => setUniForm({ ...uniForm, overview: e.target.value })}
                    disabled={saving}
                  />
                </div>

                <div className="form-field">
                  <label htmlFor="uni-req" className="form-label">Entry requirements summary</label>
                  <textarea
                    id="uni-req"
                    rows={2}
                    className="form-input form-textarea"
                    value={uniForm.entryRequirementsSummary}
                    onChange={(e) =>
                      setUniForm({ ...uniForm, entryRequirementsSummary: e.target.value })
                    }
                    disabled={saving}
                  />
                </div>

                <div className="modal-footer">
                  <button type="button" className="btn btn-secondary" onClick={() => setModalOpen(false)} disabled={saving}>
                    Cancel
                  </button>
                  <button type="submit" className="btn btn-primary" disabled={saving}>
                    {saving ? 'Saving' : 'Save University'}
                  </button>
                </div>
              </form>
            ) : (
              <form className="auth-form" onSubmit={handleSave} noValidate>
                <div className="form-grid-2">
                  <div className="form-field">
                    <label htmlFor="course-uni" className="form-label">University</label>
                    <select
                      id="course-uni"
                      className={`form-input${fieldErrors.universityId ? ' form-input-error' : ''}`}
                      value={courseForm.universityId}
                      onChange={(e) => setCourseForm({ ...courseForm, universityId: e.target.value })}
                      disabled={saving}
                    >
                      <option value="">Select university</option>
                      {allUniversities.map((u) => (
                        <option key={u.id} value={String(u.id)}>
                          {u.name}
                        </option>
                      ))}
                    </select>
                    {fieldErrors.universityId && <span className="field-error">{fieldErrors.universityId}</span>}
                  </div>

                  <div className="form-field">
                    <label htmlFor="course-degree" className="form-label">Degree level</label>
                    <select
                      id="course-degree"
                      className="form-input"
                      value={courseForm.degreeLevel}
                      onChange={(e) => setCourseForm({ ...courseForm, degreeLevel: e.target.value })}
                      disabled={saving}
                    >
                      <option value="BSC">BSc (Undergraduate)</option>
                      <option value="MSC">MSc (Postgraduate)</option>
                    </select>
                  </div>
                </div>

                <div className="form-grid-2">
                  <div className="form-field">
                    <label htmlFor="course-name" className="form-label">Course name</label>
                    <input
                      id="course-name"
                      type="text"
                      className={`form-input${fieldErrors.courseName ? ' form-input-error' : ''}`}
                      value={courseForm.courseName}
                      onChange={(e) => setCourseForm({ ...courseForm, courseName: e.target.value })}
                      disabled={saving}
                    />
                    {fieldErrors.courseName && <span className="field-error">{fieldErrors.courseName}</span>}
                  </div>

                  <div className="form-field">
                    <label htmlFor="course-subject" className="form-label">Subject area</label>
                    <input
                      id="course-subject"
                      type="text"
                      className={`form-input${fieldErrors.subjectArea ? ' form-input-error' : ''}`}
                      value={courseForm.subjectArea}
                      onChange={(e) => setCourseForm({ ...courseForm, subjectArea: e.target.value })}
                      disabled={saving}
                    />
                    {fieldErrors.subjectArea && <span className="field-error">{fieldErrors.subjectArea}</span>}
                  </div>
                </div>

                <div className="form-grid-3">
                  <div className="form-field">
                    <label htmlFor="course-duration" className="form-label">Duration</label>
                    <input
                      id="course-duration"
                      type="text"
                      className={`form-input${fieldErrors.duration ? ' form-input-error' : ''}`}
                      value={courseForm.duration}
                      onChange={(e) => setCourseForm({ ...courseForm, duration: e.target.value })}
                      disabled={saving}
                    />
                  </div>
                  <div className="form-field">
                    <label htmlFor="course-intakes" className="form-label">Intake months</label>
                    <input
                      id="course-intakes"
                      type="text"
                      className={`form-input${fieldErrors.intakeMonths ? ' form-input-error' : ''}`}
                      value={courseForm.intakeMonths}
                      onChange={(e) => setCourseForm({ ...courseForm, intakeMonths: e.target.value })}
                      disabled={saving}
                    />
                  </div>
                  <div className="form-field">
                    <label htmlFor="course-fee" className="form-label">Tuition fee (GBP)</label>
                    <input
                      id="course-fee"
                      type="text"
                      className={`form-input${fieldErrors.tuitionFeeGbp ? ' form-input-error' : ''}`}
                      placeholder="28500"
                      value={courseForm.tuitionFeeGbp}
                      onChange={(e) => setCourseForm({ ...courseForm, tuitionFeeGbp: e.target.value })}
                      disabled={saving}
                    />
                    {fieldErrors.tuitionFeeGbp && <span className="field-error">{fieldErrors.tuitionFeeGbp}</span>}
                  </div>
                </div>

                <div className="form-grid-2">
                  <div className="form-field">
                    <label htmlFor="course-ielts" className="form-label">IELTS requirement</label>
                    <input
                      id="course-ielts"
                      type="text"
                      className="form-input"
                      placeholder="6.5 overall (6.0 min)"
                      value={courseForm.ieltsRequirement}
                      onChange={(e) => setCourseForm({ ...courseForm, ieltsRequirement: e.target.value })}
                      disabled={saving}
                    />
                  </div>
                  <div className="form-field">
                    <label htmlFor="course-status" className="form-label">Status</label>
                    <select
                      id="course-status"
                      className="form-input"
                      value={courseForm.status}
                      onChange={(e) => setCourseForm({ ...courseForm, status: e.target.value })}
                      disabled={saving}
                    >
                      <option value="ACTIVE">Active</option>
                      <option value="INACTIVE">Inactive</option>
                    </select>
                  </div>
                </div>

                <div className="form-field">
                  <label htmlFor="course-url" className="form-label">Official source URL</label>
                  <input
                    id="course-url"
                    type="url"
                    className={`form-input${fieldErrors.officialSourceUrl ? ' form-input-error' : ''}`}
                    placeholder="https://www.manchester.ac.uk/study/..."
                    value={courseForm.officialSourceUrl}
                    onChange={(e) => setCourseForm({ ...courseForm, officialSourceUrl: e.target.value })}
                    disabled={saving}
                  />
                  {fieldErrors.officialSourceUrl && (
                    <span className="field-error">{fieldErrors.officialSourceUrl}</span>
                  )}
                </div>

                <div className="form-field">
                  <label htmlFor="course-acad" className="form-label">Academic requirement</label>
                  <textarea
                    id="course-acad"
                    rows={2}
                    className="form-input form-textarea"
                    value={courseForm.academicRequirement}
                    onChange={(e) => setCourseForm({ ...courseForm, academicRequirement: e.target.value })}
                    disabled={saving}
                  />
                </div>

                <div className="modal-footer">
                  <button type="button" className="btn btn-secondary" onClick={() => setModalOpen(false)} disabled={saving}>
                    Cancel
                  </button>
                  <button type="submit" className="btn btn-primary" disabled={saving}>
                    {saving ? 'Saving' : 'Save Course'}
                  </button>
                </div>
              </form>
            )}
          </div>
        </div>
      )}

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        title={activeTab === 'universities' ? 'Delete university' : 'Delete course'}
        message={
          deleteTarget
            ? `Delete "${deleteTarget.name || deleteTarget.courseName}"? This action cannot be undone.`
            : ''
        }
        confirmLabel="Delete"
        confirmVariant="danger"
        busy={deleting}
        onConfirm={handleConfirmDelete}
        onCancel={() => setDeleteTarget(null)}
      />
    </div>
  );
}
