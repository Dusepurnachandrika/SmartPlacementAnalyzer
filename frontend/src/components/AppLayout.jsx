import { Link, NavLink, Outlet, useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext.jsx";
import { dashboardPathForRole } from "../routes/ProtectedRoutes.jsx";

const ROLE_LABELS = {
  STUDENT: "Student",
  COMPANY: "Company",
  ADMIN: "Administrator",
};

export default function AppLayout() {
  const { user, signOut } = useAuth();
  const navigate = useNavigate();

  function handleSignOut() {
    signOut();
    navigate("/login", { replace: true });
  }

  return (
    <div className="app-shell">
      <header className={`topbar${user.role === "ADMIN" ? " topbar-admin" : ""}`}>
        <Link
          className="brand brand-link"
          to={dashboardPathForRole(user.role)}
          aria-label="Smart Placement home"
        >
          <span className="brand-mark" aria-hidden="true">SP</span>
          <span className="brand-copy">
            <strong>Smart Placement</strong>
            <span>Skills &amp; career workspace</span>
          </span>
        </Link>

        <nav className="topbar-nav" aria-label="Main navigation">
          <NavLink
            className={({ isActive }) => `nav-link${isActive ? " nav-link-active" : ""}`}
            to={dashboardPathForRole(user.role)}
          >
            Dashboard
          </NavLink>
          {user.role === "STUDENT" && (
            <>
              <NavLink
                className={({ isActive }) => `nav-link${isActive ? " nav-link-active" : ""}`}
                to="/student/skills"
              >
                My skills
              </NavLink>
              <NavLink
                className={({ isActive }) => `nav-link${isActive ? " nav-link-active" : ""}`}
                to="/student/job-matching"
              >
                Job matching
              </NavLink>
              <NavLink
                className={({ isActive }) => `nav-link${isActive ? " nav-link-active" : ""}`}
                to="/student/job-finder"
              >
                External jobs
              </NavLink>
              <NavLink
                className={({ isActive }) => `nav-link${isActive ? " nav-link-active" : ""}`}
                to="/student/learning-roadmap"
              >
                Learning roadmap
              </NavLink>
              <NavLink
                className={({ isActive }) => `nav-link${isActive ? " nav-link-active" : ""}`}
                to="/student/jobs"
              >
                Jobs
              </NavLink>
              <NavLink
                className={({ isActive }) => `nav-link${isActive ? " nav-link-active" : ""}`}
                to="/student/applications"
              >
                My applications
              </NavLink>
              <NavLink
                className={({ isActive }) => `nav-link${isActive ? " nav-link-active" : ""}`}
                to="/student/coding"
              >
                Coding practice
              </NavLink>
            </>
          )}
          {user.role === "COMPANY" && (
            <>
              <NavLink
                className={({ isActive }) => `nav-link${isActive ? " nav-link-active" : ""}`}
                to="/company/jobs"
              >
                Jobs
              </NavLink>
              <NavLink
                className={({ isActive }) => `nav-link${isActive ? " nav-link-active" : ""}`}
                to="/company/applications"
              >
                Applications
              </NavLink>
            </>
          )}
          {user.role === "ADMIN" && (
            <>
              <NavLink
                className={({ isActive }) => `nav-link${isActive ? " nav-link-active" : ""}`}
                to="/admin/students"
              >
                Students
              </NavLink>
              <NavLink
                className={({ isActive }) => `nav-link${isActive ? " nav-link-active" : ""}`}
                to="/admin/companies"
              >
                Companies
              </NavLink>
              <NavLink
                className={({ isActive }) => `nav-link${isActive ? " nav-link-active" : ""}`}
                to="/admin/jobs"
              >
                Jobs
              </NavLink>
              <NavLink
                className={({ isActive }) => `nav-link${isActive ? " nav-link-active" : ""}`}
                to="/admin/applications"
              >
                Applications
              </NavLink>
              <NavLink
                className={({ isActive }) => `nav-link${isActive ? " nav-link-active" : ""}`}
                to="/admin/company-users"
              >
                Company users
              </NavLink>
            </>
          )}
        </nav>

        <div className="account-actions">
          <div className="account-copy">
            <span className="account-name">{user.fullName}</span>
            <span className="role-badge">{ROLE_LABELS[user.role]}</span>
          </div>
          <button className="button button-quiet" type="button" onClick={handleSignOut}>
            Log out
          </button>
        </div>
      </header>

      <main className="workspace">
        <Outlet />
      </main>
      <footer className="app-footer">
        <span>Smart Placement &amp; Skill Gap Analyzer</span>
        <span>Secure workspace</span>
      </footer>
    </div>
  );
}
