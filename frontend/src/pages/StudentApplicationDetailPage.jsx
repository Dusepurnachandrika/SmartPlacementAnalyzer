import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { getApplicationById, withdrawApplication } from "../api/apiClient.js";

function formatDateTime(value) {
  if (!value) {
    return "Not provided";
  }
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : date.toLocaleString();
}

export default function StudentApplicationDetailPage() {
  const { applicationId } = useParams();
  const [application, setApplication] = useState(null);
  const [loadError, setLoadError] = useState("");
  const [withdrawError, setWithdrawError] = useState("");
  const [isLoading, setIsLoading] = useState(true);
  const [isWithdrawing, setIsWithdrawing] = useState(false);
  const [withdrawn, setWithdrawn] = useState(false);
  const [loadAttempt, setLoadAttempt] = useState(0);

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
          setWithdrawn(response.status === "WITHDRAWN");
          setWithdrawError("");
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

  async function handleWithdraw() {
    if (!application || !["PENDING", "APPLIED"].includes(application.status) || isWithdrawing) {
      return;
    }

    setIsWithdrawing(true);
    setWithdrawError("");
    try {
      const response = await withdrawApplication(application.applicationId);
      if (!response || response.status !== "WITHDRAWN") {
        throw new Error("The server did not confirm the application withdrawal.");
      }
      setApplication(response);
      setWithdrawn(true);
    } catch (error) {
      setWithdrawError(error.message || "Unable to withdraw this application.");
    } finally {
      setIsWithdrawing(false);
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
          <p>{loadError || "This application was not found."}</p>
          <div className="student-detail-actions">
            <Link className="button button-quiet" to="/student/applications">Back to applications</Link>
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
      <Link className="student-back-link" to="/student/applications">&larr; Back to applications</Link>
      <header className="student-feature-heading">
        <div>
          <p className="eyebrow">Application details</p>
          <h1>{application.jobTitle || (application.jobId ? `Job #${application.jobId}` : "External opportunity")}</h1>
          <p>{application.companyName || (application.companyId ? `Company #${application.companyId}` : "External opportunity")}</p>
        </div>
        <span className={`student-application-status student-application-status-${application.status?.toLowerCase()}`}>
          {application.status?.replaceAll("_", " ") || "Status unavailable"}
        </span>
      </header>

      <section className="student-feature-panel student-application-detail-panel" aria-labelledby="application-details-title">
        <div className="student-feature-panel-heading">
          <div>
            <p className="eyebrow">Your submission</p>
            <h2 id="application-details-title">Application information</h2>
          </div>
        </div>
        <dl className="student-job-detail-grid">
          <div>
            <dt>Application ID</dt>
            <dd>{application.applicationId}</dd>
          </div>
          <div>
            <dt>Job</dt>
            <dd>
              {application.jobId
                ? <Link to={`/student/jobs/${application.jobId}`}>{application.jobTitle || `Job #${application.jobId}`}</Link>
                : application.applicationUrl
                  ? <a href={application.applicationUrl} rel="noopener noreferrer" target="_blank">{application.jobTitle || "Open original listing"}</a>
                  : application.jobTitle || "External opportunity"}
            </dd>
          </div>
          <div>
            <dt>Company</dt>
            <dd>{application.companyName || `Company #${application.companyId}`}</dd>
          </div>
          <div>
            <dt>Current status</dt>
            <dd>{application.status?.replaceAll("_", " ") || "Status unavailable"}</dd>
          </div>
          <div>
            <dt>Applied</dt>
            <dd>{formatDateTime(application.appliedAt)}</dd>
          </div>
          <div>
            <dt>Last updated</dt>
            <dd>{formatDateTime(application.updatedAt)}</dd>
          </div>
          <div>
            <dt>Source</dt>
            <dd>{application.source?.replaceAll("_", " ") || "Not specified"}</dd>
          </div>
          <div>
            <dt>Follow-up</dt>
            <dd>{application.followUpDate || "Not set"}</dd>
          </div>
          <div>
            <dt>Notes</dt>
            <dd>{application.notes || "No notes"}</dd>
          </div>
        </dl>

        {["PENDING", "APPLIED"].includes(application.status) && (
          <div className="student-detail-actions">
            <button
              className="button button-quiet application-withdraw-button"
              disabled={isWithdrawing}
              onClick={handleWithdraw}
              type="button"
            >
              {isWithdrawing ? "Withdrawing..." : withdrawError ? "Retry withdrawal" : "Withdraw application"}
            </button>
          </div>
        )}
        {withdrawError && (
          <p className="student-inline-message student-inline-error" role="alert">
            {withdrawError}
          </p>
        )}
        {withdrawn && (
          <p className="student-inline-message student-inline-success" role="status">
            This application has been withdrawn.
          </p>
        )}
      </section>
    </div>
  );
}
