import { Navigate, Outlet, useLocation } from "react-router-dom";
import { useAuth } from "../context/AuthContext.jsx";

const DASHBOARD_PATHS = {
  STUDENT: "/student/dashboard",
  COMPANY: "/company/dashboard",
  ADMIN: "/admin/dashboard",
};

export function dashboardPathForRole(role) {
  return DASHBOARD_PATHS[role] ?? "/login";
}

export function RequireAuth() {
  const { user } = useAuth();
  const location = useLocation();

  if (!user) {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  }
  return <Outlet />;
}

export function RequireRole({ role, children }) {
  const { user } = useAuth();
  if (!user) {
    return <Navigate to="/login" replace />;
  }
  if (user.role !== role) {
    return <Navigate to={dashboardPathForRole(user.role)} replace />;
  }
  return children;
}

export function GuestOnly({ children }) {
  const { user } = useAuth();
  if (user) {
    return <Navigate to={dashboardPathForRole(user.role)} replace />;
  }
  return children;
}
