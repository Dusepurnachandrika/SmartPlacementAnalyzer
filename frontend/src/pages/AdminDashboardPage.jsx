import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { getApplicationsPage, getCompanies, getJobsPage, getStudents } from "../api/apiClient.js";

function isPageResponse(response) {
  return response &&
    Array.isArray(response.content) &&
    typeof response.totalElements === "number" &&
    typeof response.totalPages === "number";
}

function DashboardLoading() {
  return (
    <section className="student-page-state" role="status" aria-live="polite">
      <span className="student-loading-indicator" aria-hidden="true" />
      <div>
        <h1>Loading administrator dashboard</h1>
        <p>Current student, company, job and application records are being retrieved.</p>
      </div>
    </section>
  );
}

export default function AdminDashboardPage() {
  const [overview, setOverview] = useState(null);
  const [errorMessage, setErrorMessage] = useState("");
  const [isLoading, setIsLoading] = useState(true);
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    setIsLoading(true);
    setErrorMessage("");

    Promise.all([
      getStudents({ signal: controller.signal }),
      getCompanies({ signal: controller.signal }),
      getJobsPage(0, 1, { signal: controller.signal }),
      getApplicationsPage(0, 1, { signal: controller.signal }),
    ])
      .then(([students, companies, jobs, applications]) => {
        if (
          !Array.isArray(students) ||
          !Array.isArray(companies) ||
          !isPageResponse(jobs) ||
          !isPageResponse(applications)
        ) {
          throw new Error("The server returned invalid administrator overview data.");
        }
        if (!controller.signal.aborted) {
          setOverview({
            students: students.length,
            companies: companies.length,
            jobs: jobs.totalElements,
            applications: applications.totalElements,
          });
        }
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setOverview(null);
          setErrorMessage(error.message || "Unable to load the administrator overview.");
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) {
          setIsLoading(false);
        }
      });

    return () => controller.abort();
  }, [attempt]);

  if (isLoading) {
    return <DashboardLoading />;
  }

  if (errorMessage || !overview) {
    return (
      <section className="student-page-state student-page-error" role="alert">
        <div className="student-dashboard-state-icon" aria-hidden="true">!</div>
        <div>
          <p className="eyebrow">Overview unavailable</p>
          <h1>We could not load administrator data</h1>
          <p>{errorMessage || "No overview data was returned."}</p>
          <button
            className="button button-primary student-retry-button"
            onClick={() => setAttempt((current) => current + 1)}
            type="button"
          >
            Try again
          </button>
        </div>
      </section>
    );
  }

  const metrics = [
    { label: "Students", count: overview.students, href: "/admin/students" },
    { label: "Companies", count: overview.companies, href: "/admin/companies" },
    { label: "Jobs", count: overview.jobs, href: "/admin/jobs" },
    { label: "Applications", count: overview.applications, href: "/admin/applications" },
  ];
  const isEmpty = metrics.every((metric) => metric.count === 0);

  return (
    <div className="student-feature-page admin-dashboard">
      <header className="student-feature-heading">
        <div>
          <p className="eyebrow">Administrator workspace</p>
          <h1>Placement operations</h1>
          <p>Current record counts from the student, company, job and application APIs.</p>
        </div>
        <span className="role-badge role-badge-large">ADMIN</span>
      </header>

      <section className="student-dashboard-section" aria-labelledby="admin-overview-title">
        <div className="student-section-heading">
          <div>
            <p className="eyebrow">Live records</p>
            <h2 id="admin-overview-title">Workspace overview</h2>
          </div>
        </div>
        <div className="company-metric-grid admin-metric-grid">
          {metrics.map((metric) => (
            <Link className="company-metric-card admin-metric-link" key={metric.label} to={metric.href}>
              <span className="eyebrow">{metric.label}</span>
              <strong>{metric.count}</strong>
              <span>View {metric.label.toLowerCase()}</span>
            </Link>
          ))}
        </div>
        {isEmpty && (
          <p className="student-section-empty">
            No student, company, job or application records are available yet.
          </p>
        )}
      </section>

      <section className="student-feature-panel" aria-labelledby="admin-tools-title">
        <div className="student-feature-panel-heading">
          <div>
            <p className="eyebrow">Administration</p>
            <h2 id="admin-tools-title">Management tools</h2>
          </div>
        </div>
        <div className="admin-management-links">
          <Link className="admin-management-link" to="/admin/students">Manage student profiles</Link>
          <Link className="admin-management-link" to="/admin/companies">Manage companies</Link>
          <Link className="admin-management-link" to="/admin/jobs">Manage jobs</Link>
          <Link className="admin-management-link" to="/admin/applications">Review applications</Link>
          <Link className="admin-management-link" to="/admin/company-users">Create a company user</Link>
        </div>
      </section>
    </div>
  );
}
