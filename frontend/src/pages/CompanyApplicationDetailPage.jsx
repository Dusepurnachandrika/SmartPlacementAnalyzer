import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { getApplicationById, updateApplicationStatus } from "../api/apiClient.js";

function formatDateTime(value) {
  if (!value) {
    return "Not provided";
  }
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : date.toLocaleString();
}

export default function CompanyApplicationDetailPage() {
  const { applicationId } = useParams();
  const [application, setApplication] = useState(null);
  const [loadError, setLoadError] = useState("");
  const [reviewError, setReviewError] = useState("");
  const [isLoading, setIsLoading] = useState(true);
  const [updatingStatus, setUpdatingStatus] = useState("");
  const [loadAttempt, setLoadAttempt] = useState(0);
  const [reviewMessage, setReviewMessage] = useState("");

  useEffect(() => {
    const controller = new AbortController();
    setIsLoading(true);
    setLoadError("");

    if (!/^[1-9]\d*$/.test(applicationId ?? "")) {
      setApplication(null);
      setLoadError("This application ID is invalid.");
      setIsLoading(false);
      return () => controller.abort();
    }

    getApplicationById(applicationId, { signal: controller.signal })
      .then((response) => {
        if (!response || String(response.applicationId) !== applicationId) {
          throw new Error("The server returned invalid application details.");
        }
        if (!controller.signal.aborted) {
          setApplication(response);
          setReviewError("");
          setReviewMessage("");
        }
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setApplication(null);
          setLoadError(error.message || "Unable to load this application.");
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) {
          setIsLoading(false);
        }
      });

    return () => controller.abort();
  }, [applicationId, loadAttempt]);

  async function handleReview(status) {
    if (!application || !["PENDING", "APPLIED"].includes(application.status) || updatingStatus) {
      return;
    }

    setUpdatingStatus(status);
    setReviewError("");
    setReviewMessage("");
    try {
      const response = await updateApplicationStatus(application.applicationId, status);
      if (!response || response.status !== status) {
        throw new Error("The server did not confirm the application status update.");
      }
      setApplication(response);
      setReviewMessage(`Application marked ${status.toLowerCase()}.`);
    } catch (error) {
      setReviewError(error.message || "Unable to update this application.");
    } finally {
      setUpdatingStatus("");
    }
  }

  if (isLoading) {
    return (
      <div className="student-page-loading" role="status" aria-live="polite">
        <span className="student-loading-indicator" aria-hidden="true" />
        <span>Loading application details...</span>
      </div>
    );
  }

  if (loadError || !application) {
    return (
      <section className="student-page-state student-page-error" role="alert">
        <div className="student-dashboard-state-icon" aria-hidden="true">!</div>
        <div>
          <p className="eyebrow">Application unavailable</p>
          <h1>We could not load this application</h1>
          <p>{loadError || "This application was not found or is not accessible to your company."}</p>
          <div className="student-detail-actions">
            <Link className="button button-quiet" to="/company/applications">Back to applications</Link>
            <button
              className="button button-primary"
              onClick={() => setLoadAttempt((current) => current + 1)}
              type="button"
            >
              Try again
            </button>
          </div>
        </div>
      </section>
    );
  }

  return (
    <div className="student-feature-page">
      <Link className="student-back-link" to="/company/applications">&larr; Back to applications</Link>
      <header className="student-feature-heading">
        <div>
          <p className="eyebrow">Applicant review</p>
          <h1>{application.studentName || "Student applicant"}</h1>
          <p>{application.jobTitle || `Job #${application.jobId}`}</p>
        </div>
        <span className={`student-application-status student-application-status-${application.status?.toLowerCase()}`}>
          {application.status?.replaceAll("_", " ") || "Status unavailable"}
        </span>
      </header>

      <section className="student-feature-panel company-application-detail-panel" aria-labelledby="applicant-details-title">
        <div className="student-feature-panel-heading">
          <div>
            <p className="eyebrow">Application information</p>
            <h2 id="applicant-details-title">Applicant and job details</h2>
          </div>
        </div>
        <dl className="student-job-detail-grid">
          <div>
            <dt>Applicant</dt>
            <dd>{application.studentName || "Not provided"}</dd>
          </div>
          <div>
            <dt>Student ID</dt>
            <dd>{application.studentId}</dd>
          </div>
          <div>
            <dt>Job</dt>
            <dd>{application.jobTitle || "Not provided"}</dd>
          </div>
          <div>
            <dt>Job ID</dt>
            <dd>{application.jobId}</dd>
          </div>
          <div>
            <dt>Company</dt>
            <dd>{application.companyName || `Company #${application.companyId}`}</dd>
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

        {["PENDING", "APPLIED"].includes(application.status) && (
          <div className="company-review-actions">
            <button
              className="button button-primary"
              disabled={updatingStatus !== ""}
              onClick={() => handleReview("SHORTLISTED")}
              type="button"
            >
              {updatingStatus === "SHORTLISTED" ? "Updating..." : "Shortlist applicant"}
            </button>
            <button
              className="button button-quiet company-reject-button"
              disabled={updatingStatus !== ""}
              onClick={() => handleReview("REJECTED")}
              type="button"
            >
              {updatingStatus === "REJECTED" ? "Updating..." : "Reject applicant"}
            </button>
          </div>
        )}
        {reviewError && (
          <p className="student-inline-message student-inline-error" role="alert">{reviewError}</p>
        )}
        {reviewMessage && (
          <p className="student-inline-message student-inline-success" role="status">{reviewMessage}</p>
        )}
      </section>
    </div>
  );
}
