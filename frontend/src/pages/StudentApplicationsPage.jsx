import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import PageNavigation from "../components/PageNavigation.jsx";
import {
  getApplicationsPage,
  getStudentApplicationHistory,
  trackExternalApplication,
  updateApplicationDetails,
  updateApplicationStatus,
  withdrawApplication,
} from "../api/apiClient.js";

const APPLICATION_PAGE_SIZE = 10;
const HISTORY_PAGE_SIZE = 20;
const TRACKER_STATUSES = [
  "APPLIED",
  "ASSESSMENT",
  "INTERVIEW",
  "SHORTLISTED",
  "REJECTED",
  "OFFER",
];
const EXTERNAL_SOURCES = [
  ["NAUKRI", "Naukri"],
  ["LINKEDIN", "LinkedIn Jobs"],
  ["INDEED", "Indeed"],
  ["FOUNDIT", "Foundit"],
  ["GLASSDOOR", "Glassdoor"],
  ["INTERNSHALA", "Internshala"],
  ["WELLFOUND", "Wellfound"],
  ["CUTSHORT", "Cutshort"],
  ["TIMESJOBS", "TimesJobs"],
  ["SHINE", "Shine"],
  ["OTHER", "Other"],
];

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
  const [statusFilter, setStatusFilter] = useState("");
  const [sourceFilter, setSourceFilter] = useState("");
  const [externalForm, setExternalForm] = useState({
    companyName: "",
    jobTitle: "",
    source: "LINKEDIN",
    applicationUrl: "",
    appliedDate: new Date().toISOString().slice(0, 10),
    notes: "",
    followUpDate: "",
  });
  const [trackingError, setTrackingError] = useState("");
  const [isTracking, setIsTracking] = useState(false);
  const [updatingStatusId, setUpdatingStatusId] = useState(null);
  const [savingDetailsId, setSavingDetailsId] = useState(null);
  const [trackerActionErrors, setTrackerActionErrors] = useState({});

  useEffect(() => {
    const controller = new AbortController();
    setIsLoadingApplications(true);
    setApplicationsError("");

    getApplicationsPage(applicationsPageNumber, APPLICATION_PAGE_SIZE, {
      signal: controller.signal,
      status: statusFilter || undefined,
      source: sourceFilter || undefined,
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
  }, [applicationsPageNumber, applicationsAttempt, statusFilter, sourceFilter]);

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
    if (!["PENDING", "APPLIED"].includes(application.status) || withdrawingId !== null) {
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

  async function handleTrackExternal(event) {
    event.preventDefault();
    setTrackingError("");
    setIsTracking(true);
    try {
      await trackExternalApplication({
        ...externalForm,
        companyName: externalForm.companyName.trim(),
        jobTitle: externalForm.jobTitle.trim(),
        applicationUrl: externalForm.applicationUrl.trim(),
        appliedDate: externalForm.appliedDate || null,
        notes: externalForm.notes.trim() || null,
        followUpDate: externalForm.followUpDate || null,
      });
      setExternalForm({
        companyName: "",
        jobTitle: "",
        source: "LINKEDIN",
        applicationUrl: "",
        appliedDate: new Date().toISOString().slice(0, 10),
        notes: "",
        followUpDate: "",
      });
      setApplicationsPageNumber(0);
      setApplicationsAttempt((current) => current + 1);
      setHistoryPageNumber(0);
      setHistoryAttempt((current) => current + 1);
    } catch (error) {
      setTrackingError(error.message || "Unable to add this external application.");
    } finally {
      setIsTracking(false);
    }
  }

  async function handleStatusChange(application, status) {
    setUpdatingStatusId(application.applicationId);
    setTrackerActionErrors((current) => ({ ...current, [application.applicationId]: "" }));
    try {
      const response = await updateApplicationStatus(application.applicationId, status);
      setApplicationsPage((current) => current && ({
        ...current,
        content: current.content.map((item) =>
          item.applicationId === application.applicationId ? response : item
        ),
      }));
      setApplicationsAttempt((current) => current + 1);
      setHistoryPageNumber(0);
      setHistoryAttempt((current) => current + 1);
    } catch (error) {
      setTrackerActionErrors((current) => ({
        ...current,
        [application.applicationId]: error.message || "Unable to update application status.",
      }));
      setApplicationsAttempt((current) => current + 1);
    } finally {
      setUpdatingStatusId(null);
    }
  }

  async function handleDetailsSave(event, application) {
    event.preventDefault();
    const formData = new FormData(event.currentTarget);
    setSavingDetailsId(application.applicationId);
    setTrackerActionErrors((current) => ({ ...current, [application.applicationId]: "" }));
    try {
      const response = await updateApplicationDetails(application.applicationId, {
        notes: String(formData.get("notes") || "").trim() || null,
        followUpDate: String(formData.get("followUpDate") || "") || null,
      });
      setApplicationsPage((current) => current && ({
        ...current,
        content: current.content.map((item) =>
          item.applicationId === application.applicationId ? response : item
        ),
      }));
      setHistoryAttempt((current) => current + 1);
    } catch (error) {
      setTrackerActionErrors((current) => ({
        ...current,
        [application.applicationId]: error.message || "Unable to save application notes.",
      }));
    } finally {
      setSavingDetailsId(null);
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

      <section className="student-feature-panel application-tracker-form" aria-labelledby="external-tracker-title">
        <div className="student-feature-panel-heading">
          <div>
            <p className="eyebrow">External applications</p>
            <h2 id="external-tracker-title">Track an application you submitted elsewhere</h2>
          </div>
        </div>
        <p>Apply on the original platform first, then save the listing here. Never enter an external account password.</p>
        {trackingError && <p className="student-inline-message student-inline-error" role="alert">{trackingError}</p>}
        <form className="company-job-form" onSubmit={handleTrackExternal}>
          <label>
            Company
            <input maxLength={150} onChange={(event) => setExternalForm((form) => ({ ...form, companyName: event.target.value }))} required value={externalForm.companyName} />
          </label>
          <label>
            Job or internship title
            <input maxLength={200} onChange={(event) => setExternalForm((form) => ({ ...form, jobTitle: event.target.value }))} required value={externalForm.jobTitle} />
          </label>
          <label>
            Platform
            <select onChange={(event) => setExternalForm((form) => ({ ...form, source: event.target.value }))} value={externalForm.source}>
              {EXTERNAL_SOURCES.map(([value, label]) => <option key={value} value={value}>{label}</option>)}
            </select>
          </label>
          <label>
            Listing URL
            <input maxLength={2048} pattern="https://.*" placeholder="https://..." required type="url" onChange={(event) => setExternalForm((form) => ({ ...form, applicationUrl: event.target.value }))} value={externalForm.applicationUrl} />
          </label>
          <label>
            Application date
            <input onChange={(event) => setExternalForm((form) => ({ ...form, appliedDate: event.target.value }))} required type="date" value={externalForm.appliedDate} />
          </label>
          <label>
            Follow-up date
            <input onChange={(event) => setExternalForm((form) => ({ ...form, followUpDate: event.target.value }))} type="date" value={externalForm.followUpDate} />
          </label>
          <label className="company-job-form-wide">
            Notes
            <textarea maxLength={5000} onChange={(event) => setExternalForm((form) => ({ ...form, notes: event.target.value }))} rows={3} value={externalForm.notes} />
          </label>
          <div className="company-job-form-actions company-job-form-wide">
            <button className="button button-primary" disabled={isTracking} type="submit">
              {isTracking ? "Saving..." : "Add to my applications"}
            </button>
          </div>
        </form>
      </section>

      <section className="student-feature-panel application-list-panel" aria-labelledby="applications-title">
        <div className="student-feature-panel-heading">
          <div>
            <p className="eyebrow">Your submissions</p>
            <h2 id="applications-title">Applications</h2>
          </div>
          <div className="job-finder-fields application-tracker-filters">
            <label className="job-finder-field">
              Status
              <select onChange={(event) => { setApplicationsPageNumber(0); setStatusFilter(event.target.value); }} value={statusFilter}>
                <option value="">All statuses</option>
                {TRACKER_STATUSES.map((status) => <option key={status} value={status}>{formatStatus(status)}</option>)}
                <option value="PENDING">Pending (legacy)</option>
                <option value="WITHDRAWN">Withdrawn</option>
              </select>
            </label>
            <label className="job-finder-field">
              Source
              <select onChange={(event) => { setApplicationsPageNumber(0); setSourceFilter(event.target.value); }} value={sourceFilter}>
                <option value="">All sources</option>
                <option value="INTERNAL">SmartPlacement</option>
                {EXTERNAL_SOURCES.map(([value, label]) => <option key={value} value={value}>{label}</option>)}
              </select>
            </label>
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
              <p>Internal applications and external applications you track will appear here.</p>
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
                      <p className="student-muted-caption">
                        {application.source === "INTERNAL" ? "SmartPlacement" : formatStatus(application.source)}
                        {application.opportunityType ? ` · ${formatStatus(application.opportunityType)}` : ""}
                      </p>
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
                    <div>
                      <dt>Follow-up</dt>
                      <dd>{application.followUpDate || "Not set"}</dd>
                    </div>
                  </dl>
                  {application.applicationUrl && (
                    <p><a href={application.applicationUrl} rel="noopener noreferrer" target="_blank">Open original listing</a></p>
                  )}
                  <label className="application-status-control">
                    Update status
                    <select
                      disabled={updatingStatusId === application.applicationId}
                      onChange={(event) => handleStatusChange(application, event.target.value)}
                      value={TRACKER_STATUSES.includes(application.status) ? application.status : ""}
                    >
                      {!TRACKER_STATUSES.includes(application.status) && (
                        <option disabled value="">{formatStatus(application.status)}</option>
                      )}
                      {TRACKER_STATUSES.map((status) => <option key={status} value={status}>{formatStatus(status)}</option>)}
                    </select>
                  </label>
                  <form className="application-tracker-details" onSubmit={(event) => handleDetailsSave(event, application)}>
                    <label>
                      Notes
                      <textarea defaultValue={application.notes || ""} maxLength={5000} name="notes" rows={2} />
                    </label>
                    <label>
                      Follow-up date
                      <input defaultValue={application.followUpDate || ""} name="followUpDate" type="date" />
                    </label>
                    <button className="button button-quiet" disabled={savingDetailsId === application.applicationId} type="submit">
                      {savingDetailsId === application.applicationId ? "Saving..." : "Save notes"}
                    </button>
                  </form>
                  <div className="student-application-actions">
                    <Link
                      className="button button-secondary"
                      to={`/student/applications/${application.applicationId}`}
                    >
                      View application
                    </Link>
                    {["PENDING", "APPLIED"].includes(application.status) && (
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
                  {trackerActionErrors[application.applicationId] && (
                    <p className="student-inline-message student-inline-error" role="alert">
                      {trackerActionErrors[application.applicationId]}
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
                      <p>{entry.companyName || (entry.companyId ? `Company #${entry.companyId}` : "External opportunity")}</p>
                      {entry.source !== "INTERNAL" && entry.applicationUrl && (
                        <a href={entry.applicationUrl} rel="noopener noreferrer" target="_blank">Original listing</a>
                      )}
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
