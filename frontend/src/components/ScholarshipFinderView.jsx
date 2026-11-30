import { useCallback, useEffect, useState } from 'react';
import { AwardIcon, ExternalLinkIcon, SearchIcon } from './Icons';
import { LoadingSpinner } from './LoadingSpinner';
import { NoticeBanner } from './NoticeBanner';
import { EmptyState } from './EmptyState';
import { Pagination } from './Pagination';
import { fetchPublicDirectoryFilters, fetchPublicScholarships } from '../services/directoryService';
import { formatDateOnly } from '../utils/validation';

const PAGE_SIZE = 10;

export function ScholarshipFinderView({ showResetLink = false }) {
  const [searchInput, setSearchInput] = useState('');
  const [appliedSearch, setAppliedSearch] = useState('');
  const [degreeLevel, setDegreeLevel] = useState('ALL');
  const [universityId, setUniversityId] = useState('');
  const [upcomingOnly, setUpcomingOnly] = useState(false);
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

  useEffect(() => {
    fetchPublicDirectoryFilters().then((res) => {
      if (res.ok && res.data && res.data.success && res.data.data) {
        setUniversities(res.data.data.universities || []);
      }
    });
  }, []);

  const loadScholarships = useCallback(async () => {
    setLoading(true);
    setError('');
    const res = await fetchPublicScholarships({
      search: appliedSearch,
      universityId,
      degreeLevel,
      upcomingOnly,
      page,
      size: PAGE_SIZE,
    });
    if (res.ok && res.data && res.data.success && res.data.data) {
      setPagedData(res.data.data);
    } else {
      setError(res.error || 'Unable to load scholarships');
    }
    setLoading(false);
  }, [appliedSearch, universityId, degreeLevel, upcomingOnly, page]);

  useEffect(() => {
    loadScholarships();
  }, [loadScholarships]);

  function handleSearchSubmit(e) {
    e.preventDefault();
    setPage(1);
    setAppliedSearch(searchInput.trim());
  }

  function handleResetFilters() {
    setSearchInput('');
    setAppliedSearch('');
    setDegreeLevel('ALL');
    setUniversityId('');
    setUpcomingOnly(false);
    setPage(1);
  }

  const hasFilters = Boolean(appliedSearch || degreeLevel !== 'ALL' || universityId || upcomingOnly);

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: '20px' }}>
      <form className="directory-filter-bar" onSubmit={handleSearchSubmit}>
        <div className="directory-filter-field directory-filter-search">
          <label htmlFor="sch-search" className="form-label">Search</label>
          <div style={{ display: 'flex', gap: '8px' }}>
            <input
              id="sch-search"
              type="text"
              className="form-input"
              placeholder="Search scholarships or providers"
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
          <label htmlFor="sch-degree" className="form-label">Degree level</label>
          <select
            id="sch-degree"
            className="form-input"
            value={degreeLevel}
            onChange={(e) => {
              setPage(1);
              setDegreeLevel(e.target.value);
            }}
          >
            <option value="ALL">All levels</option>
            <option value="BSC">BSc (Undergraduate)</option>
            <option value="MSC">MSc (Postgraduate)</option>
            <option value="BOTH">BSc & MSc</option>
          </select>
        </div>

        <div className="directory-filter-field">
          <label htmlFor="sch-university" className="form-label">University</label>
          <select
            id="sch-university"
            className="form-input"
            value={universityId}
            onChange={(e) => {
              setPage(1);
              setUniversityId(e.target.value);
            }}
          >
            <option value="">All UK & national awards</option>
            {universities.map((u) => (
              <option key={u.id} value={String(u.id)}>
                {u.name}
              </option>
            ))}
          </select>
        </div>

        <label className="checkbox-inline" style={{ paddingBottom: '2px' }}>
          <input
            type="checkbox"
            checked={upcomingOnly}
            onChange={(e) => {
              setPage(1);
              setUpcomingOnly(e.target.checked);
            }}
          />
          <span>Upcoming deadlines only</span>
        </label>

        {(hasFilters || showResetLink) && hasFilters && (
          <button type="button" className="btn btn-secondary btn-compact" onClick={handleResetFilters}>
            Clear
          </button>
        )}
      </form>

      {error && <NoticeBanner type="error">{error}</NoticeBanner>}

      {loading ? (
        <LoadingSpinner label="Loading UK scholarships" />
      ) : pagedData.items.length === 0 ? (
        <EmptyState
          icon={AwardIcon}
          title={hasFilters ? 'No scholarships match your filters' : 'No published scholarships yet'}
          description={
            hasFilters
              ? 'Try clearing your degree, university, or deadline filter to view available awards.'
              : 'Administrators have not published active scholarship listings yet. Check back soon or ask your consultant for tailored funding options.'
          }
          action={
            hasFilters ? (
              <button type="button" className="btn btn-secondary btn-compact" onClick={handleResetFilters}>
                Reset filters
              </button>
            ) : null
          }
        />
      ) : (
        <>
          <div className="directory-cards-grid">
            {pagedData.items.map((item) => (
              <article key={item.id} className="directory-card">
                <div className="directory-card-head">
                  <div>
                    <h3 className="directory-card-title">{item.title}</h3>
                    <div className="directory-card-sub">
                      <span>{item.provider}</span>
                      {item.universityName && (
                        <>
                          <span>•</span>
                          <span>{item.universityName}</span>
                        </>
                      )}
                    </div>
                  </div>
                  <span className="mono-badge">
                    {item.degreeLevel === 'BOTH' ? 'BSc & MSc' : item.degreeLevel}
                  </span>
                </div>

                {item.eligibilitySummary && (
                  <p style={{ margin: 0, fontSize: '14px', color: 'var(--text-secondary)', lineHeight: 1.5 }}>
                    {item.eligibilitySummary}
                  </p>
                )}

                <div className="directory-card-meta-grid">
                  <div className="directory-meta-item">
                    <span className="directory-meta-label">Funding type</span>
                    <span className="directory-meta-value">{item.fundingType}</span>
                  </div>
                  <div className="directory-meta-item">
                    <span className="directory-meta-label">Award value</span>
                    <span className="directory-meta-value">{item.amountSummary}</span>
                  </div>
                  <div className="directory-meta-item">
                    <span className="directory-meta-label">Application deadline</span>
                    <span className="directory-meta-value">
                      {item.applicationDeadline ? formatDateOnly(item.applicationDeadline) : 'Rolling / See source'}
                    </span>
                  </div>
                  <div className="directory-meta-item">
                    <span className="directory-meta-label">Scope</span>
                    <span className="directory-meta-value">
                      {item.universityName ? 'University award' : 'National / External'}
                    </span>
                  </div>
                </div>

                <div className="directory-card-foot">
                  <span className="verified-stamp">
                    Verified {formatDateOnly(item.lastVerifiedAt)}
                  </span>
                  <a
                    href={item.officialSourceUrl}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="official-source-link"
                  >
                    <span>Official source</span>
                    <ExternalLinkIcon />
                  </a>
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
  );
}
