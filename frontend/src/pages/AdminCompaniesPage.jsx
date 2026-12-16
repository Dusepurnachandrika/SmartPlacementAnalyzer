import { useEffect, useState } from "react";
import {
  createCompany,
  deleteCompany,
  getCompanies,
  updateCompany,
} from "../api/apiClient.js";

const EMPTY_FORM = {
  companyName: "",
  industry: "",
  website: "",
  location: "",
  description: "",
  companyCategory: "UNKNOWN",
};

function toFormValues(company) {
  return {
    companyName: company.companyName ?? "",
    industry: company.industry ?? "",
    website: company.website ?? "",
    location: company.location ?? "",
    description: company.description ?? "",
    companyCategory: company.companyCategory ?? "UNKNOWN",
  };
}

function formatDate(value) {
  if (!value) return "Not provided";
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : date.toLocaleDateString();
}

export default function AdminCompaniesPage() {
  const [companies, setCompanies] = useState(null);
  const [loadError, setLoadError] = useState("");
  const [isLoading, setIsLoading] = useState(true);
  const [attempt, setAttempt] = useState(0);
  const [isFormOpen, setIsFormOpen] = useState(false);
  const [editingId, setEditingId] = useState(null);
  const [form, setForm] = useState(EMPTY_FORM);
  const [formError, setFormError] = useState("");
  const [notice, setNotice] = useState("");
  const [isSaving, setIsSaving] = useState(false);
  const [deletingId, setDeletingId] = useState(null);
  const [deleteError, setDeleteError] = useState("");

  useEffect(() => {
    const controller = new AbortController();
    setIsLoading(true);
    setLoadError("");
    getCompanies({ signal: controller.signal })
      .then((response) => {
        if (!Array.isArray(response)) {
          throw new Error("The server returned an invalid company list.");
        }
        if (!controller.signal.aborted) setCompanies(response);
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setCompanies(null);
          setLoadError(error.message || "Unable to load companies.");
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) setIsLoading(false);
      });
    return () => controller.abort();
  }, [attempt]);

  function openCreateForm() {
    setEditingId(null);
    setForm(EMPTY_FORM);
    setFormError("");
    setNotice("");
    setIsFormOpen(true);
  }

  function openEditForm(company) {
    setEditingId(company.id);
    setForm(toFormValues(company));
    setFormError("");
    setNotice("");
    setIsFormOpen(true);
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

    const website = form.website.trim();
    if (website && !/^https?:\/\/\S+$/i.test(website)) {
      setFormError("Website must be an absolute HTTP or HTTPS URL.");
      return;
    }

    const request = {
      companyName: form.companyName.trim(),
      industry: form.industry.trim(),
      website: website || null,
      location: form.location.trim() || null,
      description: form.description.trim() || null,
      companyCategory: form.companyCategory,
    };

    setIsSaving(true);
    try {
      if (editingId == null) {
        await createCompany(request);
        setNotice("Company created.");
      } else {
        await updateCompany(editingId, request);
        setNotice("Company updated.");
      }
      setIsFormOpen(false);
      setEditingId(null);
      setForm(EMPTY_FORM);
      setAttempt((current) => current + 1);
    } catch (error) {
      setFormError(error.message || "Unable to save this company.");
    } finally {
      setIsSaving(false);
    }
  }

  async function handleDelete(company) {
    if (!window.confirm(`Delete "${company.companyName}"? This action cannot be undone.`)) {
      return;
    }
    setDeletingId(company.id);
    setDeleteError("");
    setNotice("");
    try {
      await deleteCompany(company.id);
      setNotice("Company deleted.");
      setAttempt((current) => current + 1);
    } catch (error) {
      setDeleteError(error.message || "Unable to delete this company.");
    } finally {
      setDeletingId(null);
    }
  }

  return (
    <div className="student-feature-page admin-page">
      <header className="student-feature-heading">
        <div>
          <p className="eyebrow">Administrator workspace</p>
          <h1>Company management</h1>
          <p>List, create, update and remove company profiles using the admin company API.</p>
        </div>
        {!isFormOpen && (
          <button className="button button-primary" onClick={openCreateForm} type="button">
            Add company
          </button>
        )}
      </header>

      {notice && <p className="student-inline-message student-inline-success" role="status">{notice}</p>}
      {deleteError && <p className="student-inline-message student-inline-error" role="alert">{deleteError}</p>}

      {isFormOpen && (
        <section className="student-feature-panel company-job-form-panel" aria-labelledby="company-form-title">
          <div className="student-feature-panel-heading">
            <div>
              <p className="eyebrow">Company profile</p>
              <h2 id="company-form-title">{editingId == null ? "Create company" : "Edit company"}</h2>
            </div>
          </div>
          {formError && <p className="student-inline-message student-inline-error" role="alert">{formError}</p>}
          <form className="company-job-form" onSubmit={handleSubmit}>
            <label>
              Company name
              <input autoComplete="organization" maxLength={150} name="companyName" onChange={updateField} required value={form.companyName} />
            </label>
            <label>
              Industry
              <input maxLength={100} name="industry" onChange={updateField} required value={form.industry} />
            </label>
            <label>
              Website
              <input autoComplete="url" maxLength={255} name="website" onChange={updateField} placeholder="https://example.com" type="url" value={form.website} />
            </label>
            <label>
              Location
              <input maxLength={150} name="location" onChange={updateField} value={form.location} />
            </label>
            <label>
              Company category
              <select name="companyCategory" onChange={updateField} value={form.companyCategory}>
                <option value="UNKNOWN">Unknown / unverified</option>
                <option value="PRODUCT_BASED">Product-based</option>
                <option value="SERVICE_BASED">Service-based</option>
              </select>
            </label>
            <label className="company-job-form-wide">
              Description
              <textarea maxLength={2000} name="description" onChange={updateField} rows={4} value={form.description} />
            </label>
            <div className="company-job-form-actions company-job-form-wide">
              <button className="button button-primary" disabled={isSaving} type="submit">
                {isSaving ? "Saving..." : editingId == null ? "Create company" : "Save changes"}
              </button>
              <button className="button button-quiet" disabled={isSaving} onClick={closeForm} type="button">
                Cancel
              </button>
            </div>
          </form>
        </section>
      )}

      <section className="student-feature-panel" aria-labelledby="companies-list-title">
        <div className="student-feature-panel-heading">
          <div>
            <p className="eyebrow">Organization records</p>
            <h2 id="companies-list-title">Companies</h2>
          </div>
          {companies && <span className="student-panel-count">{companies.length} total</span>}
        </div>
        {isLoading ? (
          <div className="student-page-loading" role="status" aria-live="polite">
            <span className="student-loading-indicator" aria-hidden="true" />
            <span>Loading companies...</span>
          </div>
        ) : loadError ? (
          <div className="student-inline-alert" role="alert">
            <span>{loadError}</span>
            <button className="button button-quiet" onClick={() => setAttempt((current) => current + 1)} type="button">
              Retry
            </button>
          </div>
        ) : companies.length === 0 ? (
          <div className="student-feature-empty">
            <div>
              <h3>No companies found</h3>
              <p>The companies API returned no company profiles.</p>
            </div>
          </div>
        ) : (
          <div className="admin-record-list">
            {companies.map((company) => (
              <article className="admin-record-card" key={company.id}>
                <div className="admin-record-heading">
                  <div>
                    <p className="eyebrow">Company #{company.id}</p>
                    <h3>{company.companyName}</h3>
                    <p>{company.industry} · {(company.companyCategory || "UNKNOWN").replaceAll("_", " ")}</p>
                  </div>
                </div>
                <dl className="company-applicant-details admin-record-details">
                  <div><dt>Location</dt><dd>{company.location || "Not provided"}</dd></div>
                  <div><dt>Website</dt><dd>{company.website || "Not provided"}</dd></div>
                  <div><dt>Created</dt><dd>{formatDate(company.createdAt)}</dd></div>
                  <div className="admin-record-wide"><dt>Description</dt><dd>{company.description || "Not provided"}</dd></div>
                </dl>
                <div className="company-managed-job-actions">
                  <button className="button button-secondary" disabled={deletingId !== null} onClick={() => openEditForm(company)} type="button">
                    Edit company
                  </button>
                  <button className="button button-quiet company-delete-button" disabled={deletingId !== null} onClick={() => handleDelete(company)} type="button">
                    {deletingId === company.id ? "Deleting..." : "Delete company"}
                  </button>
                </div>
              </article>
            ))}
          </div>
        )}
      </section>
    </div>
  );
}
