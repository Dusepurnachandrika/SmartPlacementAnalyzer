import { useEffect, useMemo, useState } from "react";
import PageNavigation from "../components/PageNavigation.jsx";
import {
  createJob,
  deleteJob,
  getCompanies,
  getJobById,
  getJobsPage,
  updateJob,
} from "../api/apiClient.js";

const PAGE_SIZE = 10;

const EMPTY_FORM = {
  title: "",
  companyId: "",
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

function isPageResponse(response) {
  return response &&
    Array.isArray(response.content) &&
    typeof response.page === "number" &&
    typeof response.totalPages === "number" &&
    typeof response.totalElements === "number" &&
    typeof response.hasNext === "boolean" &&
    typeof response.hasPrevious === "boolean";
}

function localDateValue() {
  const date = new Date();
  const localDate = new Date(date.getTime() - date.getTimezoneOffset() * 60000);
  return localDate.toISOString().slice(0, 10);
}

function formatDate(value) {
  if (!value) return "Not provided";
  const date = new Date(`${value.slice(0, 10)}T12:00:00`);
  return Number.isNaN(date.getTime()) ? value : date.toLocaleDateString();
}

function toFormValues(job) {
  return {
    title: job.title ?? "",
    companyId: job.companyId == null ? "" : String(job.companyId),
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

export default function AdminJobsPage() {
  const [page, setPage] = useState(0);
  const [result, setResult] = useState(null);
  const [companies, setCompanies] = useState([]);
  const [loadError, setLoadError] = useState("");
  const [isLoading, setIsLoading] = useState(true);
  const [attempt, setAttempt] = useState(0);
  const [isFormOpen, setIsFormOpen] = useState(false);
  const [editingId, setEditingId] = useState(null);
  const [form, setForm] = useState(EMPTY_FORM);
  const [formError, setFormError] = useState("");
  const [editLoadError, setEditLoadError] = useState("");
  const [notice, setNotice] = useState("");
  const [isSaving, setIsSaving] = useState(false);
  const [loadingEditId, setLoadingEditId] = useState(null);
  const [deletingId, setDeletingId] = useState(null);
  const [deleteErrors, setDeleteErrors] = useState({});
  const companyNames = useMemo(
    () => new Map(companies.map((company) => [company.id, company.companyName])),
    [companies],
  );

  useEffect(() => {
    const controller = new AbortController();
    setIsLoading(true);
    setLoadError("");
    Promise.all([
      getJobsPage(page, PAGE_SIZE, { signal: controller.signal }),
      getCompanies({ signal: controller.signal }),
    ])
      .then(([jobsResponse, companyResponse]) => {
        if (!isPageResponse(jobsResponse) || !Array.isArray(companyResponse)) {
          throw new Error("The server returned invalid job management data.");
        }
        if (!controller.signal.aborted) {
          setResult(jobsResponse);
          setCompanies(companyResponse);
          setDeleteErrors({});
        }
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setResult(null);
          setLoadError(error.message || "Unable to load jobs.");
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) setIsLoading(false);
      });
    return () => controller.abort();
  }, [page, attempt]);

  useEffect(() => {
    const lastPage = Math.max(0, (result?.totalPages ?? 0) - 1);
    if (!isLoading && result && page > lastPage) {
      setPage(lastPage);
    }
  }, [isLoading, page, result]);

  function openCreateForm() {
    setEditingId(null);
    setForm({ ...EMPTY_FORM, applicationDeadline: localDateValue() });
    setFormError("");
    setEditLoadError("");
    setNotice("");
    setIsFormOpen(true);
  }

  async function openEditForm(jobId) {
    setLoadingEditId(jobId);
    setFormError("");
    setEditLoadError("");
    setNotice("");
    try {
      const job = await getJobById(jobId);
      if (!job || String(job.id) !== String(jobId)) {
        throw new Error("The server returned invalid job details.");
      }
      setEditingId(job.id);
      setForm(toFormValues(job));
      setIsFormOpen(true);
    } catch (error) {
      setEditingId(null);
      setIsFormOpen(false);
      setEditLoadError(error.message || "Unable to load this job.");
    } finally {
      setLoadingEditId(null);
    }
  }

  function closeForm() {
    if (isSaving) return;
    setIsFormOpen(false);
    setEditingId(null);
    setForm(EMPTY_FORM);
    setFormError("");
  }

  function updateField(event) {
    const { name, value } = event.target;
    setForm((current) => ({ ...current, [name]: value }));
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setFormError("");
    setNotice("");
    const request = {
      title: form.title.trim(),
      companyId: form.companyId === "" ? null : Number(form.companyId),
      description: form.description.trim(),
      location: form.location.trim(),
      jobType: form.jobType,
      minimumCgpa: decimalOrNull(form.minimumCgpa),
      requiredSkills: form.requiredSkills.trim() || null,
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

    if (request.companyId == null) {
      setFormError("Select a company for this job.");
      return;
    }
    if (request.salaryMin != null && request.salaryMax != null && request.salaryMax < request.salaryMin) {
      setFormError("Maximum salary must be greater than or equal to minimum salary.");
      return;
    }

    setIsSaving(true);
    try {
      if (editingId == null) {
        await createJob(request);
        setNotice("Job created.");
      } else {
        await updateJob(editingId, request);
        setNotice("Job updated.");
      }
      setIsFormOpen(false);
      setEditingId(null);
      setForm(EMPTY_FORM);
      setAttempt((current) => current + 1);
    } catch (error) {
      setFormError(error.message || "Unable to save this job.");
    } finally {
      setIsSaving(false);
    }
  }

  async function handleDelete(job) {
    if (!window.confirm(`Delete "${job.title}"? This action cannot be undone.`)) return;
    setDeletingId(job.id);
    setDeleteErrors((current) => ({ ...current, [job.id]: "" }));
    setNotice("");
    try {
      await deleteJob(job.id);
      setNotice("Job deleted.");
      setAttempt((current) => current + 1);
    } catch (error) {
      setDeleteErrors((current) => ({
        ...current,
        [job.id]: error.message || "Unable to delete this job.",
      }));
    } finally {
      setDeletingId(null);
    }
  }

  return (
    <div className="student-feature-page admin-page">
      <header className="student-feature-heading">
        <div>
          <p className="eyebrow">Administrator workspace</p>
          <h1>Job management</h1>
          <p>Manage paginated job listings and their assigned company.</p>
        </div>
        {!isFormOpen && (
          <button className="button button-primary" onClick={openCreateForm} type="button">
            Create job
          </button>
        )}
      </header>

      {notice && <p className="student-inline-message student-inline-success" role="status">{notice}</p>}
      {editLoadError && <p className="student-inline-message student-inline-error" role="alert">{editLoadError}</p>}

      {isFormOpen && (
        <section className="student-feature-panel company-job-form-panel" aria-labelledby="admin-job-form-title">
          <div className="student-feature-panel-heading">
            <div>
              <p className="eyebrow">Job details</p>
              <h2 id="admin-job-form-title">{editingId == null ? "Create job" : "Edit job"}</h2>
            </div>
          </div>
          {formError && <p className="student-inline-message student-inline-error" role="alert">{formError}</p>}
          <form className="company-job-form" onSubmit={handleSubmit}>
            <label>
              Title
              <input maxLength={200} name="title" onChange={updateField} required value={form.title} />
            </label>
            <label>
              Company
              <select name="companyId" onChange={updateField} required value={form.companyId}>
                <option value="">Select a company</option>
                {companies.map((company) => (
                  <option key={company.id} value={company.id}>{company.companyName}</option>
                ))}
              </select>
            </label>
            <label>
              Location
              <input maxLength={150} name="location" onChange={updateField} required value={form.location} />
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
              <select name="experienceRequirement" onChange={updateField} value={form.experienceRequirement}>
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
              <input max="10" min="0" name="minimumCgpa" onChange={updateField} step="0.01" type="number" value={form.minimumCgpa} />
            </label>
            <label>
              Application deadline
              <input min={localDateValue()} name="applicationDeadline" onChange={updateField} required type="date" value={form.applicationDeadline} />
            </label>
            <label>
              Minimum salary
              <input max="9999999999.99" min="0" name="salaryMin" onChange={updateField} step="0.01" type="number" value={form.salaryMin} />
            </label>
            <label>
              Maximum salary
              <input max="9999999999.99" min="0" name="salaryMax" onChange={updateField} step="0.01" type="number" value={form.salaryMax} />
            </label>
            {form.jobType === "INTERNSHIP" && (
              <>
                <label>
                  Internship duration
                  <input maxLength={100} name="internshipDuration" onChange={updateField} placeholder="e.g. 3 months" value={form.internshipDuration} />
                </label>
                <label>
                  Stipend amount
                  <input max="9999999999.99" min="0" name="stipendAmount" onChange={updateField} step="0.01" type="number" value={form.stipendAmount} />
                </label>
                <label>
                  Stipend currency
                  <input maxLength={3} name="stipendCurrency" onChange={updateField} placeholder="INR" value={form.stipendCurrency} />
                </label>
                <label className="company-job-form-wide">
                  Eligibility
                  <textarea maxLength={3000} name="eligibility" onChange={updateField} rows={2} value={form.eligibility} />
                </label>
              </>
            )}
            <label className="company-job-form-wide">
              Required skills
              <textarea maxLength={5000} name="requiredSkills" onChange={updateField} rows={3} value={form.requiredSkills} />
            </label>
            <label className="company-job-form-wide">
              Description
              <textarea maxLength={10000} name="description" onChange={updateField} required rows={5} value={form.description} />
            </label>
            <div className="company-job-form-actions company-job-form-wide">
              <button className="button button-primary" disabled={isSaving || companies.length === 0} type="submit">
                {isSaving ? "Saving..." : editingId == null ? "Create job" : "Save changes"}
              </button>
              <button className="button button-quiet" disabled={isSaving} onClick={closeForm} type="button">
                Cancel
              </button>
            </div>
          </form>
          {companies.length === 0 && (
            <p className="student-inline-message student-inline-error" role="alert">
              Create a company profile before creating a job.
            </p>
          )}
        </section>
      )}

      <section className="student-feature-panel" aria-labelledby="admin-jobs-title">
        <div className="student-feature-panel-heading">
          <div>
            <p className="eyebrow">All organizations</p>
            <h2 id="admin-jobs-title">Jobs</h2>
          </div>
          {result && <span className="student-panel-count">{result.totalElements} total</span>}
        </div>
        {isLoading ? (
          <div className="student-page-loading" role="status" aria-live="polite">
            <span className="student-loading-indicator" aria-hidden="true" />
            <span>Loading jobs...</span>
          </div>
        ) : loadError ? (
          <div className="student-inline-alert" role="alert">
            <span>{loadError}</span>
            <button className="button button-quiet" onClick={() => setAttempt((current) => current + 1)} type="button">
              Retry
            </button>
          </div>
        ) : result.content.length === 0 ? (
          <div className="student-feature-empty">
            <div>
              <h3>No jobs found</h3>
              <p>Create a job listing and assign it to an existing company.</p>
            </div>
          </div>
        ) : (
          <>
            <div className="admin-record-list">
              {result.content.map((job) => (
                <article className="admin-record-card" key={job.id}>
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
                  <dl className="company-applicant-details admin-record-details">
                    <div><dt>Company</dt><dd>{companyNames.get(job.companyId) || `Company #${job.companyId}`}</dd></div>
                    <div><dt>Company ID</dt><dd>{job.companyId}</dd></div>
                    <div><dt>Deadline</dt><dd>{formatDate(job.applicationDeadline)}</dd></div>
                    <div><dt>Minimum CGPA</dt><dd>{job.minimumCgpa ?? "Not specified"}</dd></div>
                    <div><dt>Salary minimum</dt><dd>{job.salaryMin ?? "Not specified"}</dd></div>
                    <div><dt>Salary maximum</dt><dd>{job.salaryMax ?? "Not specified"}</dd></div>
                    <div className="admin-record-wide"><dt>Required skills</dt><dd>{job.requiredSkills || "Not specified"}</dd></div>
                    <div className="admin-record-wide"><dt>Description</dt><dd>{job.description}</dd></div>
                  </dl>
                  <div className="company-managed-job-actions">
                    <button className="button button-secondary" disabled={isFormOpen || loadingEditId !== null || deletingId !== null} onClick={() => openEditForm(job.id)} type="button">
                      {loadingEditId === job.id ? "Loading..." : "Edit job"}
                    </button>
                    <button className="button button-quiet company-delete-button" disabled={isFormOpen || loadingEditId !== null || deletingId !== null} onClick={() => handleDelete(job)} type="button">
                      {deletingId === job.id ? "Deleting..." : "Delete job"}
                    </button>
                  </div>
                  {deleteErrors[job.id] && <p className="student-inline-message student-inline-error" role="alert">{deleteErrors[job.id]}</p>}
                </article>
              ))}
            </div>
            <PageNavigation
              hasNext={result.hasNext}
              hasPrevious={result.hasPrevious}
              label="Administrator jobs pagination"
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
