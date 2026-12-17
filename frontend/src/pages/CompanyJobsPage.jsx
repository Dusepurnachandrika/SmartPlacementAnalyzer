import { useEffect, useState } from "react";
import PageNavigation from "../components/PageNavigation.jsx";
import {
  createJob,
  deleteJob,
  getJobById,
  getJobsPage,
  updateJob,
} from "../api/apiClient.js";

const PAGE_SIZE = 10;

const EMPTY_JOB = {
  title: "",
  description: "",
  location: "",
  jobType: "FULL_TIME",
  minimumCgpa: "",
  requiredSkills: "",
  salaryMin: "",
  salaryMax: "",
  applicationDeadline: "",
  status: "OPEN",
  workMode: "",
  experienceRequirement: "ANY",
  internshipDuration: "",
  stipendAmount: "",
  stipendCurrency: "",
  eligibility: "",
};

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

function toFormValues(job) {
  return {
    title: job.title ?? "",
    description: job.description ?? "",
    location: job.location ?? "",
    jobType: job.jobType ?? "FULL_TIME",
    minimumCgpa: job.minimumCgpa ?? "",
    requiredSkills: job.requiredSkills ?? "",
    salaryMin: job.salaryMin ?? "",
    salaryMax: job.salaryMax ?? "",
    applicationDeadline: job.applicationDeadline ?? "",
    status: job.status ?? "OPEN",
    workMode: job.workMode ?? "",
    experienceRequirement: job.experienceRequirement ?? "ANY",
    internshipDuration: job.internshipDuration ?? "",
    stipendAmount: job.stipendAmount ?? "",
    stipendCurrency: job.stipendCurrency ?? "",
    eligibility: job.eligibility ?? "",
  };
}

function decimalOrNull(value) {
  return value === "" ? null : Number(value);
}

function localDateValue() {
  const date = new Date();
  const localDate = new Date(date.getTime() - date.getTimezoneOffset() * 60000);
  return localDate.toISOString().slice(0, 10);
}

