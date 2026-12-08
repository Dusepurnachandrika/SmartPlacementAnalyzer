import { useEffect, useState } from "react";
import { getJobSkillMatch, getOpenJobs } from "../api/apiClient.js";

function formatPercentage(value) {
  const percentage = Number(value);
  return value != null && Number.isFinite(percentage)
    ? `${percentage.toFixed(2)}%`
    : "Not available";
}

function JobListLoading() {
  return (
    <div className="student-page-loading" role="status" aria-live="polite">
      <span className="student-loading-indicator" aria-hidden="true" />
      <span>Loading open jobs...</span>
    </div>
  );
}

function JobMatchResult({ match }) {
  const matchPercentage = Number(match.matchPercentage);
  const progressValue = Number.isFinite(matchPercentage)
    ? Math.min(100, Math.max(0, matchPercentage))
    : 0;
  const matchedSkills = match.matchedSkills ?? [];
  const missingSkills = match.missingSkills ?? [];

  return (
    <div className="student-match-result">
      <div className="student-match-result-heading">
        <div>
          <p className="eyebrow">Your skill alignment</p>
          <h2>{match.jobTitle}</h2>
        </div>
        <strong className="student-match-result-percentage">
          {formatPercentage(match.matchPercentage)}
        </strong>
      </div>

      <progress
        aria-label={`Skill match ${formatPercentage(match.matchPercentage)}`}
        className="student-match-progress"
        max="100"
        value={progressValue}
      />

      <div className="student-match-counts">
        <div>
          <strong>{match.matchedCount}</strong>
          <span>Matched skills</span>
        </div>
        <div>
          <strong>{match.missingCount}</strong>
          <span>Missing skills</span>
        </div>
        <div>
          <strong>{match.totalRequiredSkills}</strong>
          <span>Required skills</span>
        </div>
      </div>

      {match.totalRequiredSkills === 0 && (
        <p className="student-match-note">
          This job does not currently list any required skills.
        </p>
      )}

      <div className="student-match-skill-grid">
        <section aria-labelledby="matched-skills-title">
          <h3 id="matched-skills-title">Matched skills</h3>
          {matchedSkills.length > 0 ? (
            <ul className="student-match-skill-list">
              {matchedSkills.map((skill) => <li key={skill}>{skill}</li>)}
            </ul>
          ) : (
            <p className="student-section-empty">No required skills matched yet.</p>
          )}
        </section>
        <section aria-labelledby="unmatched-skills-title">
          <h3 id="unmatched-skills-title">Skills to develop</h3>
          {missingSkills.length > 0 ? (
            <ul className="student-match-skill-list student-match-skill-list-missing">
              {missingSkills.map((skill) => <li key={skill}>{skill}</li>)}
            </ul>
          ) : (
            <p className="student-section-empty">No missing required skills.</p>
          )}
        </section>
      </div>
    </div>
  );
}

