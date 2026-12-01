import { BrowserRouter, Route, Routes } from 'react-router-dom';
import { Layout } from './components/Layout';
import { ProtectedRoute, PublicOnlyRoute } from './components/ProtectedRoute';
import { AuthProvider } from './context/AuthContext';
import { ChatProvider } from './context/ChatContext';
import { ThemeProvider } from './context/ThemeContext';
import { AboutPage } from './pages/AboutPage';
import { AdminAccommodationPage } from './pages/AdminAccommodationPage';
import { AdminConsultantDetailPage } from './pages/AdminConsultantDetailPage';
import { AdminConsultantsPage } from './pages/AdminConsultantsPage';
import { AdminScholarshipsPage } from './pages/AdminScholarshipsPage';
import { AdminStudentDetailPage } from './pages/AdminStudentDetailPage';
import { AdminStudentsPage } from './pages/AdminStudentsPage';
import { AdminUkDirectoryPage } from './pages/AdminUkDirectoryPage';
import { AdminVisaChecklistsPage } from './pages/AdminVisaChecklistsPage';
import { AssignedStudentsPage } from './pages/AssignedStudentsPage';
import { ChatWorkspacePage } from './pages/ChatWorkspacePage';
import { ConsultantStudentDetailPage } from './pages/ConsultantStudentDetailPage';
import { ContactPage } from './pages/ContactPage';
import { HealthCheckPage } from './pages/HealthCheckPage';
import { LandingPage } from './pages/LandingPage';
import { LoginPage } from './pages/LoginPage';
import { NotFoundPage } from './pages/NotFoundPage';
import { RegisterPage } from './pages/RegisterPage';
import { ScholarshipsPage } from './pages/ScholarshipsPage';
import { ServicesPage } from './pages/ServicesPage';
import { StaffApplicationDetailPage } from './pages/StaffApplicationDetailPage';
import { StaffApplicationsPage } from './pages/StaffApplicationsPage';
import { StaffConsultationsPage } from './pages/StaffConsultationsPage';
import { StaffDashboardPage } from './pages/StaffDashboardPage';
import { StaffPaymentsPage } from './pages/StaffPaymentsPage';
import { StudentAccommodationPage } from './pages/StudentAccommodationPage';
import { StudentApplicationDetailPage } from './pages/StudentApplicationDetailPage';
import { StudentApplicationsPage } from './pages/StudentApplicationsPage';
import { StudentConsultationsPage } from './pages/StudentConsultationsPage';
import { StudentDashboardPage } from './pages/StudentDashboardPage';
import { StudentDocumentsPage } from './pages/StudentDocumentsPage';
import { StudentPaymentsPage } from './pages/StudentPaymentsPage';
import { StudentProfilePage } from './pages/StudentProfilePage';
import { StudentScholarshipsPage } from './pages/StudentScholarshipsPage';
import { StudentVisaChecklistPage } from './pages/StudentVisaChecklistPage';
import { StudyInUkPage } from './pages/StudyInUkPage';
import { UnauthorizedPage } from './pages/UnauthorizedPage';
import { UniversitiesDirectoryPage } from './pages/UniversitiesDirectoryPage';
import { UniversityDetailPage } from './pages/UniversityDetailPage';