export default function CompanyJobsPage() {
  const [page, setPage] = useState(0);
  const [result, setResult] = useState(null);
  const [loadError, setLoadError] = useState("");
  const [isLoading, setIsLoading] = useState(true);
  const [loadAttempt, setLoadAttempt] = useState(0);
  const [isFormOpen, setIsFormOpen] = useState(false);
  const [editingJobId, setEditingJobId] = useState(null);
  const [form, setForm] = useState(EMPTY_JOB);
  const [formError, setFormError] = useState("");
  const [editLoadError, setEditLoadError] = useState("");
  const [formNotice, setFormNotice] = useState("");
  const [isSaving, setIsSaving] = useState(false);
  const [loadingEditId, setLoadingEditId] = useState(null);
  const [deleteId, setDeleteId] = useState(null);
  const [deleteErrors, setDeleteErrors] = useState({});

  useEffect(() => {
    const controller = new AbortController();
    setIsLoading(true);
    setLoadError("");

    getJobsPage(page, PAGE_SIZE, { signal: controller.signal })
      .then((response) => {
        if (!validPageResponse(response)) {
          throw new Error("The server returned an invalid jobs page.");
        }
        if (!controller.signal.aborted) {
          setResult(response);
          setDeleteErrors({});
        }
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setResult(null);
          setLoadError(error.message || "Unable to load your company's jobs.");
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) {
          setIsLoading(false);
        }
      });

    return () => controller.abort();
  }, [page, loadAttempt]);

  useEffect(() => {
    const lastPage = Math.max(0, (result?.totalPages ?? 0) - 1);
    if (!isLoading && result && page > lastPage) {
      setPage(lastPage);
    }
  }, [isLoading, page, result]);

  function openCreateForm() {
    setEditingJobId(null);
    setForm(EMPTY_JOB);
    setFormError("");
    setEditLoadError("");
    setFormNotice("");
    setIsFormOpen(true);
  }

  async function openEditForm(jobId) {
    setLoadingEditId(jobId);
    setFormError("");
    setEditLoadError("");
    setFormNotice("");
    try {
      const job = await getJobById(jobId);
      if (!job || String(job.id) !== String(jobId)) {
        throw new Error("The server returned invalid job details.");
      }
      setEditingJobId(job.id);
      setForm(toFormValues(job));
      setIsFormOpen(true);
    } catch (error) {
      setEditingJobId(null);
      setIsFormOpen(false);
      setEditLoadError(error.message || "Unable to load this job for editing.");
    } finally {
      setLoadingEditId(null);
    }
  }

  function closeForm() {
    if (isSaving) {
      return;
    }
    setIsFormOpen(false);
    setEditingJobId(null);
    setForm(EMPTY_JOB);
    setFormError("");
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setFormError("");
    setFormNotice("");

    if (
      form.salaryMin !== "" &&
      form.salaryMax !== "" &&
      Number(form.salaryMax) < Number(form.salaryMin)
    ) {
      setFormError("Maximum salary must be greater than or equal to minimum salary.");
      return;
    }

    const request = {
      title: form.title.trim(),
      companyId: null,
      description: form.description.trim(),
      location: form.location.trim(),
      jobType: form.jobType,
      minimumCgpa: decimalOrNull(form.minimumCgpa),
      requiredSkills: form.requiredSkills.trim(),
      salaryMin: decimalOrNull(form.salaryMin),
      salaryMax: decimalOrNull(form.salaryMax),
      applicationDeadline: form.applicationDeadline,
      status: form.status,
      opportunityType: form.jobType === "INTERNSHIP" ? "INTERNSHIP" : "JOB",
      workMode: form.workMode || null,
      experienceRequirement: form.experienceRequirement,
      internshipDuration: form.internshipDuration.trim() || null,
      stipendAmount: decimalOrNull(form.stipendAmount),
      stipendCurrency: form.stipendCurrency.trim().toUpperCase() || null,
      eligibility: form.eligibility.trim() || null,
    };

    setIsSaving(true);
    try {
      if (editingJobId == null) {
        await createJob(request);
        setFormNotice("Job created successfully.");
      } else {
        await updateJob(editingJobId, request);
        setFormNotice("Job updated successfully.");
      }
      setIsFormOpen(false);
      setEditingJobId(null);
      setForm(EMPTY_JOB);
      setLoadAttempt((current) => current + 1);
    } catch (error) {
      setFormError(error.message || "Unable to save this job.");
    } finally {
      setIsSaving(false);
    }
  }

  async function handleDelete(job) {
    if (!window.confirm(`Delete "${job.title}"? This action cannot be undone.`)) {
      return;
    }

    setDeleteId(job.id);
    setDeleteErrors((current) => ({ ...current, [job.id]: "" }));
    setFormNotice("");
    try {
      await deleteJob(job.id);
      setFormNotice("Job deleted successfully.");
      setLoadAttempt((current) => current + 1);
    } catch (error) {
      setDeleteErrors((current) => ({
        ...current,
        [job.id]: error.message || "Unable to delete this job.",
      }));
    } finally {
      setDeleteId(null);
    }
  }

  function updateField(event) {
    const { name, value } = event.target;
    setForm((current) => ({ ...current, [name]: value }));
  }

  return (
    <div className="student-feature-page">
      <header className="student-feature-heading">
        <div>
          <p className="eyebrow">Company workspace</p>
          <h1>Job management</h1>
          <p>Create and manage job listings assigned to your company account.</p>
        </div>
        {!isFormOpen && (
          <button className="button button-primary" onClick={openCreateForm} type="button">
            Create a job
          </button>
        )}
      </header>

      {formNotice && (
        <p className="student-inline-message student-inline-success" role="status">{formNotice}</p>
      )}
      {editLoadError && (
        <p className="student-inline-message student-inline-error" role="alert">{editLoadError}</p>
      )}

      {isFormOpen && (
        <section className="student-feature-panel company-job-form-panel" aria-labelledby="job-form-title">
          <div className="student-feature-panel-heading">
            <div>
              <p className="eyebrow">Opportunity details</p>
              <h2 id="job-form-title">{editingJobId == null ? "Create a job" : "Edit job"}</h2>
            </div>
            <span className="student-muted-caption">
              Your assigned company is determined by your account.
            </span>
          </div>

          {formError && <p className="student-inline-message student-inline-error" role="alert">{formError}</p>}

          <form className="company-job-form" onSubmit={handleSubmit}>
            <label>
              Job title
              <input
                autoComplete="off"
                maxLength={200}
                name="title"
                onChange={updateField}
                required
                value={form.title}
              />
            </label>
            <label>
              Location
              <input
                maxLength={150}
                name="location"
                onChange={updateField}
                required
                value={form.location}
              />
            </label>
            <label>
              Job type
              <select name="jobType" onChange={updateField} required value={form.jobType}>
                <option value="FULL_TIME">Full time</option>
                <option value="INTERNSHIP">Internship</option>
                <option value="PART_TIME">Part time</option>
              </select>
            </label>
            <label>
              Work mode
              <select name="workMode" onChange={updateField} value={form.workMode}>
                <option value="">Not specified</option>
                <option value="REMOTE">Remote</option>
                <option value="HYBRID">Hybrid</option>
                <option value="ONSITE">On-site</option>
              </select>
            </label>
            <label>
              Experience
              <select
                name="experienceRequirement"
                onChange={updateField}
                value={form.experienceRequirement}
              >
                <option value="ANY">Any experience</option>
                <option value="FRESHER">Fresher</option>
                <option value="ENTRY_LEVEL">Entry-level / 0–1 years</option>
                <option value="EXPERIENCED">Experience required</option>
              </select>
            </label>
            <label>
              Status
              <select name="status" onChange={updateField} required value={form.status}>
                <option value="OPEN">Open</option>
                <option value="CLOSED">Closed</option>
              </select>
            </label>
            <label>
              Minimum CGPA
              <input
                max="10"
                min="0"
                name="minimumCgpa"
                onChange={updateField}
                step="0.01"
                type="number"
                value={form.minimumCgpa}
              />
            </label>
            <label>
              Application deadline
              <input
                min={localDateValue()}
                name="applicationDeadline"
                onChange={updateField}
                required
                type="date"
                value={form.applicationDeadline}
              />
            </label>
            <label>
              Minimum salary
              <input
                max="9999999999.99"
                min="0"
                name="salaryMin"
                onChange={updateField}
                step="0.01"
                type="number"
                value={form.salaryMin}
              />
            </label>
            <label>
              Maximum salary
              <input
                max="9999999999.99"
                min="0"
                name="salaryMax"
                onChange={updateField}
                step="0.01"
                type="number"
                value={form.salaryMax}
              />
            </label>
            {form.jobType === "INTERNSHIP" && (
              <>
                <label>
                  Internship duration
                  <input
                    maxLength={100}
                    name="internshipDuration"
                    onChange={updateField}
                    placeholder="e.g. 3 months"
                    value={form.internshipDuration}
                  />
                </label>
                <label>
                  Stipend amount
                  <input
                    max="9999999999.99"
                    min="0"
                    name="stipendAmount"
                    onChange={updateField}
                    step="0.01"
                    type="number"
                    value={form.stipendAmount}
                  />
                </label>
                <label>
                  Stipend currency
                  <input
                    maxLength={3}
                    name="stipendCurrency"
                    onChange={updateField}
                    placeholder="INR"
                    value={form.stipendCurrency}
                  />
                </label>
                <label className="company-job-form-wide">
                  Eligibility
                  <textarea
                    maxLength={3000}
                    name="eligibility"
                    onChange={updateField}
                    rows={2}
                    value={form.eligibility}
                  />
                </label>
              </>
            )}
            <label className="company-job-form-wide">
              Required skills
              <textarea
                maxLength={5000}
                name="requiredSkills"
                onChange={updateField}
                rows={3}
                value={form.requiredSkills}
              />
            </label>
            <label className="company-job-form-wide">
              Job description
              <textarea
                maxLength={10000}
                name="description"
                onChange={updateField}
                required
                rows={6}
                value={form.description}
              />
            </label>
            <div className="company-job-form-actions company-job-form-wide">
              <button className="button button-primary" disabled={isSaving} type="submit">
                {isSaving ? "Saving..." : editingJobId == null ? "Create job" : "Save changes"}
              </button>
              <button className="button button-quiet" disabled={isSaving} onClick={closeForm} type="button">
                Cancel
              </button>
            </div>
          </form>
        </section>
      )}

      <section className="student-feature-panel company-jobs-panel" aria-labelledby="company-jobs-title">
        <div className="student-feature-panel-heading">
          <div>
            <p className="eyebrow">Assigned to your company</p>
            <h2 id="company-jobs-title">Your job listings</h2>
          </div>
          {result && <span className="student-panel-count">{result.totalElements} total</span>}
        </div>

        {isLoading ? (
          <div className="student-page-loading" role="status" aria-live="polite">
            <span className="student-loading-indicator" aria-hidden="true" />
            <span>Loading your jobs...</span>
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
              <h3>No jobs created yet</h3>
              <p>Create a job listing to start receiving student applications.</p>
              {!isFormOpen && (
                <button className="button button-secondary" onClick={openCreateForm} type="button">
                  Create your first job
                </button>
              )}
            </div>
          </div>
        ) : (
          <>
            <div className="company-managed-job-list">
              {result.content.map((job) => (
                <article className="company-managed-job-card" key={job.id}>
                  <div className="company-managed-job-heading">
                    <div>
                      <p className="eyebrow">{job.jobType?.replaceAll("_", " ")}</p>
                      <h3>{job.title}</h3>
                      <p>{job.location}</p>
                    </div>
                    <span className={`student-job-status student-job-status-${job.status?.toLowerCase()}`}>
                      {job.status?.replaceAll("_", " ")}
                    </span>
                  </div>
                  <div className="company-managed-job-meta">
                    <span>Applications are accepted until {formatDate(job.applicationDeadline)}</span>
                    {job.minimumCgpa != null && <span>Minimum CGPA {job.minimumCgpa}</span>}
                  </div>
                  <div className="company-managed-job-actions">
                    <button
                      className="button button-secondary"
                      disabled={isFormOpen || loadingEditId !== null || deleteId !== null}
                      onClick={() => openEditForm(job.id)}
                      type="button"
                    >
                      {loadingEditId === job.id ? "Loading..." : "Edit"}
                    </button>
                    <button
                      className="button button-quiet company-delete-button"
                      disabled={isFormOpen || deleteId !== null || loadingEditId !== null}
                      onClick={() => handleDelete(job)}
                      type="button"
                    >
                      {deleteId === job.id ? "Deleting..." : "Delete"}
                    </button>
                  </div>
                  {deleteErrors[job.id] && (
                    <p className="student-inline-message student-inline-error" role="alert">
                      {deleteErrors[job.id]}
                    </p>
                  )}
                </article>
              ))}
            </div>
            <PageNavigation
              hasNext={result.hasNext}
              hasPrevious={result.hasPrevious}
              label="Company jobs pagination"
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