export default function StudentJobMatchingPage() {
  const [jobs, setJobs] = useState([]);
  const [jobsError, setJobsError] = useState("");
  const [isLoadingJobs, setIsLoadingJobs] = useState(true);
  const [jobsAttempt, setJobsAttempt] = useState(0);
  const [selectedJobId, setSelectedJobId] = useState(null);
  const [match, setMatch] = useState(null);
  const [matchError, setMatchError] = useState("");
  const [isLoadingMatch, setIsLoadingMatch] = useState(false);
  const [matchAttempt, setMatchAttempt] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    setIsLoadingJobs(true);
    setJobsError("");

    getOpenJobs({ signal: controller.signal })
      .then((response) => {
        if (!Array.isArray(response)) {
          throw new Error("The server returned an invalid job list.");
        }
        if (!controller.signal.aborted) {
          setJobs(response);
          setSelectedJobId(null);
          setMatch(null);
        }
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setJobsError(error.message || "Unable to load open jobs.");
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) {
          setIsLoadingJobs(false);
        }
      });

    return () => controller.abort();
  }, [jobsAttempt]);

  useEffect(() => {
    if (selectedJobId == null) {
      setMatch(null);
      setMatchError("");
      setIsLoadingMatch(false);
      return undefined;
    }

    const controller = new AbortController();
    setIsLoadingMatch(true);
    setMatchError("");
    setMatch(null);

    getJobSkillMatch(selectedJobId, { signal: controller.signal })
      .then((response) => {
        if (!response || typeof response !== "object") {
          throw new Error("The server returned an invalid job match response.");
        }
        if (!controller.signal.aborted) {
          setMatch(response);
        }
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setMatchError(error.message || "Unable to calculate this job match.");
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) {
          setIsLoadingMatch(false);
        }
      });

    return () => controller.abort();
  }, [selectedJobId, matchAttempt]);

  const selectedJob = jobs.find((job) => job.id === selectedJobId);

  return (
    <div className="student-feature-page">
      <header className="student-feature-heading">
        <div>
          <p className="eyebrow">Student workspace</p>
          <h1>Job skill matching</h1>
          <p>Explore open jobs and compare their requirements with your saved skills.</p>
        </div>
        {!isLoadingJobs && !jobsError && (
          <span className="student-panel-count">{jobs.length} open {jobs.length === 1 ? "job" : "jobs"}</span>
        )}
      </header>

      {isLoadingJobs ? (
        <JobListLoading />
      ) : jobsError ? (
        <section className="student-page-state student-page-error" role="alert">
          <div className="student-dashboard-state-icon" aria-hidden="true">!</div>
          <div>
            <p className="eyebrow">Jobs unavailable</p>
            <h2>We could not load open jobs</h2>
            <p>{jobsError}</p>
            <button
              className="button button-primary student-retry-button"
              onClick={() => setJobsAttempt((current) => current + 1)}
              type="button"
            >
              Try again
            </button>
          </div>
        </section>
      ) : jobs.length === 0 ? (
        <section className="student-feature-empty" aria-label="No open jobs">
          <span className="student-empty-mark" aria-hidden="true">+</span>
          <div>
            <h2>No open jobs found</h2>
            <p>Open jobs will appear here when they are available.</p>
          </div>
        </section>
      ) : (
        <div className="student-job-matching-layout">
          <section className="student-feature-panel student-jobs-panel" aria-labelledby="open-jobs-title">
            <div className="student-feature-panel-heading">
              <div>
                <p className="eyebrow">Available opportunities</p>
                <h2 id="open-jobs-title">Open jobs</h2>
              </div>
            </div>
            <ul className="student-job-list">
              {jobs.map((job) => (
                <li key={job.id}>
                  <article className={`student-job-list-item${selectedJobId === job.id ? " student-job-list-item-selected" : ""}`}>
                    <div className="student-job-list-heading">
                      <div>
                        <h3>{job.title}</h3>
                        <p>{job.location}</p>
                      </div>
                      <span className="student-job-type">{job.jobType}</span>
                    </div>
                    <div className="student-job-list-meta">
                      <span>Company ID {job.companyId}</span>
                      <span>Apply by {job.applicationDeadline}</span>
                    </div>
                    <p className="student-job-required-skills">
                      <strong>Required skills:</strong>{" "}
                      {job.requiredSkills || "Not specified"}
                    </p>
                    <button
                      aria-pressed={selectedJobId === job.id}
                      className="button button-secondary student-view-match"
                      onClick={() => {
                        setSelectedJobId(job.id);
                        setMatchAttempt((current) => current + 1);
                      }}
                      type="button"
                    >
                      {selectedJobId === job.id ? "Refresh skill match" : "View skill match"}
                    </button>
                  </article>
                </li>
              ))}
            </ul>
          </section>

          <section className="student-feature-panel student-match-panel" aria-labelledby="match-panel-title">
            <div className="student-feature-panel-heading">
              <div>
                <p className="eyebrow">Skill comparison</p>
                <h2 id="match-panel-title">
                  {selectedJob ? selectedJob.title : "Select a job"}
                </h2>
              </div>
            </div>
            {selectedJobId == null ? (
              <p className="student-section-empty">
                Choose an open job to see the match calculated from your current skills.
              </p>
            ) : isLoadingMatch ? (
              <div className="student-page-loading" role="status" aria-live="polite">
                <span className="student-loading-indicator" aria-hidden="true" />
                <span>Calculating the skill match...</span>
              </div>
            ) : matchError ? (
              <div className="student-match-error" role="alert">
                <p>{matchError}</p>
                <button
                  className="button button-secondary"
                  onClick={() => setMatchAttempt((current) => current + 1)}
                  type="button"
                >
                  Retry match
                </button>
              </div>
            ) : match ? (
              <JobMatchResult match={match} />
            ) : (
              <p className="student-section-empty">No match details are available for this job.</p>
            )}
          </section>
        </div>
      )}
    </div>
  );
}
