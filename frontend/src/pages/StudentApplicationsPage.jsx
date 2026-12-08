import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import PageNavigation from "../components/PageNavigation.jsx";
import {
  getApplicationsPage,
  getStudentApplicationHistory,
  withdrawApplication,
} from "../api/apiClient.js";

const APPLICATION_PAGE_SIZE = 10;
const HISTORY_PAGE_SIZE = 20;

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

function validHistoryResponse(response) {
  return validPageResponse(response) &&
    response.content.every((entry) =>
      typeof entry?.applicationId === "number" &&
      Array.isArray(entry.statusHistory)
    );
}

export default function StudentApplicationsPage() {
  const [applicationsPageNumber, setApplicationsPageNumber] = useState(0);
  const [applicationsPage, setApplicationsPage] = useState(null);
  const [applicationsError, setApplicationsError] = useState("");
  const [isLoadingApplications, setIsLoadingApplications] = useState(true);
  const [applicationsAttempt, setApplicationsAttempt] = useState(0);
  const [historyPageNumber, setHistoryPageNumber] = useState(0);
  const [historyPage, setHistoryPage] = useState(null);
  const [historyError, setHistoryError] = useState("");
  const [isLoadingHistory, setIsLoadingHistory] = useState(true);
  const [historyAttempt, setHistoryAttempt] = useState(0);
  const [withdrawingId, setWithdrawingId] = useState(null);
  const [withdrawErrors, setWithdrawErrors] = useState({});
  const [withdrawnId, setWithdrawnId] = useState(null);

  useEffect(() => {
    const controller = new AbortController();
    setIsLoadingApplications(true);
    setApplicationsError("");

    getApplicationsPage(applicationsPageNumber, APPLICATION_PAGE_SIZE, {
      signal: controller.signal,
    })
      .then((response) => {
        if (!validPageResponse(response)) {
          throw new Error("The server returned an invalid applications page.");
        }
        if (!controller.signal.aborted) {
          setApplicationsPage(response);
          setWithdrawErrors({});
        }
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setApplicationsPage(null);
          setApplicationsError(error.message || "Unable to load your applications.");
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) {
          setIsLoadingApplications(false);
        }
      });

    return () => controller.abort();
  }, [applicationsPageNumber, applicationsAttempt]);

  useEffect(() => {
    const controller = new AbortController();
    setIsLoadingHistory(true);
    setHistoryError("");

    getStudentApplicationHistory(historyPageNumber, HISTORY_PAGE_SIZE, {
      signal: controller.signal,
    })
      .then((response) => {
        if (!validHistoryResponse(response)) {
          throw new Error("The server returned an invalid application history page.");
        }
        if (!controller.signal.aborted) {
          setHistoryPage(response);
        }
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setHistoryPage(null);
          setHistoryError(error.message || "Unable to load application history.");
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) {
          setIsLoadingHistory(false);
        }
      });

    return () => controller.abort();
  }, [historyPageNumber, historyAttempt]);

  async function handleWithdraw(application) {
    if (application.status !== "PENDING" || withdrawingId !== null) {
      return;
    }

    const id = application.applicationId;
    setWithdrawingId(id);
    setWithdrawErrors((current) => ({ ...current, [id]: "" }));
    setWithdrawnId(null);
    try {
      const response = await withdrawApplication(id);
      if (!response || response.status !== "WITHDRAWN") {
        throw new Error("The server did not confirm the application withdrawal.");
      }
      setApplicationsPage((current) => current && ({
        ...current,
        content: current.content.map((item) =>
          item.applicationId === id ? response : item
        ),
      }));
      setWithdrawnId(id);
      setHistoryPageNumber(0);
      setHistoryAttempt((current) => current + 1);
    } catch (error) {
      setWithdrawErrors((current) => ({
        ...current,
        [id]: error.message || "Unable to withdraw this application.",
      }));
    } finally {
      setWithdrawingId(null);
    }
  }

  return (
    <div className="student-feature-page">
      <header className="student-feature-heading">
        <div>
          <p className="eyebrow">Student workspace</p>
          <h1>My applications</h1>
          <p>Review your application status, dates, and status transition history.</p>
        </div>
        {applicationsPage && (
          <span className="student-panel-count">{applicationsPage.totalElements} applications</span>
        )}
      </header>

      <section className="student-feature-panel application-list-panel" aria-labelledby="applications-title">
        <div className="student-feature-panel-heading">
          <div>
            <p className="eyebrow">Your submissions</p>
            <h2 id="applications-title">Applications</h2>
          </div>
        </div>
        {isLoadingApplications ? (
          <div className="student-page-loading" role="status" aria-live="polite">
            <span className="student-loading-indicator" aria-hidden="true" />
            <span>Loading your applications...</span>
          </div>
        ) : applicationsError ? (
          <div className="student-inline-alert" role="alert">
            <span>{applicationsError}</span>
            <button
              className="button button-quiet"
              onClick={() => setApplicationsAttempt((current) => current + 1)}
              type="button"
            >
              Retry
            </button>
          </div>
        ) : applicationsPage.content.length === 0 ? (
          <div className="student-feature-empty">
            <span className="student-empty-mark" aria-hidden="true">+</span>
            <div>
              <h3>No applications yet</h3>
              <p>Applications you submit for jobs will appear here.</p>
              <Link className="button button-secondary" to="/student/jobs">Browse jobs</Link>
            </div>
          </div>
        ) : (
          <>
            <div className="student-application-list">
              {applicationsPage.content.map((application) => (
                <article className="student-application-card" key={application.applicationId}>
                  <div className="student-application-card-heading">
                    <div>
                      <p className="eyebrow">{application.companyName || `Company #${application.companyId}`}</p>
                      <h3>{application.jobTitle || `Job #${application.jobId}`}</h3>
                    </div>
                    <span className={`student-application-status student-application-status-${application.status?.toLowerCase()}`}>
                      {formatStatus(application.status)}
                    </span>
                  </div>
                  <dl className="student-application-dates">
                    <div>
                      <dt>Applied</dt>
                      <dd>{formatDateTime(application.appliedAt)}</dd>
                    </div>
                    <div>
                      <dt>Last updated</dt>
                      <dd>{formatDateTime(application.updatedAt)}</dd>
                    </div>
                  </dl>
                  <div className="student-application-actions">
                    <Link
                      className="button button-secondary"
                      to={`/student/applications/${application.applicationId}`}
                    >
                      View application
                    </Link>
                    {application.status === "PENDING" && (
                      <button
                        className="button button-quiet application-withdraw-button"
                        disabled={withdrawingId !== null}
                        onClick={() => handleWithdraw(application)}
                        type="button"
                      >
                        {withdrawingId === application.applicationId ? "Withdrawing..." : "Withdraw"}
                      </button>
                    )}
                  </div>
                  {withdrawErrors[application.applicationId] && (
                    <p className="student-inline-message student-inline-error" role="alert">
                      {withdrawErrors[application.applicationId]}
                    </p>
                  )}
                  {withdrawnId === application.applicationId && (
                    <p className="student-inline-message student-inline-success" role="status">
                      Application withdrawn.
                    </p>
                  )}
                </article>
              ))}
            </div>
            <PageNavigation
              hasNext={applicationsPage.hasNext}
              hasPrevious={applicationsPage.hasPrevious}
              label="Applications pagination"
              onPageChange={setApplicationsPageNumber}
              page={applicationsPage.page}
              totalPages={applicationsPage.totalPages}
            />
          </>
        )}
      </section>

      <section className="student-feature-panel application-history-panel" aria-labelledby="application-history-title">
        <div className="student-feature-panel-heading">
          <div>
            <p className="eyebrow">Status transitions</p>
            <h2 id="application-history-title">Application history</h2>
          </div>
        </div>
        {isLoadingHistory ? (
          <div className="student-page-loading" role="status" aria-live="polite">
            <span className="student-loading-indicator" aria-hidden="true" />
            <span>Loading application history...</span>
          </div>
        ) : historyError ? (
          <div className="student-inline-alert" role="alert">
            <span>{historyError}</span>
            <button
              className="button button-quiet"
              onClick={() => setHistoryAttempt((current) => current + 1)}
              type="button"
            >
              Retry
            </button>
          </div>
        ) : historyPage.content.length === 0 ? (
          <p className="student-section-empty">No application history is available yet.</p>
        ) : (
          <>
            {historyPage.legacyTransitionsMayBeMissing && (
              <p className="student-history-notice">
                Some older status transitions may not be included in this history.
              </p>
            )}
            <div className="student-history-list">
              {historyPage.content.map((entry) => (
                <article className="student-history-application" key={entry.applicationId}>
                  <div className="student-history-application-heading">
                    <div>
                      <h3>{entry.jobTitle || `Job #${entry.jobId}`}</h3>
                      <p>{entry.companyName || `Company #${entry.companyId}`}</p>
                    </div>
                    <span className={`student-application-status student-application-status-${entry.currentStatus?.toLowerCase()}`}>
                      {formatStatus(entry.currentStatus)}
                    </span>
                  </div>
                  {entry.statusHistory.length > 0 ? (
                    <ol className="student-status-transition-list">
                      {entry.statusHistory.map((transition, index) => (
                        <li key={`${transition.changedAt}-${transition.toStatus}-${index}`}>
                          <span className="student-transition-dot" aria-hidden="true" />
                          <div>
                            <strong>
                              {transition.fromStatus
                                ? `${formatStatus(transition.fromStatus)} → ${formatStatus(transition.toStatus)}`
                                : `Application submitted · ${formatStatus(transition.toStatus)}`}
                            </strong>
                            <time dateTime={transition.changedAt}>
                              {formatDateTime(transition.changedAt)}
                            </time>
                          </div>
                        </li>
                      ))}
                    </ol>
                  ) : (
                    <p className="student-muted-caption">No status transitions are recorded for this application.</p>
                  )}
                </article>
              ))}
            </div>
            <PageNavigation
              hasNext={historyPage.hasNext}
              hasPrevious={historyPage.hasPrevious}
              label="Application history pagination"
              onPageChange={setHistoryPageNumber}
              page={historyPage.page}
              totalPages={historyPage.totalPages}
            />
          </>
        )}
      </section>
    </div>
  );
}
