import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { DashboardHeader } from '../components/DashboardHeader';
import { DashboardSidebar } from '../components/DashboardSidebar';
import { EmptyState } from '../components/EmptyState';
import {
  AwardIcon,
  BuildingIcon,
  CalendarIcon,
  CreditCardIcon,
  FileTextIcon,
  FolderIcon,
  GraduationCapIcon,
  HomeIcon,
  MessageSquareIcon,
  PassportIcon,
  UserIcon,
} from '../components/Icons';
import { LoadingSpinner } from '../components/LoadingSpinner';
import { NoticeBanner } from '../components/NoticeBanner';
import { VisaChecklistPanel } from '../components/VisaChecklistPanel';
import { useChat } from '../hooks/useChat';
import { fetchStudentApplications } from '../services/studentService';

export function StudentVisaChecklistPage() {
  const { totalUnreadCount } = useChat();
  const [applications, setApplications] = useState([]);
  const [selectedAppId, setSelectedAppId] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    document.title = 'UK Visa Checklist — MAFIOSO';
    fetchStudentApplications({ page: 1, pageSize: 50 }).then((res) => {
      if (res.ok && res.data && res.data.success && res.data.data) {
        const items = res.data.data.items || [];
        setApplications(items);
        if (items.length > 0) {
          setSelectedAppId(String(items[0].id));
        }
      } else {
        setError(res.error || 'Unable to load your applications.');
      }
      setLoading(false);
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

  const selectedApp = applications.find((a) => String(a.id) === selectedAppId) || null;

  return (
    <div className="dashboard-container">
      <DashboardSidebar sections={sidebarSections} />

      <main className="dashboard-main-content">
        <DashboardHeader
          kicker="Student Portal • UKVI Compliance"
          title="UK Student Visa Checklist"
          subtitle="Track required visa documents, GOV.UK guidance links, and advisor verification per application"
          actions={
            selectedApp ? (
              <Link to={`/student/applications/${selectedApp.id}`} className="btn btn-secondary btn-compact">
                Open Application Dossier
              </Link>
            ) : null
          }
        />

        {error && <NoticeBanner type="error">{error}</NoticeBanner>}

        {loading ? (
          <LoadingSpinner label="Loading study applications" />
        ) : applications.length === 0 ? (
          <EmptyState
            icon={PassportIcon}
            title="No active study applications yet"
            description="Create a UK BSc or MSc application first to initialize your application-linked UK Student Visa checklist."
            action={
              <Link to="/student/applications" className="btn btn-primary btn-compact">
                Go to My Applications
              </Link>
            }
          />
        ) : (
          <div style={{ display: 'flex', flexDirection: 'column', gap: '20px' }}>
            <section className="section-card">
              <div className="section-card-header">
                <div>
                  <h2 className="health-card-title">Select Application</h2>
                  <div className="health-card-endpoint">
                    Checklist progress is tracked independently for each study application
                  </div>
                </div>
                <select
                  aria-label="Select application for visa checklist"
                  className="form-input filter-select"
                  style={{ minWidth: '280px', maxWidth: '420px' }}
                  value={selectedAppId}
                  onChange={(e) => setSelectedAppId(e.target.value)}
                >
                  {applications.map((app) => (
                    <option key={app.id} value={String(app.id)}>
                      {app.referenceNumber} — {app.degreeLevel} {app.preferredSubject} ({app.preferredUniversity})
                    </option>
                  ))}
                </select>
              </div>
            </section>

            {selectedAppId && <VisaChecklistPanel applicationId={selectedAppId} role="STUDENT" />}
          </div>
        )}
      </main>
    </div>
  );
}
