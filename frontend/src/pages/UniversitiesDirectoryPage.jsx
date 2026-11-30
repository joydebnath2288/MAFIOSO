import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { CreateApplicationModal } from '../components/CreateApplicationModal';
import { EmptyState } from '../components/EmptyState';
import {
  ArrowRightIcon,
  BookOpenIcon,
  BuildingIcon,
  ExternalLinkIcon,
  MapPinIcon,
  PlusIcon,
  SearchIcon,
} from '../components/Icons';
import { LoadingSpinner } from '../components/LoadingSpinner';
import { NoticeBanner } from '../components/NoticeBanner';
import { Pagination } from '../components/Pagination';
import { useAuth } from '../hooks/useAuth';
import {
  fetchPublicCourses,
  fetchPublicDirectoryFilters,
  fetchPublicUniversities,
} from '../services/directoryService';
import { formatDateOnly } from '../utils/validation';

const PAGE_SIZE = 10;

export function UniversitiesDirectoryPage() {
  const { user, isAuthenticated } = useAuth();
  const navigate = useNavigate();
  const isStudent = isAuthenticated && user && user.role === 'STUDENT';

  const [activeTab, setActiveTab] = useState('universities');
  const [searchInput, setSearchInput] = useState('');
  const [appliedSearch, setAppliedSearch] = useState('');
  const [city, setCity] = useState('ALL');
  const [degreeLevel, setDegreeLevel] = useState('ALL');
  const [subject, setSubject] = useState('ALL');
  const [page, setPage] = useState(1);

  const [filtersMeta, setFiltersMeta] = useState({ cities: [], subjects: [], universities: [] });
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

  const [createOpen, setCreateOpen] = useState(false);
  const [prefillData, setPrefillData] = useState(null);

  useEffect(() => {
    document.title = 'UK Universities & Courses — MAFIOSO';
    fetchPublicDirectoryFilters().then((res) => {
      if (res.ok && res.data && res.data.success && res.data.data) {
        setFiltersMeta(res.data.data);
      }
    });
  }, []);

  const loadDirectory = useCallback(async () => {
    setLoading(true);
    setError('');
    const res =
      activeTab === 'universities'
        ? await fetchPublicUniversities({
            search: appliedSearch,
            city,
            degreeLevel,
            page,
            size: PAGE_SIZE,
          })
        : await fetchPublicCourses({
            search: appliedSearch,
            degreeLevel,
            subject,
            page,
            size: PAGE_SIZE,
          });

    if (res.ok && res.data && res.data.success && res.data.data) {
      setPagedData(res.data.data);
    } else {
      setError(res.error || 'Unable to load UK directory');
    }
    setLoading(false);
  }, [activeTab, appliedSearch, city, degreeLevel, subject, page]);

  useEffect(() => {
    loadDirectory();
  }, [loadDirectory]);

  function handleSearchSubmit(e) {
    e.preventDefault();
    setPage(1);
    setAppliedSearch(searchInput.trim());
  }

  function handleTabChange(nextTab) {
    setActiveTab(nextTab);
    setPage(1);
    setCity('ALL');
    setSubject('ALL');
  }

  function handleStartApplicationFromUniversity(university) {
    setPrefillData({
      preferredUniversity: university.name,
      preferredStudyLocation: university.city,
      preferredDegreeLevel: degreeLevel !== 'ALL' ? degreeLevel : 'MSC',
    });
    setCreateOpen(true);
  }

  function handleStartApplicationFromCourse(course) {
    setPrefillData({
      preferredUniversity: course.universityName,
      preferredStudyLocation: course.universityCity,
      preferredSubject: course.courseName,
      preferredDegreeLevel: course.degreeLevel,
    });
    setCreateOpen(true);
  }

  function handleApplicationCreated(created) {
    setCreateOpen(false);
    navigate(`/student/applications/${created.id}`);
  }

  return (
    <div className="content-section" style={{ paddingTop: '48px' }}>
      <div className="container" style={{ display: 'flex', flexDirection: 'column', gap: '24px' }}>
        <header className="section-lead" style={{ marginBottom: 0 }}>
          <div className="section-kicker">
            <span className="badge-gold">UK Study Directory</span>
          </div>
          <h1 className="section-heading">UK Universities & Courses</h1>
          <p className="section-description">
            Browse verified UK university profiles and BSc / MSc courses curated by MAFIOSO advisors.
            Each listing links directly to the institution&apos;s official source page.
          </p>
        </header>

        <div className="dashboard-tabs" role="tablist" aria-label="Directory views">
          <button
            type="button"
            role="tab"
            aria-selected={activeTab === 'universities'}
            className={`dashboard-tab${activeTab === 'universities' ? ' dashboard-tab-active' : ''}`}
            onClick={() => handleTabChange('universities')}
          >
            Universities
          </button>
          <button
            type="button"
            role="tab"
            aria-selected={activeTab === 'courses'}
            className={`dashboard-tab${activeTab === 'courses' ? ' dashboard-tab-active' : ''}`}
            onClick={() => handleTabChange('courses')}
          >
            Courses (BSc / MSc)
          </button>
        </div>

        <form className="directory-filter-bar" onSubmit={handleSearchSubmit}>
          <div className="directory-filter-field directory-filter-search">
            <label htmlFor="dir-search" className="form-label">Search</label>
            <div style={{ display: 'flex', gap: '8px' }}>
              <input
                id="dir-search"
                type="text"
                className="form-input"
                placeholder={activeTab === 'universities' ? 'Search universities or cities' : 'Search courses or subjects'}
                value={searchInput}
                onChange={(e) => setSearchInput(e.target.value)}
              />
              <button type="submit" className="btn btn-secondary btn-compact" style={{ height: '42px' }}>
                <SearchIcon />
                <span>Search</span>
              </button>
            </div>
          </div>

          <div className="directory-filter-field">
            <label htmlFor="dir-degree" className="form-label">Degree level</label>
            <select
              id="dir-degree"
              className="form-input"
              value={degreeLevel}
              onChange={(e) => {
                setPage(1);
                setDegreeLevel(e.target.value);
              }}
            >
              <option value="ALL">All degrees</option>
              <option value="BSC">BSc (Undergraduate)</option>
              <option value="MSC">MSc (Postgraduate)</option>
            </select>
          </div>

          {activeTab === 'universities' ? (
            <div className="directory-filter-field">
              <label htmlFor="dir-city" className="form-label">City</label>
              <select
                id="dir-city"
                className="form-input"
                value={city}
                onChange={(e) => {
                  setPage(1);
                  setCity(e.target.value);
                }}
              >
                <option value="ALL">All UK cities</option>
                {(filtersMeta.cities || []).map((c) => (
                  <option key={c} value={c}>
                    {c}
                  </option>
                ))}
              </select>
            </div>
          ) : (
            <div className="directory-filter-field">
              <label htmlFor="dir-subject" className="form-label">Subject area</label>
              <select
                id="dir-subject"
                className="form-input"
                value={subject}
                onChange={(e) => {
                  setPage(1);
                  setSubject(e.target.value);
                }}
              >
                <option value="ALL">All subjects</option>
                {(filtersMeta.subjects || []).map((s) => (
                  <option key={s} value={s}>
                    {s}
                  </option>
                ))}
              </select>
            </div>
          )}
        </form>

        {error && <NoticeBanner type="error">{error}</NoticeBanner>}

        {loading ? (
          <LoadingSpinner label="Loading UK directory" />
        ) : pagedData.items.length === 0 ? (
          <EmptyState
            icon={activeTab === 'universities' ? BuildingIcon : BookOpenIcon}
            title={
              activeTab === 'universities'
                ? 'No published universities match your filters'
                : 'No published courses match your filters'
            }
            description="Directory entries are published and verified by MAFIOSO administrators. Adjust your filters or check back once listings are published."
          />
        ) : activeTab === 'universities' ? (
          <>
            <div className="directory-cards-grid">
              {pagedData.items.map((uni) => (
                <article key={uni.id} className="directory-card">
                  <div className="directory-card-head">
                    <div>
                      <h2 className="directory-card-title">{uni.name}</h2>
                      <div className="directory-card-sub">
                        <MapPinIcon />
                        <span>
                          {uni.city}
                          {uni.region ? `, ${uni.region}` : ''} • {uni.country || 'UK'}
                        </span>
                      </div>
                    </div>
                    <span className="mono-badge" style={{ fontVariantNumeric: 'tabular-nums' }}>
                      {uni.activeCourseCount} {uni.activeCourseCount === 1 ? 'Course' : 'Courses'}
                    </span>
                  </div>

                  {uni.overview && (
                    <p style={{ margin: 0, fontSize: '14px', color: 'var(--text-secondary)', lineHeight: 1.55 }}>
                      {uni.overview}
                    </p>
                  )}

                  <div className="directory-card-meta-grid">
                    <div className="directory-meta-item">
                      <span className="directory-meta-label">Tuition range</span>
                      <span className="directory-meta-value">{uni.tuitionRangeGbp || 'See official page'}</span>
                    </div>
                    <div className="directory-meta-item">
                      <span className="directory-meta-label">Last verified</span>
                      <span className="directory-meta-value">{formatDateOnly(uni.lastVerifiedAt)}</span>
                    </div>
                  </div>

                  <div className="directory-card-foot">
                    <a
                      href={uni.officialSourceUrl}
                      target="_blank"
                      rel="noopener noreferrer"
                      className="official-source-link"
                    >
                      <span>Official website</span>
                      <ExternalLinkIcon />
                    </a>

                    <div style={{ display: 'flex', gap: '8px', flexWrap: 'wrap' }}>
                      {isStudent && (
                        <button
                          type="button"
                          className="btn btn-secondary btn-compact"
                          onClick={() => handleStartApplicationFromUniversity(uni)}
                        >
                          <PlusIcon />
                          <span>Apply</span>
                        </button>
                      )}
                      <Link to={`/universities/${uni.id}`} className="btn btn-primary btn-compact">
                        <span>View courses</span>
                        <ArrowRightIcon />
                      </Link>
                    </div>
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
          </>
        ) : (
          <>
            <div className="directory-cards-grid">
              {pagedData.items.map((course) => (
                <article key={course.id} className="directory-card">
                  <div className="directory-card-head">
                    <div>
                      <h2 className="directory-card-title">{course.courseName}</h2>
                      <div className="directory-card-sub">
                        <Link to={`/universities/${course.universityId}`} className="text-link">
                          {course.universityName}
                        </Link>
                        <span>•</span>
                        <span>{course.universityCity}</span>
                      </div>
                    </div>
                    <span className="mono-badge">{course.degreeLevel}</span>
                  </div>

                  <div className="directory-card-meta-grid">
                    <div className="directory-meta-item">
                      <span className="directory-meta-label">Subject area</span>
                      <span className="directory-meta-value">{course.subjectArea}</span>
                    </div>
                    <div className="directory-meta-item">
                      <span className="directory-meta-label">Duration & intakes</span>
                      <span className="directory-meta-value">
                        {course.duration} • {course.intakeMonths}
                      </span>
                    </div>
                    <div className="directory-meta-item">
                      <span className="directory-meta-label">Tuition fee</span>
                      <span className="directory-meta-value">
                        {course.tuitionFeeGbp != null
                          ? `£${Number(course.tuitionFeeGbp).toLocaleString('en-GB')}`
                          : 'See official source'}
                      </span>
                    </div>
                    <div className="directory-meta-item">
                      <span className="directory-meta-label">IELTS requirement</span>
                      <span className="directory-meta-value">{course.ieltsRequirement || 'See official source'}</span>
                    </div>
                  </div>

                  <div className="directory-card-foot">
                    <span className="verified-stamp">Verified {formatDateOnly(course.lastVerifiedAt)}</span>
                    <div style={{ display: 'flex', gap: '10px', alignItems: 'center', flexWrap: 'wrap' }}>
                      <a
                        href={course.officialSourceUrl}
                        target="_blank"
                        rel="noopener noreferrer"
                        className="official-source-link"
                      >
                        <span>Course page</span>
                        <ExternalLinkIcon />
                      </a>
                      {isStudent && (
                        <button
                          type="button"
                          className="btn btn-primary btn-compact"
                          onClick={() => handleStartApplicationFromCourse(course)}
                        >
                          <PlusIcon />
                          <span>Start application</span>
                        </button>
                      )}
                    </div>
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
          </>
        )}
      </div>

      <CreateApplicationModal
        open={createOpen}
        onClose={() => setCreateOpen(false)}
        onCreated={handleApplicationCreated}
        defaultPreferences={prefillData}
      />
    </div>
  );
}
