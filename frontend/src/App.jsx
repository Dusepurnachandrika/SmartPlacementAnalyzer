import { lazy, Suspense } from "react";
import { Navigate, Route, Routes } from "react-router-dom";
import AppLayout from "./components/AppLayout.jsx";
import { useAuth } from "./context/AuthContext.jsx";
import LoginPage from "./pages/LoginPage.jsx";
import RegisterPage from "./pages/RegisterPage.jsx";
import StudentJobMatchingPage from "./pages/StudentJobMatchingPage.jsx";
import StudentDashboardPage from "./pages/StudentDashboardPage.jsx";
import StudentLearningRoadmapPage from "./pages/StudentLearningRoadmapPage.jsx";
import StudentApplicationDetailPage from "./pages/StudentApplicationDetailPage.jsx";
import StudentApplicationsPage from "./pages/StudentApplicationsPage.jsx";
import StudentJobDetailPage from "./pages/StudentJobDetailPage.jsx";
import StudentJobsPage from "./pages/StudentJobsPage.jsx";
import StudentSkillsPage from "./pages/StudentSkillsPage.jsx";
import CodingPracticePage from "./pages/CodingPracticePage.jsx";
import CodingProblemDetailPage from "./pages/CodingProblemDetailPage.jsx";
import AdminDashboardPage from "./pages/AdminDashboardPage.jsx";
import AdminStudentsPage from "./pages/AdminStudentsPage.jsx";
import AdminCompaniesPage from "./pages/AdminCompaniesPage.jsx";
import AdminJobsPage from "./pages/AdminJobsPage.jsx";
import AdminApplicationsPage from "./pages/AdminApplicationsPage.jsx";
import AdminCompanyUsersPage from "./pages/AdminCompanyUsersPage.jsx";
import CompanyDashboardPage from "./pages/CompanyDashboardPage.jsx";
import CompanyApplicationsPage from "./pages/CompanyApplicationsPage.jsx";
import CompanyApplicationDetailPage from "./pages/CompanyApplicationDetailPage.jsx";
import CompanyJobsPage from "./pages/CompanyJobsPage.jsx";
import {
  GuestOnly,
  RequireAuth,
  RequireRole,
  dashboardPathForRole,
} from "./routes/ProtectedRoutes.jsx";

const StudentJobFinderPage = lazy(() => import("./pages/StudentJobFinderPage.jsx"));

function HomeRedirect() {
  const { user } = useAuth();
  return <Navigate to={user ? dashboardPathForRole(user.role) : "/login"} replace />;
}

export default function App() {
  return (
    <Routes>
      <Route path="/" element={<HomeRedirect />} />
      <Route
        path="/login"
        element={
          <GuestOnly>
            <LoginPage />
          </GuestOnly>
        }
      />
      <Route
        path="/register"
        element={
          <GuestOnly>
            <RegisterPage />
          </GuestOnly>
        }
      />
      <Route element={<RequireAuth />}>
        <Route element={<AppLayout />}>
          <Route path="/dashboard" element={<HomeRedirect />} />
          <Route
            path="/student/dashboard"
            element={
              <RequireRole role="STUDENT">
                <StudentDashboardPage />
              </RequireRole>
            }
          />
          <Route
            path="/student/skills"
            element={
              <RequireRole role="STUDENT">
                <StudentSkillsPage />
              </RequireRole>
            }
          />
          <Route
            path="/student/job-matching"
            element={
              <RequireRole role="STUDENT">
                <StudentJobMatchingPage />
              </RequireRole>
            }
          />
          <Route
            path="/student/job-finder"
            element={
              <RequireRole role="STUDENT">
                <Suspense
                  fallback={
                    <div className="student-page-loading" role="status" aria-live="polite">
                      Loading External Job Finder...
                    </div>
                  }
                >
                  <StudentJobFinderPage />
                </Suspense>
              </RequireRole>
            }
          />
          <Route
            path="/student/learning-roadmap"
            element={
              <RequireRole role="STUDENT">
                <StudentLearningRoadmapPage />
              </RequireRole>
            }
          />
          <Route
            path="/student/jobs"
            element={
              <RequireRole role="STUDENT">
                <StudentJobsPage />
              </RequireRole>
            }
          />
          <Route
            path="/student/jobs/:jobId"
            element={
              <RequireRole role="STUDENT">
                <StudentJobDetailPage />
              </RequireRole>
            }
          />
          <Route
            path="/student/applications"
            element={
              <RequireRole role="STUDENT">
                <StudentApplicationsPage />
              </RequireRole>
            }
          />
          <Route
            path="/student/applications/:applicationId"
            element={
              <RequireRole role="STUDENT">
                <StudentApplicationDetailPage />
              </RequireRole>
            }
          />
          <Route
            path="/student/coding"
            element={
              <RequireRole role="STUDENT">
                <CodingPracticePage />
              </RequireRole>
            }
          />
          <Route
            path="/student/coding/problems/:slug"
            element={
              <RequireRole role="STUDENT">
                <CodingProblemDetailPage />
              </RequireRole>
            }
          />
          <Route
            path="/company/dashboard"
            element={
              <RequireRole role="COMPANY">
                <CompanyDashboardPage />
              </RequireRole>
            }
          />
          <Route
            path="/company/jobs"
            element={
              <RequireRole role="COMPANY">
                <CompanyJobsPage />
              </RequireRole>
            }
          />
          <Route
            path="/company/applications"
            element={
              <RequireRole role="COMPANY">
                <CompanyApplicationsPage />
              </RequireRole>
            }
          />
          <Route
            path="/company/applications/:applicationId"
            element={
              <RequireRole role="COMPANY">
                <CompanyApplicationDetailPage />
              </RequireRole>
            }
          />
          <Route
            path="/admin/dashboard"
            element={
              <RequireRole role="ADMIN">
                <AdminDashboardPage />
              </RequireRole>
            }
          />
          <Route
            path="/admin/students"
            element={
              <RequireRole role="ADMIN">
                <AdminStudentsPage />
              </RequireRole>
            }
          />
          <Route
            path="/admin/companies"
            element={
              <RequireRole role="ADMIN">
                <AdminCompaniesPage />
              </RequireRole>
            }
          />
          <Route
            path="/admin/jobs"
            element={
              <RequireRole role="ADMIN">
                <AdminJobsPage />
              </RequireRole>
            }
          />
          <Route
            path="/admin/applications"
            element={
              <RequireRole role="ADMIN">
                <AdminApplicationsPage />
              </RequireRole>
            }
          />
          <Route
            path="/admin/company-users"
            element={
              <RequireRole role="ADMIN">
                <AdminCompanyUsersPage />
              </RequireRole>
            }
          />
        </Route>
      </Route>
      <Route path="*" element={<HomeRedirect />} />
    </Routes>
  );
}
