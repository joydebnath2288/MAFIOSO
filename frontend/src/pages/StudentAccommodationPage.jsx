import { useCallback, useEffect, useState } from 'react';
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
  MapPinIcon,
  MessageSquareIcon,
  PassportIcon,
  SearchIcon,
  UserIcon,
} from '../components/Icons';
import { LoadingSpinner } from '../components/LoadingSpinner';
import { NoticeBanner } from '../components/NoticeBanner';
import { Pagination } from '../components/Pagination';
import { useChat } from '../hooks/useChat';
import {
  fetchStudentAccommodationCities,
  fetchStudentAccommodationGuides,
} from '../services/studentService';
import { formatDateOnly } from '../utils/validation';

const PAGE_SIZE = 10;

const ACCOMMODATION_TYPE_LABELS = {
  UNIVERSITY_HALLS: 'University Halls',
  PRIVATE_PBSA: 'Private Student Halls (PBSA)',
  SHARED_HOUSING: 'Shared Private Housing',
  GENERAL_GUIDE: 'General UK Housing Guide',
};

export function StudentAccommodationPage() {
  const { totalUnreadCount } = useChat();
  const [searchInput, setSearchInput] = useState('');
  const [appliedSearch, setAppliedSearch] = useState('');
  const [city, setCity] = useState('ALL');
  const [type, setType] = useState('ALL');
  const [page, setPage] = useState(1);

  const [cities, setCities] = useState([]);
  const [pagedData, setPagedData] = useState({
    items: [],
    page: 1,
    pageSize: PAGE_SIZE,
    totalItems: 0,
    totalPages: 1,
    hasNext: false,
    hasPrevious: false,
  });
  const [expandedId, setExpandedId] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    document.title = 'UK Accommodation Guidance — MAFIOSO';
    fetchStudentAccommodationCities().then((res) => {
      if (res.ok && res.data && res.data.success && res.data.data) {
        setCities(res.data.data.cities || []);
      }
    });
  }, []);

  const loadGuides = useCallback(async () => {
    setLoading(true);
    setError('');
    const res = await fetchStudentAccommodationGuides({
      search: appliedSearch,
      city,
      type,
      page,
      size: PAGE_SIZE,
    });
    if (res.ok && res.data && res.data.success && res.data.data) {
      setPagedData(res.data.data);
    } else {
      setError(res.error || 'Unable to load UK accommodation guides.');
    }
    setLoading(false);
  }, [appliedSearch, city, type, page]);

  useEffect(() => {
    loadGuides();
  }, [loadGuides]);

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

  function handleSearchSubmit(e) {
    e.preventDefault();
    setPage(1);
    setAppliedSearch(searchInput.trim());
  }

  return (
    <div className="dashboard-container">
      <DashboardSidebar sections={sidebarSections} />

      <main className="dashboard-main-content">
        <DashboardHeader
          kicker="Student Portal • Pre-Departure Housing"
          title="UK Student Accommodation Guidance"
          subtitle="Verified housing options, typical weekly budgets, and official university accommodation links"
        />

        <form className="directory-filter-bar" onSubmit={handleSearchSubmit} style={{ marginBottom: '20px' }}>
          <div className="directory-filter-field directory-filter-search">
            <label htmlFor="accom-search" className="form-label">Search</label>
            <div style={{ display: 'flex', gap: '8px' }}>
              <input
                id="accom-search"
                type="text"
                className="form-input"
                placeholder="Search housing guides or cities"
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
            <label htmlFor="accom-city" className="form-label">City / Region</label>
            <select
              id="accom-city"
              className="form-input"
              value={city}
              onChange={(e) => {
                setPage(1);
                setCity(e.target.value);
              }}
            >
              <option value="ALL">All cities & regions</option>
              {cities.map((c) => (
                <option key={c} value={c}>
                  {c}
                </option>
              ))}
            </select>
          </div>

          <div className="directory-filter-field">
            <label htmlFor="accom-type" className="form-label">Housing type</label>
            <select
              id="accom-type"
              className="form-input"
              value={type}
              onChange={(e) => {
                setPage(1);
                setType(e.target.value);
              }}
            >
              <option value="ALL">All housing types</option>
              {Object.entries(ACCOMMODATION_TYPE_LABELS).map(([key, label]) => (
                <option key={key} value={key}>
                  {label}
                </option>
              ))}
            </select>
          </div>
        </form>

        {error && <NoticeBanner type="error">{error}</NoticeBanner>}

        {loading ? (
          <LoadingSpinner label="Loading accommodation resources" />
        ) : pagedData.items.length === 0 ? (
          <EmptyState
            icon={HomeIcon}
            title="No accommodation guides published yet"
            description="Published UK student housing resources will appear here once added by an administrator."
          />
        ) : (
          <div style={{ display: 'flex', flexDirection: 'column', gap: '20px' }}>
            <div className="directory-cards-grid">
              {pagedData.items.map((guide) => {
                const isExpanded = expandedId === guide.id;
                return (
                  <article key={guide.id} className="directory-card">
                    <div className="directory-card-head">
                      <div>
                        <h2 className="directory-card-title">{guide.title}</h2>
                        <div className="directory-card-sub">
                          <MapPinIcon />
                          <span>{guide.cityOrRegion}</span>
                        </div>
                      </div>
                      <span className="mono-badge">
                        {ACCOMMODATION_TYPE_LABELS[guide.accommodationType] || guide.accommodationType}
                      </span>
                    </div>

                    <p style={{ margin: 0, fontSize: '14px', color: 'var(--text-secondary)', lineHeight: 1.55 }}>
                      {guide.summary}
                    </p>

                    <div className="directory-card-meta-grid">
                      <div className="directory-meta-item">
                        <span className="directory-meta-label">Estimated weekly cost</span>
                        <span className="directory-meta-value">
                          {guide.estimatedWeeklyCostGbp || 'Varies by room type'}
                        </span>
                      </div>
                      <div className="directory-meta-item">
                        <span className="directory-meta-label">Last verified</span>
                        <span className="directory-meta-value">{formatDateOnly(guide.lastVerifiedAt)}</span>
                      </div>
                    </div>

                    {isExpanded && (
                      <div
                        style={{
                          padding: '12px 14px',
                          borderRadius: 'var(--radius-md)',
                          backgroundColor: 'var(--bg-raised)',
                          fontSize: '13px',
                          color: 'var(--text-primary)',
                          lineHeight: 1.6,
                          whiteSpace: 'pre-line',
                        }}
                      >
                        {guide.guidanceContent}
                      </div>
                    )}

                    <div className="directory-card-foot">
                      <a
                        href={guide.officialSourceUrl}
                        target="_blank"
                        rel="noopener noreferrer"
                        className="official-source-link"
                      >
                        <span>Official resource</span>
                        <ExternalLinkIcon />
                      </a>

                      <button
                        type="button"
                        className="btn btn-secondary btn-compact"
                        onClick={() => setExpandedId(isExpanded ? null : guide.id)}
                      >
                        {isExpanded ? 'Hide guidance' : 'Read full guidance'}
                      </button>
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
      </main>
    </div>
  );
}
