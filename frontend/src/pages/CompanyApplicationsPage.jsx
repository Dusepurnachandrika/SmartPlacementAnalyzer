import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import PageNavigation from "../components/PageNavigation.jsx";
import { getApplicationsPage, updateApplicationStatus } from "../api/apiClient.js";

const PAGE_SIZE = 10;

function formatDateTime(value) {
  if (!value) {
    return "Not provided";
  }
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : date.toLocaleString();
}

function formatStatus(status) {
  return status ? status.replaceAll("_", " ") : "Status unavailable";
}

function validPageResponse(response) {
  return response &&
    Array.isArray(response.content) &&
    typeof response.page === "number" &&
    typeof response.totalPages === "number" &&
    typeof response.totalElements === "number" &&
    typeof response.hasNext === "boolean" &&
    typeof response.hasPrevious === "boolean";
}

export default function CompanyApplicationsPage() {
  const [page, setPage] = useState(0);
  const [result, setResult] = useState(null);
  const [loadError, setLoadError] = useState("");
  const [isLoading, setIsLoading] = useState(true);
  const [loadAttempt, setLoadAttempt] = useState(0);
  const [updatingId, setUpdatingId] = useState(null);
  const [reviewErrors, setReviewErrors] = useState({});
  const [reviewSuccessId, setReviewSuccessId] = useState(null);

  useEffect(() => {
    const controller = new AbortController();
    setIsLoading(true);
    setLoadError("");

    getApplicationsPage(page, PAGE_SIZE, { signal: controller.signal })
      .then((response) => {
        if (!validPageResponse(response)) {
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
          setLoadError(error.message || "Unable to load applications for your jobs.");
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) {
          setIsLoading(false);
        }
      });

    return () => controller.abort();
  }, [page, loadAttempt]);

  async function handleReview(application, status) {
    if (!["PENDING", "APPLIED"].includes(application.status) || updatingId !== null) {
      return;
    }

    setUpdatingId(application.applicationId);
    setReviewErrors((current) => ({ ...current, [application.applicationId]: "" }));
    setReviewSuccessId(null);
    try {
      const response = await updateApplicationStatus(application.applicationId, status);
      if (!response || response.status !== status) {
        throw new Error("The server did not confirm the application status update.");
      }
      setResult((current) => current && ({
        ...current,
        content: current.content.map((item) =>
          item.applicationId === application.applicationId ? response : item
        ),
      }));
      setReviewSuccessId(application.applicationId);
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
    <div className="student-feature-page">
      <header className="student-feature-heading">
        <div>
          <p className="eyebrow">Company workspace</p>
          <h1>Applications</h1>
          <p>Review applicants for jobs assigned to your company.</p>
        </div>
        {result && <span className="student-panel-count">{result.totalElements} total</span>}
      </header>

      <section className="student-feature-panel company-applications-panel" aria-labelledby="applications-title">
        <div className="student-feature-panel-heading">
          <div>
            <p className="eyebrow">Applicant review</p>
            <h2 id="applications-title">Applications received</h2>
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
            <button
              className="button button-quiet"
              onClick={() => setLoadAttempt((current) => current + 1)}
              type="button"
            >
              Retry
            </button>
          </div>
        ) : result.content.length === 0 ? (
          <div className="student-feature-empty">
            <span className="student-empty-mark" aria-hidden="true">+</span>
            <div>
              <h3>No applications received</h3>
              <p>Student applications for your jobs will appear here.</p>
            </div>
          </div>
        ) : (
          <>
            <div className="company-applicant-list">
              {result.content.map((application) => (
                <article className="company-applicant-card" key={application.applicationId}>
                  <div className="company-applicant-heading">
                    <div>
                      <p className="eyebrow">Applicant #{application.studentId}</p>
                      <h3>{application.studentName || "Student name unavailable"}</h3>
                    </div>
                    <span className={`student-application-status student-application-status-${application.status?.toLowerCase()}`}>
                      {formatStatus(application.status)}
                    </span>
                  </div>
                  <dl className="company-applicant-details">
                    <div>
                      <dt>Applied for</dt>
                      <dd>{application.jobTitle || `Job #${application.jobId}`}</dd>
                    </div>
                    <div>
                      <dt>Applied</dt>
                      <dd>{formatDateTime(application.appliedAt)}</dd>
                    </div>
                    <div>
                      <dt>Last updated</dt>
                      <dd>{formatDateTime(application.updatedAt)}</dd>
                    </div>
                  </dl>
                  <div className="company-applicant-actions">
                    <Link
                      className="button button-secondary"
                      to={`/company/applications/${application.applicationId}`}
                    >
                      View details
                    </Link>
                    {["PENDING", "APPLIED"].includes(application.status) && (
                      <>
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
                      </>
                    )}
                  </div>
                  {reviewErrors[application.applicationId] && (
                    <p className="student-inline-message student-inline-error" role="alert">
                      {reviewErrors[application.applicationId]}
                    </p>
                  )}
                  {reviewSuccessId === application.applicationId && (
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
              label="Company applications pagination"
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