export default function App() {
  return (
    <BrowserRouter>
      <ThemeProvider>
        <AuthProvider>
          <ChatProvider>
            <Layout>
              <Routes>
            {/* Public routes */}
            <Route path="/" element={<LandingPage />} />
            <Route path="/about" element={<AboutPage />} />
            <Route path="/services" element={<ServicesPage />} />
            <Route path="/study-in-uk" element={<StudyInUkPage />} />
            <Route path="/universities" element={<UniversitiesDirectoryPage />} />
            <Route path="/universities/:id" element={<UniversityDetailPage />} />
            <Route path="/scholarships" element={<ScholarshipsPage />} />
            <Route path="/contact" element={<ContactPage />} />
            <Route
              path="/health"
              element={
                <ProtectedRoute allowedRoles={['ADMIN']}>
                  <HealthCheckPage />
                </ProtectedRoute>
              }
            />

            {/* Auth routes */}
            <Route
              path="/login"
              element={
                <PublicOnlyRoute>
                  <LoginPage />
                </PublicOnlyRoute>
              }
            />
            <Route
              path="/register"
              element={
                <PublicOnlyRoute>
                  <RegisterPage />
                </PublicOnlyRoute>
              }
            />

            {/* Student routes */}
            <Route
              path="/student/dashboard"
              element={
                <ProtectedRoute allowedRoles={['STUDENT']}>
                  <StudentDashboardPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/student/profile"
              element={
                <ProtectedRoute allowedRoles={['STUDENT']}>
                  <StudentProfilePage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/student/applications"
              element={
                <ProtectedRoute allowedRoles={['STUDENT']}>
                  <StudentApplicationsPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/student/applications/:id"
              element={
                <ProtectedRoute allowedRoles={['STUDENT']}>
                  <StudentApplicationDetailPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/student/documents"
              element={
                <ProtectedRoute allowedRoles={['STUDENT']}>
                  <StudentDocumentsPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/student/payments"
              element={
                <ProtectedRoute allowedRoles={['STUDENT']}>
                  <StudentPaymentsPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/student/chat"
              element={
                <ProtectedRoute allowedRoles={['STUDENT']}>
                  <ChatWorkspacePage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/student/scholarships"
              element={
                <ProtectedRoute allowedRoles={['STUDENT']}>
                  <StudentScholarshipsPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/student/visa-checklist"
              element={
                <ProtectedRoute allowedRoles={['STUDENT']}>
                  <StudentVisaChecklistPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/student/accommodation"
              element={
                <ProtectedRoute allowedRoles={['STUDENT']}>
                  <StudentAccommodationPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/student/consultations"
              element={
                <ProtectedRoute allowedRoles={['STUDENT']}>
                  <StudentConsultationsPage />
                </ProtectedRoute>
              }
            />

            {/* Shared Staff & Consultant routes */}
            <Route
              path="/staff/dashboard"
              element={
                <ProtectedRoute allowedRoles={['ADMIN', 'CONSULTANT']}>
                  <StaffDashboardPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/staff/assigned-students"
              element={
                <ProtectedRoute allowedRoles={['CONSULTANT', 'ADMIN']}>
                  <AssignedStudentsPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/staff/assigned-students/:id"
              element={
                <ProtectedRoute allowedRoles={['CONSULTANT', 'ADMIN']}>
                  <ConsultantStudentDetailPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/staff/applications"
              element={
                <ProtectedRoute allowedRoles={['CONSULTANT', 'ADMIN']}>
                  <StaffApplicationsPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/staff/applications/:id"
              element={
                <ProtectedRoute allowedRoles={['CONSULTANT', 'ADMIN']}>
                  <StaffApplicationDetailPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/staff/payments"
              element={
                <ProtectedRoute allowedRoles={['CONSULTANT', 'ADMIN']}>
                  <StaffPaymentsPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/staff/chat"
              element={
                <ProtectedRoute allowedRoles={['CONSULTANT', 'ADMIN']}>
                  <ChatWorkspacePage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/staff/consultations"
              element={
                <ProtectedRoute allowedRoles={['CONSULTANT', 'ADMIN']}>
                  <StaffConsultationsPage />
                </ProtectedRoute>
              }
            />

            {/* Admin-only management routes */}
            <Route
              path="/staff/uk-directory"
              element={
                <ProtectedRoute allowedRoles={['ADMIN']}>
                  <AdminUkDirectoryPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/staff/scholarships"
              element={
                <ProtectedRoute allowedRoles={['ADMIN']}>
                  <AdminScholarshipsPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/staff/visa-checklists"
              element={
                <ProtectedRoute allowedRoles={['ADMIN']}>
                  <AdminVisaChecklistsPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/staff/accommodation"
              element={
                <ProtectedRoute allowedRoles={['ADMIN']}>
                  <AdminAccommodationPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/staff/students"
              element={
                <ProtectedRoute allowedRoles={['ADMIN']}>
                  <AdminStudentsPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/staff/students/:id"
              element={
                <ProtectedRoute allowedRoles={['ADMIN']}>
                  <AdminStudentDetailPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/staff/consultants"
              element={
                <ProtectedRoute allowedRoles={['ADMIN']}>
                  <AdminConsultantsPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/staff/consultants/:id"
              element={
                <ProtectedRoute allowedRoles={['ADMIN']}>
                  <AdminConsultantDetailPage />
                </ProtectedRoute>
              }
            />

            <Route path="/unauthorized" element={<UnauthorizedPage />} />
            <Route path="*" element={<NotFoundPage />} />
          </Routes>
            </Layout>
          </ChatProvider>
        </AuthProvider>
      </ThemeProvider>
    </BrowserRouter>
  );
}
