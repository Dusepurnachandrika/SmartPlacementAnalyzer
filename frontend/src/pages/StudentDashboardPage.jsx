import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import DashboardMetricCard from "../components/DashboardMetricCard.jsx";
import {
  getMyStudentProfile,
  getStudentDashboard,
  updateMyStudentProfile,
} from "../api/apiClient.js";

function formatCount(value) {
  const count = Number(value);
  return value == null || !Number.isFinite(count)
    ? "Not available"
    : count.toLocaleString();
}

function formatPercentage(value) {
  const percentage = Number(value);
  return value != null && Number.isFinite(percentage)
    ? `${percentage.toFixed(2)}%`
    : "Not available";
}

function formatCgpa(value) {
  const cgpa = Number(value);
  return value == null || !Number.isFinite(cgpa) ? "Not provided" : cgpa.toFixed(2);
}

function ProfileDetail({ label, value }) {
  return (
    <div className="student-profile-detail">
      <span>{label}</span>
      <strong>{value == null || value === "" ? "Not provided" : value}</strong>
    </div>
  );
}

function JobMatchCard({ job }) {
  const matchedSkills = job.matchedSkills ?? [];
  const missingSkills = job.missingSkills ?? [];

  return (
    <article className="student-job-match-card">
      <div className="student-job-match-heading">
        <div>
          <h3>{job.jobTitle}</h3>
          <p>{job.companyName}</p>
        </div>
        <span className="student-job-match-percentage">
          {formatPercentage(job.matchPercentage)}
        </span>
      </div>
      <div className="student-job-skill-groups">
        <div>
          <span className="student-skill-group-label">Matched skills</span>
          {matchedSkills.length > 0 ? (
            <ul className="student-skill-tags">
              {matchedSkills.map((skill) => <li key={skill}>{skill}</li>)}
            </ul>
          ) : (
            <p className="student-inline-empty">No matched skills listed</p>
          )}
        </div>
        <div>
          <span className="student-skill-group-label">Missing skills</span>
          {missingSkills.length > 0 ? (
            <ul className="student-skill-tags student-skill-tags-muted">
              {missingSkills.map((skill) => <li key={skill}>{skill}</li>)}
            </ul>
          ) : (
            <p className="student-inline-empty">No missing skills listed</p>
          )}
        </div>
      </div>
    </article>
  );
}

function JobMatchSection({ title, jobs, emptyMessage }) {
  return (
    <section className="student-dashboard-panel" aria-label={title}>
      <div className="student-panel-heading">
        <h2>{title}</h2>
        <span className="student-panel-count">{formatCount(jobs.length)}</span>
      </div>
      {jobs.length > 0 ? (
        <div className="student-job-match-list">
          {jobs.map((job) => <JobMatchCard key={job.jobId} job={job} />)}
        </div>
      ) : (
        <p className="student-section-empty">{emptyMessage}</p>
      )}
    </section>
  );
}

function DashboardLoading() {
  return (
    <section className="student-dashboard-state" role="status" aria-live="polite">
      <span className="student-loading-indicator" aria-hidden="true" />
      <div>
        <h1>Loading your dashboard</h1>
        <p>Your profile and placement metrics are on their way.</p>
      </div>
    </section>
  );
}

function DashboardError({ message, onRetry }) {
  return (
    <section className="student-dashboard-state student-dashboard-error" role="alert">
      <div className="student-dashboard-state-icon" aria-hidden="true">!</div>
      <div>
        <p className="eyebrow">Dashboard unavailable</p>
        <h1>We could not load your dashboard</h1>
        <p>{message}</p>
        <button className="button button-primary student-retry-button" onClick={onRetry} type="button">
          Try again
        </button>
      </div>
    </section>
  );
}

