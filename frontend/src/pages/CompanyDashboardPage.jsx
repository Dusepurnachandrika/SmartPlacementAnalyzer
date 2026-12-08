import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { useAuth } from "../context/AuthContext.jsx";
import { getApplicationsPage, getJobsPage } from "../api/apiClient.js";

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
        <h1>Loading your company dashboard</h1>
        <p>Your jobs and application activity are being retrieved.</p>
      </div>
    </section>
  );
}

export default function CompanyDashboardPage() {
  const { user } = useAuth();
  const [dashboardData, setDashboardData] = useState(null);
  const [errorMessage, setErrorMessage] = useState("");
  const [isLoading, setIsLoading] = useState(true);
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    setIsLoading(true);
    setErrorMessage("");

    Promise.all([
      getJobsPage(0, 10, { signal: controller.signal }),
      getJobsPage(0, 1, { signal: controller.signal, status: "OPEN" }),
      getApplicationsPage(0, 5, { signal: controller.signal }),
    ])
      .then(([jobs, openJobs, applications]) => {
        if (!isPageResponse(jobs) || !isPageResponse(openJobs) || !isPageResponse(applications)) {
          throw new Error("The server returned invalid company dashboard data.");
        }
        if (!controller.signal.aborted) {
          setDashboardData({ jobs, openJobs, applications });
        }
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setDashboardData(null);
          setErrorMessage(error.message || "Unable to load company activity.");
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

  if (errorMessage || !dashboardData) {
    return (
      <section className="student-page-state student-page-error" role="alert">
        <div className="student-dashboard-state-icon" aria-hidden="true">!</div>
        <div>
          <p className="eyebrow">Dashboard unavailable</p>
          <h1>We could not load company activity</h1>
          <p>{errorMessage || "No dashboard data was returned."}</p>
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

  const companyApplication = dashboardData.applications.content.find(
    (application) => application.companyName,
  );
  const companyId =
    dashboardData.jobs.content[0]?.companyId ??
    dashboardData.applications.content[0]?.companyId ??
    null;

  return (
    <div className="company-dashboard">
      <header className="student-feature-heading">
        <div>
          <p className="eyebrow">Company workspace</p>
          <h1>{companyApplication?.companyName || "Company dashboard"}</h1>
          <p>Manage your opportunities and review applications for your company.</p>
        </div>
        <span className="role-badge role-badge-large">COMPANY</span>
      </header>

      <section className="company-account-panel" aria-labelledby="company-account-title">
        <div>
          <p className="eyebrow">Company account</p>
          <h2 id="company-account-title">
            {companyApplication?.companyName || "Company profile details unavailable"}
          </h2>
          <p className="company-account-limitation">
            Company profile details are not exposed to COMPANY users by the current read API.
            Job and application data below is scoped to your assigned company.
          </p>
        </div>
        <dl className="company-account-details">
          <div>
            <dt>Signed-in account</dt>
            <dd>{user.fullName}</dd>
          </div>
          <div>
            <dt>Email</dt>
            <dd>{user.email}</dd>
          </div>
          {companyId != null && (
            <div>
              <dt>Assigned company ID</dt>
              <dd>{companyId}</dd>
            </div>
          )}
        </dl>
      </section>

      <section className="student-dashboard-section" aria-labelledby="company-overview-title">
        <div className="student-section-heading">
          <div>
            <p className="eyebrow">Placement activity</p>
            <h2 id="company-overview-title">Your overview</h2>
          </div>
        </div>
        <div className="company-metric-grid">
          <article className="company-metric-card">
            <span className="eyebrow">Company jobs</span>
            <strong>{dashboardData.jobs.totalElements}</strong>
            <span>Jobs managed by your account</span>
          </article>
          <article className="company-metric-card company-metric-accent">
            <span className="eyebrow">Open jobs</span>
            <strong>{dashboardData.openJobs.totalElements}</strong>
            <span>Currently accepting applications</span>
          </article>
          <article className="company-metric-card">
            <span className="eyebrow">Applications</span>
            <strong>{dashboardData.applications.totalElements}</strong>
            <span>Applications received for your jobs</span>
          </article>
        </div>
      </section>

      <section className="student-dashboard-section" aria-labelledby="company-jobs-title">
        <div className="student-section-heading">
          <div>
            <p className="eyebrow">Opportunity management</p>
            <h2 id="company-jobs-title">Your jobs</h2>
          </div>
          <Link className="button button-secondary" to="/company/jobs">Manage jobs</Link>
        </div>
        {dashboardData.jobs.content.length > 0 ? (
          <div className="company-dashboard-list">
            {dashboardData.jobs.content.slice(0, 5).map((job) => (
              <article className="company-dashboard-row" key={job.id}>
                <div>
                  <h3>{job.title}</h3>
                  <p>{job.location}</p>
                </div>
                <span className={`student-job-status student-job-status-${job.status?.toLowerCase()}`}>
                  {job.status?.replaceAll("_", " ")}
                </span>
              </article>
            ))}
          </div>
        ) : (
          <p className="student-section-empty">You have not created any jobs yet.</p>
        )}
      </section>

      <section className="student-dashboard-section" aria-labelledby="company-applications-title">
        <div className="student-section-heading">
          <div>
            <p className="eyebrow">Applicant review</p>
            <h2 id="company-applications-title">Applications received</h2>
          </div>
          <Link className="button button-secondary" to="/company/applications">
            Review applications
          </Link>
        </div>
        {dashboardData.applications.content.length > 0 ? (
          <div className="company-dashboard-list">
            {dashboardData.applications.content.slice(0, 5).map((application) => (
              <Link
                className="company-dashboard-row company-dashboard-row-link"
                key={application.applicationId}
                to={`/company/applications/${application.applicationId}`}
              >
                <div>
                  <h3>{application.studentName}</h3>
                  <p>{application.jobTitle}</p>
                </div>
                <span className={`student-application-status student-application-status-${application.status?.toLowerCase()}`}>
                  {application.status?.replaceAll("_", " ")}
                </span>
              </Link>
            ))}
          </div>
        ) : (
          <p className="student-section-empty">No applications have been received for your jobs yet.</p>
        )}
      </section>
    </div>
  );
}
