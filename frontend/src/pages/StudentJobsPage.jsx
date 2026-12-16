import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import PageNavigation from "../components/PageNavigation.jsx";
import { getJobsPage } from "../api/apiClient.js";

const PAGE_SIZE = 10;

function formatDate(value) {
  if (!value) {
    return "Not provided";
  }
  const date = new Date(`${value.slice(0, 10)}T12:00:00`);
  return Number.isNaN(date.getTime()) ? value : date.toLocaleDateString();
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

export default function StudentJobsPage() {
  const [page, setPage] = useState(0);
  const [result, setResult] = useState(null);
  const [errorMessage, setErrorMessage] = useState("");
  const [isLoading, setIsLoading] = useState(true);
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    setIsLoading(true);
    setErrorMessage("");

    getJobsPage(page, PAGE_SIZE, { signal: controller.signal })
      .then((response) => {
        if (!validPageResponse(response)) {
          throw new Error("The server returned an invalid jobs page.");
        }
        if (!controller.signal.aborted) {
          setResult(response);
        }
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setResult(null);
          setErrorMessage(error.message || "Unable to load jobs.");
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) {
          setIsLoading(false);
        }
      });

    return () => controller.abort();
  }, [page, attempt]);

  return (
    <div className="student-feature-page">
      <header className="student-feature-heading">
        <div>
          <p className="eyebrow">Student workspace</p>
          <h1>Browse jobs</h1>
          <p>Explore opportunities and open a listing to review the details or apply.</p>
        </div>
        {result && <span className="student-panel-count">{result.totalElements} jobs</span>}
      </header>

      {isLoading ? (
        <div className="student-page-loading" role="status" aria-live="polite">
          <span className="student-loading-indicator" aria-hidden="true" />
          <span>Loading jobs...</span>
        </div>
      ) : errorMessage ? (
        <section className="student-page-state student-page-error" role="alert">
          <div className="student-dashboard-state-icon" aria-hidden="true">!</div>
          <div>
            <p className="eyebrow">Jobs unavailable</p>
            <h2>We could not load jobs</h2>
            <p>{errorMessage}</p>
            <button
              className="button button-primary student-retry-button"
              onClick={() => setAttempt((current) => current + 1)}
              type="button"
            >
              Try again
            </button>
          </div>
        </section>
      ) : result.content.length === 0 ? (
        <section className="student-feature-empty" aria-label="No jobs found">
          <span className="student-empty-mark" aria-hidden="true">+</span>
          <div>
            <h2>No jobs found</h2>
            <p>There are no job listings available on this page.</p>
          </div>
        </section>
      ) : (
        <>
          <section className="student-job-listing-grid" aria-label="Job listings">
            {result.content.map((job) => (
              <article className="student-job-listing-card" key={job.id}>
                <div className="student-job-listing-heading">
                  <div>
                    <p className="eyebrow">
                      {job.opportunityType || job.jobType?.replaceAll("_", " ") || "Opportunity"}
                    </p>
                    <h2>{job.title}</h2>
                    <p>Company #{job.companyId} · {job.location}</p>
                  </div>
                  <span className={`student-job-status student-job-status-${job.status?.toLowerCase()}`}>
                    {job.status?.replaceAll("_", " ") || "Status unavailable"}
                  </span>
                </div>
                <p className="student-job-listing-description">
                  {job.description || "No description provided."}
                </p>
                <div className="student-job-listing-meta">
                  <span>Company type: {(job.companyCategory || "UNKNOWN").replaceAll("_", " ")}</span>
                  <span>Work mode: {job.workMode?.replaceAll("_", " ") || "Not specified"}</span>
                  <span>Minimum CGPA: {job.minimumCgpa ?? "Not specified"}</span>
                  <span>Apply by: {formatDate(job.applicationDeadline)}</span>
                  {job.opportunityType === "INTERNSHIP" && (
                    <>
                      <span>Duration: {job.internshipDuration || "Not provided"}</span>
                      <span>Stipend: {job.stipendAmount == null ? "Not provided" : `${job.stipendAmount} ${job.stipendCurrency || ""}`.trim()}</span>
                      <span>Skills: {job.requiredSkills || "Not specified"}</span>
                    </>
                  )}
                </div>
                <Link className="button button-secondary student-job-details-link" to={`/student/jobs/${job.id}`}>
                  View job details
                </Link>
              </article>
            ))}
          </section>
          <PageNavigation
            hasNext={result.hasNext}
            hasPrevious={result.hasPrevious}
            label="Jobs pagination"
            onPageChange={setPage}
            page={result.page}
            totalPages={result.totalPages}
          />
        </>
      )}
    </div>
  );
}
