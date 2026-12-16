import { useEffect, useState } from "react";
import PageNavigation from "../components/PageNavigation.jsx";
import { getApplicationsPage, updateApplicationStatus } from "../api/apiClient.js";

const PAGE_SIZE = 10;

function isPageResponse(response) {
  return response &&
    Array.isArray(response.content) &&
    typeof response.page === "number" &&
    typeof response.totalPages === "number" &&
    typeof response.totalElements === "number" &&
    typeof response.hasNext === "boolean" &&
    typeof response.hasPrevious === "boolean";
}

function formatDateTime(value) {
  if (!value) return "Not provided";
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : date.toLocaleString();
}

function formatStatus(status) {
  return status ? status.replaceAll("_", " ") : "Status unavailable";
}

export default function AdminApplicationsPage() {
  const [page, setPage] = useState(0);
  const [result, setResult] = useState(null);
  const [loadError, setLoadError] = useState("");
  const [isLoading, setIsLoading] = useState(true);
  const [attempt, setAttempt] = useState(0);
  const [updatingId, setUpdatingId] = useState(null);
  const [reviewErrors, setReviewErrors] = useState({});
  const [successId, setSuccessId] = useState(null);

  useEffect(() => {
    const controller = new AbortController();
    setIsLoading(true);
    setLoadError("");
    getApplicationsPage(page, PAGE_SIZE, { signal: controller.signal })
      .then((response) => {
        if (!isPageResponse(response)) {
          throw new Error("The server returned an invalid applications page.");
        }
        if (!controller.signal.aborted) {
          setResult(response);
          setReviewErrors({});
        }
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setResult(null);
          setLoadError(error.message || "Unable to load applications.");
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) setIsLoading(false);
      });
    return () => controller.abort();
  }, [page, attempt]);

  async function handleReview(application, status) {
    if (!["PENDING", "APPLIED"].includes(application.status) || updatingId !== null) return;
    setUpdatingId(application.applicationId);
    setReviewErrors((current) => ({ ...current, [application.applicationId]: "" }));
    setSuccessId(null);
    try {
      const updated = await updateApplicationStatus(application.applicationId, status);
      if (!updated || updated.status !== status) {
        throw new Error("The server did not confirm the requested status change.");
      }
      setResult((current) => current && ({
        ...current,
        content: current.content.map((item) =>
          item.applicationId === application.applicationId ? updated : item
        ),
      }));
      setSuccessId(application.applicationId);
    } catch (error) {
      setReviewErrors((current) => ({
        ...current,
        [application.applicationId]: error.message || "Unable to update this application.",
      }));
    } finally {
      setUpdatingId(null);
    }
  }

  return (
    <div className="student-feature-page admin-page">
      <header className="student-feature-heading">
        <div>
          <p className="eyebrow">Administrator workspace</p>
          <h1>Application management</h1>
          <p>Review application records and current statuses.</p>
        </div>
        {result && <span className="student-panel-count">{result.totalElements} total</span>}
      </header>

      <p className="student-inline-message admin-info-message" role="note">
        PENDING or APPLIED applications can be changed to SHORTLISTED or REJECTED. SHORTLISTED is a
        review status, not a placement or selection outcome.
      </p>

      <section className="student-feature-panel" aria-labelledby="admin-applications-title">
        <div className="student-feature-panel-heading">
          <div>
            <p className="eyebrow">All applications</p>
            <h2 id="admin-applications-title">Applications</h2>
          </div>
        </div>
        {isLoading ? (
          <div className="student-page-loading" role="status" aria-live="polite">
            <span className="student-loading-indicator" aria-hidden="true" />
            <span>Loading applications...</span>
          </div>
        ) : loadError ? (
          <div className="student-inline-alert" role="alert">
            <span>{loadError}</span>
            <button className="button button-quiet" onClick={() => setAttempt((current) => current + 1)} type="button">
              Retry
            </button>
          </div>
        ) : result.content.length === 0 ? (
          <div className="student-feature-empty">
            <div>
              <h3>No applications found</h3>
              <p>The applications API returned no records.</p>
            </div>
          </div>
        ) : (
          <>
            <div className="admin-record-list">
              {result.content.map((application) => (
                <article className="admin-record-card" key={application.applicationId}>
                  <div className="admin-record-heading">
                    <div>
                      <p className="eyebrow">Application #{application.applicationId}</p>
                      <h3>{application.studentName || `Student #${application.studentId}`}</h3>
                      <p>{application.jobTitle || `Job #${application.jobId}`}</p>
                    </div>
                    <span className={`student-application-status student-application-status-${application.status?.toLowerCase()}`}>
                      {formatStatus(application.status)}
                    </span>
                  </div>
                  <dl className="company-applicant-details admin-record-details">
                    <div><dt>Student ID</dt><dd>{application.studentId}</dd></div>
                    <div><dt>Job ID</dt><dd>{application.jobId}</dd></div>
                    <div><dt>Company</dt><dd>{application.companyName || `Company #${application.companyId}`}</dd></div>
                    <div><dt>Company ID</dt><dd>{application.companyId}</dd></div>
                    <div><dt>Applied</dt><dd>{formatDateTime(application.appliedAt)}</dd></div>
                    <div><dt>Last updated</dt><dd>{formatDateTime(application.updatedAt)}</dd></div>
                  </dl>
                  {["PENDING", "APPLIED"].includes(application.status) && (
                    <div className="company-applicant-actions">
                      <button
                        className="button button-primary"
                        disabled={updatingId !== null}
                        onClick={() => handleReview(application, "SHORTLISTED")}
                        type="button"
                      >
                        {updatingId === application.applicationId ? "Updating..." : "Shortlist"}
                      </button>
                      <button
                        className="button button-quiet company-reject-button"
                        disabled={updatingId !== null}
                        onClick={() => handleReview(application, "REJECTED")}
                        type="button"
                      >
                        Reject
                      </button>
                    </div>
                  )}
                  {reviewErrors[application.applicationId] && (
                    <p className="student-inline-message student-inline-error" role="alert">
                      {reviewErrors[application.applicationId]}
                    </p>
                  )}
                  {successId === application.applicationId && (
                    <p className="student-inline-message student-inline-success" role="status">
                      Application status updated.
                    </p>
                  )}
                </article>
              ))}
            </div>
            <PageNavigation
              hasNext={result.hasNext}
              hasPrevious={result.hasPrevious}
              label="Administrator applications pagination"
              onPageChange={setPage}
              page={result.page}
              totalPages={result.totalPages}
            />
          </>
        )}
      </section>
    </div>
  );
}
