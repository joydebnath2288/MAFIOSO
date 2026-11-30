import { useEffect } from 'react';
import { Link } from 'react-router-dom';
import { DashboardHeader } from '../components/DashboardHeader';
import { DashboardSidebar } from '../components/DashboardSidebar';
import { ScholarshipFinderView } from '../components/ScholarshipFinderView';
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
import { useChat } from '../hooks/useChat';

export function StudentScholarshipsPage() {
  const { totalUnreadCount } = useChat();

  useEffect(() => {
    document.title = 'Scholarship Finder — MAFIOSO';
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

  return (
    <div className="dashboard-container">
      <DashboardSidebar sections={sidebarSections} />

      <main className="dashboard-main-content">
        <DashboardHeader
          kicker="Student Portal • UK Funding"
          title="Scholarship Finder"
          subtitle="Search verified UK university awards and national scholarships by degree level and deadline"
          actions={
            <Link to="/student/consultations" className="btn btn-secondary btn-compact">
              Book Funding Consultation
            </Link>
          }
        />

        <ScholarshipFinderView showResetLink />
      </main>
    </div>
  );
}
