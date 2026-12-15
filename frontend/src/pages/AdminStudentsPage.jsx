import { useEffect, useState } from "react";
import {
  createStudent,
  deleteStudent,
  getStudents,
  updateStudent,
} from "../api/apiClient.js";

const EMPTY_FORM = {
  fullName: "",
  email: "",
  phone: "",
  branch: "",
  graduationYear: "",
  cgpa: "",
};

function toFormValues(student) {
  return {
    fullName: student.fullName ?? "",
    email: student.email ?? "",
    phone: student.phone ?? "",
    branch: student.branch ?? "",
    graduationYear: student.graduationYear ?? "",
    cgpa: student.cgpa ?? "",
  };
}

function toRequest(form) {
  return {
    fullName: form.fullName.trim(),
    email: form.email.trim(),
    phone: form.phone.trim() || null,
    branch: form.branch.trim() || null,
    graduationYear: form.graduationYear === "" ? null : Number(form.graduationYear),
    cgpa: form.cgpa === "" ? null : Number(form.cgpa),
  };
}

export default function AdminStudentsPage() {
  const [students, setStudents] = useState(null);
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
    getStudents({ signal: controller.signal })
      .then((response) => {
        if (!Array.isArray(response)) {
          throw new Error("The server returned an invalid student list.");
        }
        if (!controller.signal.aborted) {
          setStudents(response);
        }
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setStudents(null);
          setLoadError(error.message || "Unable to load student profiles.");
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) {
          setIsLoading(false);
        }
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

  function openEditForm(student) {
    setEditingId(student.id);
    setForm(toFormValues(student));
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
    const request = toRequest(form);
    if (request.cgpa != null && (request.cgpa < 0 || request.cgpa > 10)) {
      setFormError("CGPA must be between 0 and 10.");
      return;
    }
    if (
      request.graduationYear != null &&
      (request.graduationYear < 2020 || request.graduationYear > 2040)
    ) {
      setFormError("Graduation year must be between 2020 and 2040.");
      return;
    }

    setIsSaving(true);
    try {
      if (editingId == null) {
        await createStudent(request);
        setNotice("Student profile created.");
      } else {
        await updateStudent(editingId, request);
        setNotice("Student profile updated.");
      }
      setIsFormOpen(false);
      setEditingId(null);
      setForm(EMPTY_FORM);
      setAttempt((current) => current + 1);
    } catch (error) {
      setFormError(error.message || "Unable to save this student profile.");
    } finally {
      setIsSaving(false);
    }
  }

  async function handleDelete(student) {
    if (!window.confirm(`Delete the student profile for ${student.fullName}? This cannot be undone.`)) {
      return;
    }
    setDeletingId(student.id);
    setDeleteError("");
    setNotice("");
    try {
      await deleteStudent(student.id);
      setNotice("Student profile deleted.");
      setAttempt((current) => current + 1);
    } catch (error) {
      setDeleteError(error.message || "Unable to delete this student profile.");
    } finally {
      setDeletingId(null);
    }
  }

  return (
    <div className="student-feature-page admin-page">
      <header className="student-feature-heading">
        <div>
          <p className="eyebrow">Administrator workspace</p>
          <h1>Student management</h1>
          <p>View and maintain student profiles exposed by the admin student API.</p>
        </div>
        {!isFormOpen && (
          <button className="button button-primary" onClick={openCreateForm} type="button">
            Add student profile
          </button>
        )}
      </header>

      <p className="student-inline-message admin-info-message" role="note">
        Creating a student profile does not create login credentials; the backend exposes profile
        management here, not student-account creation.
      </p>
      {notice && <p className="student-inline-message student-inline-success" role="status">{notice}</p>}
      {deleteError && <p className="student-inline-message student-inline-error" role="alert">{deleteError}</p>}

      {isFormOpen && (
        <section className="student-feature-panel company-job-form-panel" aria-labelledby="student-form-title">
          <div className="student-feature-panel-heading">
            <div>
              <p className="eyebrow">Student profile</p>
              <h2 id="student-form-title">{editingId == null ? "Create profile" : "Edit profile"}</h2>
            </div>
          </div>
          {formError && <p className="student-inline-message student-inline-error" role="alert">{formError}</p>}
          <form className="company-job-form" onSubmit={handleSubmit}>
            <label>
              Full name
              <input autoComplete="name" maxLength={100} name="fullName" onChange={updateField} required value={form.fullName} />
            </label>
            <label>
              Profile email
              <input autoComplete="email" maxLength={254} name="email" onChange={updateField} required type="email" value={form.email} />
            </label>
            <label>
              Phone
              <input autoComplete="tel" maxLength={15} name="phone" onChange={updateField} value={form.phone} />
            </label>
            <label>
              Branch
              <input maxLength={50} name="branch" onChange={updateField} value={form.branch} />
            </label>
            <label>
              Graduation year
              <input max={2040} min={2020} name="graduationYear" onChange={updateField} type="number" value={form.graduationYear} />
            </label>
            <label>
              CGPA (0–10)
              <input max="10" min="0" name="cgpa" onChange={updateField} step="0.01" type="number" value={form.cgpa} />
            </label>
            <div className="company-job-form-actions company-job-form-wide">
              <button className="button button-primary" disabled={isSaving} type="submit">
                {isSaving ? "Saving..." : editingId == null ? "Create profile" : "Save changes"}
              </button>
              <button className="button button-quiet" disabled={isSaving} onClick={closeForm} type="button">
                Cancel
              </button>
            </div>
          </form>
        </section>
      )}

      <section className="student-feature-panel" aria-labelledby="students-list-title">
        <div className="student-feature-panel-heading">
          <div>
            <p className="eyebrow">Student records</p>
            <h2 id="students-list-title">Profiles</h2>
          </div>
          {students && <span className="student-panel-count">{students.length} total</span>}
        </div>
        {isLoading ? (
          <div className="student-page-loading" role="status" aria-live="polite">
            <span className="student-loading-indicator" aria-hidden="true" />
            <span>Loading student profiles...</span>
          </div>
        ) : loadError ? (
          <div className="student-inline-alert" role="alert">
            <span>{loadError}</span>
            <button className="button button-quiet" onClick={() => setAttempt((current) => current + 1)} type="button">
              Retry
            </button>
          </div>
        ) : students.length === 0 ? (
          <div className="student-feature-empty">
            <div>
              <h3>No student profiles</h3>
              <p>The admin student API returned no records.</p>
            </div>
          </div>
        ) : (
          <div className="admin-record-list">
            {students.map((student) => (
              <article className="admin-record-card" key={student.id}>
                <div className="admin-record-heading">
                  <div>
                    <p className="eyebrow">Student #{student.id}</p>
                    <h3>{student.fullName}</h3>
                    <p>{student.email}</p>
                  </div>
                </div>
                <dl className="company-applicant-details admin-record-details">
                  <div><dt>Phone</dt><dd>{student.phone || "Not provided"}</dd></div>
                  <div><dt>Branch</dt><dd>{student.branch || "Not provided"}</dd></div>
                  <div><dt>Graduation year</dt><dd>{student.graduationYear ?? "Not provided"}</dd></div>
                  <div><dt>CGPA</dt><dd>{student.cgpa ?? "Not provided"}</dd></div>
                </dl>
                <div className="company-managed-job-actions">
                  <button className="button button-secondary" disabled={deletingId !== null} onClick={() => openEditForm(student)} type="button">
                    Edit profile
                  </button>
                  <button className="button button-quiet company-delete-button" disabled={deletingId !== null} onClick={() => handleDelete(student)} type="button">
                    {deletingId === student.id ? "Deleting..." : "Delete profile"}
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
