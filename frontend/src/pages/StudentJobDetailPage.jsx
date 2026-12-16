import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import {
  applyForJob,
  getCompanyById,
  getJobById,
} from "../api/apiClient.js";

function formatDate(value) {
  if (!value) {
    return "Not provided";
  }
  const date = new Date(`${value.slice(0, 10)}T12:00:00`);
  return Number.isNaN(date.getTime()) ? value : date.toLocaleDateString();
}

function formatAmount(value) {
  const amount = Number(value);
  return value == null || !Number.isFinite(amount) ? null : amount.toLocaleString();
}

export default function StudentJobDetailPage() {
  const { jobId } = useParams();
  const [job, setJob] = useState(null);
  const [company, setCompany] = useState(null);
  const [jobError, setJobError] = useState("");
  const [companyError, setCompanyError] = useState("");
  const [applyError, setApplyError] = useState("");
  const [isLoading, setIsLoading] = useState(true);
  const [isLoadingCompany, setIsLoadingCompany] = useState(false);
  const [isApplying, setIsApplying] = useState(false);
  const [application, setApplication] = useState(null);
  const [alreadyApplied, setAlreadyApplied] = useState(false);
  const [jobAttempt, setJobAttempt] = useState(0);
  const [companyAttempt, setCompanyAttempt] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    setIsLoading(true);
    setJobError("");

    if (!/^[1-9]\d*$/.test(jobId ?? "")) {
      setJob(null);
      setJobError("This job ID is invalid.");
      setIsLoading(false);
      return () => controller.abort();
    }

    getJobById(jobId, { signal: controller.signal })
      .then((response) => {
        if (!response || String(response.id) !== jobId) {
          throw new Error("The server returned an invalid job detail.");
        }
        if (!controller.signal.aborted) {
          setJob(response);
          setCompany(null);
          setCompanyError("");
          setApplication(null);
          setAlreadyApplied(false);
          setApplyError("");
        }
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setJob(null);
          setJobError(error.message || "Unable to load this job.");
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) {
          setIsLoading(false);
        }
      });

    return () => controller.abort();
  }, [jobId, jobAttempt]);

  useEffect(() => {
    if (!job?.companyId) {
      setCompany(null);
      setIsLoadingCompany(false);
      return undefined;
    }

    const controller = new AbortController();
    setIsLoadingCompany(true);
    setCompanyError("");

    getCompanyById(job.companyId, { signal: controller.signal })
      .then((response) => {
        if (!response || String(response.id) !== String(job.companyId)) {
          throw new Error("The server returned invalid company details.");
        }
        if (!controller.signal.aborted) {
          setCompany(response);
        }
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setCompany(null);
          setCompanyError(error.message || "Unable to load company details.");
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) {
          setIsLoadingCompany(false);
        }
      });

    return () => controller.abort();
  }, [job?.companyId, companyAttempt]);

  async function handleApply() {
    if (!job || job.status !== "OPEN" || isApplying || alreadyApplied || application) {
      return;
    }

    setIsApplying(true);
    setApplyError("");
    try {
      const response = await applyForJob(job.id);
      if (!response || typeof response.applicationId !== "number") {
        throw new Error("The server returned an invalid application response.");
      }
      setApplication(response);
    } catch (error) {
      const message = error.message || "Unable to submit your application.";
      if (error.status === 409 && message.toLowerCase().includes("already applied")) {
        setAlreadyApplied(true);
      }
      setApplyError(message);
    } finally {
      setIsApplying(false);
    }
  }

  if (isLoading) {
    return (
      <div className="student-page-loading" role="status" aria-live="polite">
        <span className="student-loading-indicator" aria-hidden="true" />
        <span>Loading job details...</span>
      </div>
    );
  }

  if (jobError || !job) {
    return (
      <section className="student-page-state student-page-error" role="alert">
        <div className="student-dashboard-state-icon" aria-hidden="true">!</div>
        <div>
          <p className="eyebrow">Job unavailable</p>
          <h1>We could not load this job</h1>
          <p>{jobError || "This job was not found."}</p>
          <div className="student-detail-actions">
            <Link className="button button-quiet" to="/student/jobs">Back to jobs</Link>
            <button
              className="button button-primary"
              onClick={() => setJobAttempt((current) => current + 1)}
              type="button"
            >
              Try again
            </button>
          </div>
        </div>
      </section>
    );
  }

  const salaryMin = formatAmount(job.salaryMin);
  const salaryMax = formatAmount(job.salaryMax);
  const salaryRange = salaryMin && salaryMax
    ? `${salaryMin} - ${salaryMax}`
    : salaryMin || salaryMax || "Not provided";

  return (
    <div className="student-feature-page">
      <Link className="student-back-link" to="/student/jobs">&larr; Back to jobs</Link>
      <header className="student-feature-heading">
        <div>
          <p className="eyebrow">{job.opportunityType || job.jobType?.replaceAll("_", " ") || "Opportunity"}</p>
          <h1>{job.title}</h1>
          <p>
            {company?.companyName ?? `Company #${job.companyId}`}
            {job.location ? ` · ${job.location}` : ""}
          </p>
        </div>
        <span className={`student-job-status student-job-status-${job.status?.toLowerCase()}`}>
          {job.status?.replaceAll("_", " ") || "Status unavailable"}
        </span>
      </header>

      {companyError && (
        <div className="student-inline-alert" role="alert">
          <span>{companyError}</span>
          <button
            className="button button-quiet"
            onClick={() => setCompanyAttempt((current) => current + 1)}
            type="button"
          >
            Retry company details
          </button>
        </div>
      )}
      {!companyError && isLoadingCompany && (
        <p className="student-muted-caption" role="status">Loading company details...</p>
      )}

      <div className="student-job-detail-layout">
        <section className="student-feature-panel" aria-labelledby="job-description-title">
          <div className="student-feature-panel-heading">
            <div>
              <p className="eyebrow">Opportunity details</p>
              <h2 id="job-description-title">About this role</h2>
            </div>
          </div>
          <p className="student-job-full-description">
            {job.description || "No job description was provided."}
          </p>
          <dl className="student-job-detail-grid">
            <div>
              <dt>Location</dt>
              <dd>{job.location || "Not provided"}</dd>
            </div>
            <div>
              <dt>Required skills</dt>
              <dd>{job.requiredSkills || "Not specified"}</dd>
            </div>
            <div>
              <dt>Minimum CGPA</dt>
              <dd>{job.minimumCgpa ?? "Not specified"}</dd>
            </div>
            <div>
              <dt>Salary range</dt>
              <dd>{salaryRange}</dd>
            </div>
            <div>
              <dt>Application deadline</dt>
              <dd>{formatDate(job.applicationDeadline)}</dd>
            </div>
            <div>
              <dt>Job type</dt>
              <dd>{job.jobType?.replaceAll("_", " ") || "Not provided"}</dd>
            </div>
            <div>
              <dt>Work mode</dt>
              <dd>{job.workMode?.replaceAll("_", " ") || "Not specified"}</dd>
            </div>
            <div>
              <dt>Experience</dt>
              <dd>{job.experienceRequirement?.replaceAll("_", " ") || "Any experience"}</dd>
            </div>
            {job.opportunityType === "INTERNSHIP" && (
              <>
                <div>
                  <dt>Internship duration</dt>
                  <dd>{job.internshipDuration || "Not provided"}</dd>
                </div>
                <div>
                  <dt>Stipend</dt>
                  <dd>
                    {job.stipendAmount == null
                      ? "Not provided"
                      : `${job.stipendAmount} ${job.stipendCurrency || ""}`.trim()}
                  </dd>
                </div>
                <div>
                  <dt>Eligibility</dt>
                  <dd>{job.eligibility || "Not provided"}</dd>
                </div>
              </>
            )}
          </dl>
          {(salaryMin || salaryMax) && (
            <p className="student-muted-caption">
              Salary values are shown as returned; the API does not specify a currency unit.
            </p>
          )}
        </section>

        <aside className="student-feature-panel student-job-apply-panel" aria-labelledby="company-detail-title">
          <div>
            <p className="eyebrow">Company</p>
            <h2 id="company-detail-title">{company?.companyName ?? `Company #${job.companyId}`}</h2>
            {company?.industry && <p className="student-company-industry">{company.industry}</p>}
            <p className="student-company-industry">
              Company type: {(company?.companyCategory || job.companyCategory || "UNKNOWN").replaceAll("_", " ")}
            </p>
            {company?.description && <p className="student-company-description">{company.description}</p>}
          </div>
          {company?.location && (
            <p className="student-company-location">{company.location}</p>
          )}

          {application ? (
            <div className="student-application-success" role="status">
              <strong>Application submitted</strong>
              <span>Your application is now {application.status?.replaceAll("_", " ") || "pending"}.</span>
              <Link className="button button-secondary" to="/student/applications">
                View my applications
              </Link>
            </div>
          ) : alreadyApplied ? (
            <div className="student-inline-alert" role="alert">
              <span>{applyError}</span>
              <Link className="button button-secondary" to="/student/applications">
                View my applications
              </Link>
            </div>
          ) : (
            <div className="student-apply-actions">
              {applyError && (
                <p className="student-inline-message student-inline-error" role="alert">
                  {applyError}
                </p>
              )}
              {job.status === "OPEN" ? (
                <button
                  className="button button-primary"
                  disabled={isApplying}
                  onClick={handleApply}
                  type="button"
                >
                  {isApplying ? "Submitting..." : applyError ? "Retry application" : "Apply for this job"}
                </button>
              ) : (
                <p className="student-section-empty">Applications are not open for this job.</p>
              )}
            </div>
          )}
        </aside>
      </div>
    </div>
  );
}