export default function StudentDashboardPage() {
  const [dashboard, setDashboard] = useState(null);
  const [profile, setProfile] = useState(null);
  const [errorMessage, setErrorMessage] = useState("");
  const [isLoading, setIsLoading] = useState(true);
  const [requestNumber, setRequestNumber] = useState(0);
  const [isProfileFormOpen, setIsProfileFormOpen] = useState(false);
  const [profileForm, setProfileForm] = useState(null);
  const [profileFormError, setProfileFormError] = useState("");
  const [profileNotice, setProfileNotice] = useState("");
  const [isSavingProfile, setIsSavingProfile] = useState(false);

  useEffect(() => {
    const controller = new AbortController();
    setIsLoading(true);
    setErrorMessage("");

    Promise.all([
      getStudentDashboard({ signal: controller.signal }),
      getMyStudentProfile({ signal: controller.signal }),
    ])
      .then(([dashboardResponse, profileResponse]) => {
        if (
          !dashboardResponse ||
          typeof dashboardResponse !== "object" ||
          !profileResponse ||
          typeof profileResponse !== "object"
        ) {
          throw new Error("The server returned an empty dashboard response.");
        }
        if (!controller.signal.aborted) {
          setDashboard(dashboardResponse);
          setProfile(profileResponse);
        }
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setDashboard(null);
          setErrorMessage(error.message || "An unexpected error occurred.");
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) {
          setIsLoading(false);
        }
      });

    return () => controller.abort();
  }, [requestNumber]);

  function openProfileForm() {
    setProfileForm({
      fullName: profile.fullName ?? "",
      phone: profile.phone ?? "",
      branch: profile.branch ?? "",
      graduationYear: profile.graduationYear ?? "",
      cgpa: profile.cgpa ?? "",
    });
    setProfileFormError("");
    setProfileNotice("");
    setIsProfileFormOpen(true);
  }

  function updateProfileField(event) {
    const { name, value } = event.target;
    setProfileForm((current) => ({ ...current, [name]: value }));
  }

  async function saveProfile(event) {
    event.preventDefault();
    setProfileFormError("");
    setProfileNotice("");

    const fullName = profileForm.fullName.trim();
    const cgpaInput = profileForm.cgpa.trim();
    const graduationYear = profileForm.graduationYear === ""
      ? null
      : Number(profileForm.graduationYear);
    const cgpa = cgpaInput === "" ? null : Number(cgpaInput);
    if (!fullName) {
      setProfileFormError("Full name is required.");
      return;
    }
    if (
      graduationYear != null &&
      (!Number.isInteger(graduationYear) || graduationYear < 2020 || graduationYear > 2040)
    ) {
      setProfileFormError("Graduation year must be between 2020 and 2040.");
      return;
    }
    if (
      cgpa != null &&
      (
        !Number.isFinite(cgpa) ||
        cgpa < 0 ||
        cgpa > 10 ||
        !/^\d{1,2}(?:\.\d{1,2})?$/.test(cgpaInput)
      )
    ) {
      setProfileFormError("CGPA must be between 0 and 10 with up to two decimal places.");
      return;
    }

    setIsSavingProfile(true);
    try {
      const updatedProfile = await updateMyStudentProfile({
        fullName,
        phone: profileForm.phone.trim(),
        branch: profileForm.branch.trim(),
        graduationYear,
        cgpa,
      });
      setProfile(updatedProfile);
      setDashboard((current) => ({
        ...current,
        studentName: updatedProfile.fullName,
        branch: updatedProfile.branch,
        graduationYear: updatedProfile.graduationYear,
        cgpa: updatedProfile.cgpa,
      }));
      setIsProfileFormOpen(false);
      setProfileNotice("Your profile has been updated.");
    } catch (error) {
      setProfileFormError(error.message || "Unable to update your profile.");
    } finally {
      setIsSavingProfile(false);
    }
  }

  if (isLoading) {
    return <DashboardLoading />;
  }
  if (errorMessage) {
    return (
      <DashboardError
        message={errorMessage}
        onRetry={() => setRequestNumber((current) => current + 1)}
      />
    );
  }
  if (!dashboard) {
    return (
      <DashboardError
        message="No dashboard data was returned. Please try again."
        onRetry={() => setRequestNumber((current) => current + 1)}
      />
    );
  }

  const highMatchJobs = dashboard.highMatchJobs ?? [];
  const lowMatchJobs = dashboard.lowMatchJobs ?? [];
  const missingSkills = dashboard.missingSkills ?? [];
  const readiness = dashboard.placementReadiness || "Not available";
  const readinessClass = {
    READY: "readiness-ready",
    DEVELOPING: "readiness-developing",
    NEEDS_IMPROVEMENT: "readiness-needs-improvement",
  }[readiness] ?? "readiness-unavailable";

  return (
    <div className="student-dashboard">
      <header className="student-dashboard-heading">
        <div>
          <p className="eyebrow">Student dashboard</p>
          <h1>Welcome back, {dashboard.studentName}</h1>
          <p className="student-dashboard-description">
            A snapshot of your skills, opportunities, applications, and job matches.
          </p>
        </div>
        <div className={`student-readiness-badge ${readinessClass}`}>
          <span>Placement readiness</span>
          <strong>{readiness.replaceAll("_", " ")}</strong>
        </div>
      </header>

      <section className="student-dashboard-section" aria-labelledby="student-tools-title">
        <div className="student-section-heading">
          <div>
            <p className="eyebrow">Take action</p>
            <h2 id="student-tools-title">Student tools</h2>
          </div>
        </div>
        <div className="student-quick-links">
          <Link className="student-quick-link" to="/student/skills">
            <span className="student-quick-link-mark" aria-hidden="true">01</span>
            <span>
              <strong>Manage your skills</strong>
              <span>Add or update the skills in your profile.</span>
            </span>
            <span className="student-quick-link-arrow" aria-hidden="true">&rarr;</span>
          </Link>
          <Link className="student-quick-link" to="/student/job-matching">
            <span className="student-quick-link-mark" aria-hidden="true">02</span>
            <span>
              <strong>Explore job matches</strong>
              <span>Compare your skills with open jobs.</span>
            </span>
            <span className="student-quick-link-arrow" aria-hidden="true">&rarr;</span>
          </Link>
          <Link className="student-quick-link" to="/student/learning-roadmap">
            <span className="student-quick-link-mark" aria-hidden="true">03</span>
            <span>
              <strong>Learning roadmap</strong>
              <span>Track progress on recommended skills.</span>
            </span>
            <span className="student-quick-link-arrow" aria-hidden="true">&rarr;</span>
          </Link>
          <Link className="student-quick-link" to="/student/jobs">
            <span className="student-quick-link-mark" aria-hidden="true">04</span>
            <span>
              <strong>Browse jobs</strong>
              <span>Explore current opportunities and apply.</span>
            </span>
            <span className="student-quick-link-arrow" aria-hidden="true">&rarr;</span>
          </Link>
          <Link className="student-quick-link" to="/student/applications">
            <span className="student-quick-link-mark" aria-hidden="true">05</span>
            <span>
              <strong>My applications</strong>
              <span>Review application status and history.</span>
            </span>
            <span className="student-quick-link-arrow" aria-hidden="true">&rarr;</span>
          </Link>
          <Link className="student-quick-link" to="/student/coding">
            <span className="student-quick-link-mark" aria-hidden="true">06</span>
            <span>
              <strong>Coding practice</strong>
              <span>Browse curated problems by topic and difficulty.</span>
            </span>
            <span className="student-quick-link-arrow" aria-hidden="true">&rarr;</span>
          </Link>
          <Link className="student-quick-link" to="/student/job-finder">
            <span className="student-quick-link-mark" aria-hidden="true">07</span>
            <span>
              <strong>Find external jobs</strong>
              <span>Search Naukri, LinkedIn, Indeed, and Foundit.</span>
            </span>
            <span className="student-quick-link-arrow" aria-hidden="true">&rarr;</span>
          </Link>
        </div>
      </section>

      <section className="student-profile-summary" aria-labelledby="student-profile-title">
        <div className="student-profile-summary-heading">
          <p className="eyebrow">Your profile</p>
          <h2 id="student-profile-title">{profile.fullName}</h2>
          <button
            className="button button-quiet"
            onClick={openProfileForm}
            type="button"
          >
            Edit profile
          </button>
        </div>
        <div className="student-profile-details">
          <ProfileDetail label="Email" value={profile.email} />
          <ProfileDetail label="Phone" value={profile.phone} />
          <ProfileDetail label="Department" value={profile.branch} />
          <ProfileDetail label="Graduation year" value={profile.graduationYear} />
          <ProfileDetail label="CGPA" value={formatCgpa(profile.cgpa)} />
        </div>
      </section>

      {profileNotice && (
        <p className="student-inline-message student-inline-success" role="status">
          {profileNotice}
        </p>
      )}
      {isProfileFormOpen && (
        <section
          className="student-feature-panel company-job-form-panel"
          aria-labelledby="student-profile-form-title"
        >
          <div className="student-feature-panel-heading">
            <div>
              <p className="eyebrow">Your account</p>
              <h2 id="student-profile-form-title">Edit your profile</h2>
            </div>
          </div>
          {profileFormError && (
            <p className="student-inline-message student-inline-error" role="alert">
              {profileFormError}
            </p>
          )}
          <form className="company-job-form" onSubmit={saveProfile}>
            <label>
              Full name
              <input
                autoComplete="name"
                maxLength={100}
                name="fullName"
                onChange={updateProfileField}
                required
                value={profileForm.fullName}
              />
            </label>
            <label>
              Account email (read only)
              <input autoComplete="email" disabled value={profile.email ?? ""} />
            </label>
            <label>
              Phone
              <input
                autoComplete="tel"
                maxLength={15}
                name="phone"
                onChange={updateProfileField}
                value={profileForm.phone}
              />
            </label>
            <label>
              Department
              <input
                maxLength={50}
                name="branch"
                onChange={updateProfileField}
                value={profileForm.branch}
              />
            </label>
            <label>
              Graduation year
              <input
                max={2040}
                min={2020}
                name="graduationYear"
                onChange={updateProfileField}
                type="number"
                value={profileForm.graduationYear}
              />
            </label>
            <label>
              CGPA (0–10)
              <input
                max="10"
                min="0"
                name="cgpa"
                onChange={updateProfileField}
                step="0.01"
                type="number"
                value={profileForm.cgpa}
              />
            </label>
            <div className="company-job-form-actions company-job-form-wide">
              <button className="button button-primary" disabled={isSavingProfile} type="submit">
                {isSavingProfile ? "Saving..." : "Save profile"}
              </button>
              <button
                className="button button-quiet"
                disabled={isSavingProfile}
                onClick={() => setIsProfileFormOpen(false)}
                type="button"
              >
                Cancel
              </button>
            </div>
          </form>
        </section>
      )}

      <section className="student-dashboard-section" aria-labelledby="opportunity-overview-title">
        <div className="student-section-heading">
          <div>
            <p className="eyebrow">Opportunities and skills</p>
            <h2 id="opportunity-overview-title">Your placement overview</h2>
          </div>
        </div>
        <div className="student-metric-grid">
          <DashboardMetricCard
            label="Skills"
            value={formatCount(dashboard.totalSkills)}
            detail="Skills in your profile"
          />
          <DashboardMetricCard
            label="Open jobs"
            value={formatCount(dashboard.totalOpenJobs)}
            detail="Currently open"
          />
          <DashboardMetricCard
            label="Internships"
            value={formatCount(dashboard.totalInternships)}
            detail="All job statuses"
          />
          <DashboardMetricCard
            label="Full-time jobs"
            value={formatCount(dashboard.totalFullTimeJobs)}
            detail="All job statuses"
          />
          <DashboardMetricCard
            accent
            label="Average job match"
            value={formatPercentage(dashboard.averageMatchPercentage)}
            detail="Excludes withdrawn applications"
          />
        </div>
      </section>

      <section className="student-dashboard-section" aria-labelledby="application-overview-title">
        <div className="student-section-heading">
          <div>
            <p className="eyebrow">Application activity</p>
            <h2 id="application-overview-title">Your applications</h2>
          </div>
        </div>
        <div className="student-application-grid">
          <DashboardMetricCard label="Total applications" value={formatCount(dashboard.totalApplications)} />
          <DashboardMetricCard label="Pending" value={formatCount(dashboard.pendingApplications)} />
          <DashboardMetricCard label="Shortlisted" value={formatCount(dashboard.shortlistedApplications)} />
          <DashboardMetricCard label="Rejected" value={formatCount(dashboard.rejectedApplications)} />
          <DashboardMetricCard label="Withdrawn" value={formatCount(dashboard.withdrawnApplications)} />
        </div>
      </section>

      <section className="student-dashboard-section" aria-labelledby="job-matches-title">
        <div className="student-section-heading">
          <div>
            <p className="eyebrow">Skill alignment</p>
            <h2 id="job-matches-title">Job match insights</h2>
          </div>
        </div>
        <div className="student-match-grid">
          <JobMatchSection
            title="High-match jobs"
            jobs={highMatchJobs}
            emptyMessage="No high-match application jobs to show yet."
          />
          <JobMatchSection
            title="Low-match jobs"
            jobs={lowMatchJobs}
            emptyMessage="No low-match application jobs to show yet."
          />
        </div>
      </section>

      <section className="student-dashboard-section" aria-labelledby="missing-skills-title">
        <div className="student-section-heading">
          <div>
            <p className="eyebrow">Skills to explore</p>
            <h2 id="missing-skills-title">Skills missing from open opportunities</h2>
          </div>
          <span className="student-panel-count">{formatCount(missingSkills.length)}</span>
        </div>
        {missingSkills.length > 0 ? (
          <ul className="student-missing-skill-list">
            {missingSkills.map((skill) => (
              <li key={skill.skillName}>
                <span className="student-missing-skill-dot" aria-hidden="true" />
                <strong>{skill.skillName}</strong>
                <span>
                  Required by {formatCount(skill.numberOfOpenJobsRequiringIt)}{" "}
                  {skill.numberOfOpenJobsRequiringIt === 1 ? "open job" : "open jobs"}
                </span>
              </li>
            ))}
          </ul>
        ) : (
          <p className="student-section-empty">
            No missing skills were identified in open jobs that you have not applied to.
          </p>
        )}
      </section>
    </div>
  );
}
