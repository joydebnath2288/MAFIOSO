import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { CreateApplicationModal } from '../components/CreateApplicationModal';
import { EmptyState } from '../components/EmptyState';
import {
  ArrowLeftIcon,
  BookOpenIcon,
  ExternalLinkIcon,
  MapPinIcon,
  PlusIcon,
} from '../components/Icons';
import { LoadingSpinner } from '../components/LoadingSpinner';
import { NoticeBanner } from '../components/NoticeBanner';
import { useAuth } from '../hooks/useAuth';
import { fetchPublicUniversityDetail } from '../services/directoryService';
import { formatDateOnly } from '../utils/validation';

export function UniversityDetailPage() {
  const { id } = useParams();
  const { user, isAuthenticated } = useAuth();
  const navigate = useNavigate();
  const isStudent = isAuthenticated && user && user.role === 'STUDENT';

  const [university, setUniversity] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [degreeFilter, setDegreeFilter] = useState('ALL');
  const [createOpen, setCreateOpen] = useState(false);
  const [prefillData, setPrefillData] = useState(null);

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError('');
    fetchPublicUniversityDetail(id).then((res) => {
      if (!active) return;
      if (res.ok && res.data && res.data.success && res.data.data) {
        setUniversity(res.data.data);
        document.title = `${res.data.data.name} — MAFIOSO`;
      } else {
        setError(res.error || 'University listing not found.');
      }
      setLoading(false);
    });
    return () => {
      active = false;
    };
  }, [id]);

  function handleApply(course = null) {
    if (!university) return;
    setPrefillData({
      preferredUniversity: university.name,
      preferredStudyLocation: university.city,
      preferredSubject: course ? course.courseName : '',
      preferredDegreeLevel: course ? course.degreeLevel : 'MSC',
    });
    setCreateOpen(true);
  }

  function handleApplicationCreated(created) {
    setCreateOpen(false);
    navigate(`/student/applications/${created.id}`);
  }

  const courses = (university && university.courses) || [];
  const filteredCourses =
    degreeFilter === 'ALL'
      ? courses
      : courses.filter((c) => String(c.degreeLevel).toUpperCase() === degreeFilter);

  return (
    <div className="container workspace-page">
      <div className="detail-breadcrumb">
        <Link to="/universities" className="btn btn-secondary btn-compact">
          <ArrowLeftIcon />
          <span>Back to Universities</span>
        </Link>
      </div>

      {error && <NoticeBanner type="error">{error}</NoticeBanner>}

      {loading ? (
        <LoadingSpinner label="Loading university profile" />
      ) : university ? (
        <div className="admin-overview-stack">
          <header className="workspace-header">
            <div>
              <div className="mono-label" style={{ display: 'inline-flex', alignItems: 'center', gap: '6px' }}>
                <MapPinIcon />
                <span>
                  {university.city}
                  {university.region ? `, ${university.region}` : ''} • {university.country || 'UK'}
                </span>
              </div>
              <h1 className="page-title">{university.name}</h1>
              <p className="page-subtitle">
                Official source verified on {formatDateOnly(university.lastVerifiedAt)}
              </p>
            </div>

            <div className="workspace-status-group">
              <a
                href={university.officialSourceUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="btn btn-secondary btn-compact"
              >
                <span>Official Website</span>
                <ExternalLinkIcon />
              </a>
              {isStudent && (
                <button
                  type="button"
                  className="btn btn-primary btn-compact"
                  onClick={() => handleApply(null)}
                >
                  <PlusIcon />
                  <span>Start Application</span>
                </button>
              )}
            </div>
          </header>

          <div className="workspace-grid">
            <section className="section-card">
              <h2 className="health-card-title">Institutional Overview</h2>
              <p style={{ margin: 0, fontSize: '14px', color: 'var(--text-secondary)', lineHeight: 1.6 }}>
                {university.overview || 'No summary overview provided. Refer to the official university website for full details.'}
              </p>
            </section>

            <section className="section-card">
              <h2 className="health-card-title">Admissions & Tuition Summary</h2>
              <dl className="metric-list">
                <div className="metric-row">
                  <dt>Tuition Range (GBP)</dt>
                  <dd className="mono-val">{university.tuitionRangeGbp || 'See course breakdown'}</dd>
                </div>
                <div className="metric-row">
                  <dt>Active Courses Listed</dt>
                  <dd className="mono-val">{courses.length}</dd>
                </div>
                <div className="metric-row">
                  <dt>Last Verified</dt>
                  <dd className="mono-val">{formatDateOnly(university.lastVerifiedAt)}</dd>
                </div>
              </dl>
              {university.entryRequirementsSummary && (
                <p style={{ margin: '12px 0 0', fontSize: '13px', color: 'var(--text-secondary)', lineHeight: 1.55 }}>
                  {university.entryRequirementsSummary}
                </p>
              )}
            </section>
          </div>

          <section className="section-card">
            <div className="section-card-header">
              <div>
                <h2 className="health-card-title">Published BSc & MSc Courses</h2>
                <div className="health-card-endpoint">
                  Active programmes verified for {university.name}
                </div>
              </div>
              <select
                aria-label="Filter courses by degree level"
                className="form-input filter-select"
                style={{ width: '200px' }}
                value={degreeFilter}
                onChange={(e) => setDegreeFilter(e.target.value)}
              >
                <option value="ALL">All levels ({courses.length})</option>
                <option value="BSC">BSc (Undergraduate)</option>
                <option value="MSC">MSc (Postgraduate)</option>
              </select>
            </div>

            {filteredCourses.length === 0 ? (
              <EmptyState
                icon={BookOpenIcon}
                title="No courses listed yet"
                description="No active courses matching this filter are currently published for this university."
              />
            ) : (
              <div className="directory-cards-grid">
                {filteredCourses.map((course) => (
                  <article key={course.id} className="directory-card">
                    <div className="directory-card-head">
                      <div>
                        <h3 className="directory-card-title">{course.courseName}</h3>
                        <div className="directory-card-sub">{course.subjectArea}</div>
                      </div>
                      <span className="mono-badge">{course.degreeLevel}</span>
                    </div>

                    <div className="directory-card-meta-grid">
                      <div className="directory-meta-item">
                        <span className="directory-meta-label">Duration</span>
                        <span className="directory-meta-value">{course.duration}</span>
                      </div>
                      <div className="directory-meta-item">
                        <span className="directory-meta-label">Intakes</span>
                        <span className="directory-meta-value">{course.intakeMonths}</span>
                      </div>
                      <div className="directory-meta-item">
                        <span className="directory-meta-label">Tuition Fee</span>
                        <span className="directory-meta-value">
                          {course.tuitionFeeGbp != null
                            ? `£${Number(course.tuitionFeeGbp).toLocaleString('en-GB')}`
                            : 'See official source'}
                        </span>
                      </div>
                      <div className="directory-meta-item">
                        <span className="directory-meta-label">IELTS Requirement</span>
                        <span className="directory-meta-value">{course.ieltsRequirement || 'See official source'}</span>
                      </div>
                    </div>

                    {course.academicRequirement && (
                      <p style={{ margin: 0, fontSize: '13px', color: 'var(--text-secondary)', lineHeight: 1.5 }}>
                        {course.academicRequirement}
                      </p>
                    )}

                    <div className="directory-card-foot">
                      <a
                        href={course.officialSourceUrl}
                        target="_blank"
                        rel="noopener noreferrer"
                        className="official-source-link"
                      >
                        <span>Official course page</span>
                        <ExternalLinkIcon />
                      </a>
                      {isStudent && (
                        <button
                          type="button"
                          className="btn btn-primary btn-compact"
                          onClick={() => handleApply(course)}
                        >
                          <PlusIcon />
                          <span>Apply for course</span>
                        </button>
                      )}
                    </div>
                  </article>
                ))}
              </div>
            )}
          </section>
        </div>
      ) : null}

      <CreateApplicationModal
        open={createOpen}
        onClose={() => setCreateOpen(false)}
        onCreated={handleApplicationCreated}
        defaultPreferences={prefillData}
      />
    </div>
  );
}
