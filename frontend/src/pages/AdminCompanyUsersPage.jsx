import { useState } from "react";
import { createCompanyUser } from "../api/apiClient.js";

const EMPTY_FORM = {
  fullName: "",
  email: "",
  password: "",
};

export default function AdminCompanyUsersPage() {
  const [form, setForm] = useState(EMPTY_FORM);
  const [errorMessage, setErrorMessage] = useState("");
  const [success, setSuccess] = useState(null);
  const [isSubmitting, setIsSubmitting] = useState(false);

  function updateField(event) {
    const { name, value } = event.target;
    setForm((current) => ({ ...current, [name]: value }));
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage("");
    setSuccess(null);

    const request = {
      fullName: form.fullName.trim(),
      email: form.email.trim(),
      password: form.password,
    };
    if (request.password.length < 8 || request.password.length > 72) {
      setErrorMessage("Password must be between 8 and 72 characters.");
      return;
    }

    setForm(EMPTY_FORM);
    setIsSubmitting(true);
    try {
      const created = await createCompanyUser(request);
      setSuccess({
        id: created.id,
        fullName: created.fullName,
        email: created.email,
        role: created.role,
      });
    } catch (error) {
      setErrorMessage(error.message || "Unable to create the company user.");
    } finally {
      setIsSubmitting(false);
    }
  }

  return (
    <div className="student-feature-page admin-page">
      <header className="student-feature-heading">
        <div>
          <p className="eyebrow">Administrator workspace</p>
          <h1>Company account management</h1>
          <p>Create a COMPANY-role user through the existing admin-only account endpoint.</p>
        </div>
        <span className="role-badge role-badge-large">ADMIN</span>
      </header>

      <section className="student-feature-panel" aria-labelledby="create-company-user-title">
        <div className="student-feature-panel-heading">
          <div>
            <p className="eyebrow">New account</p>
            <h2 id="create-company-user-title">Create company user</h2>
          </div>
        </div>
        <p className="admin-info-message">
          The backend assigns the COMPANY role automatically; this form does not allow choosing a role.
          The current API supports account creation only, not account listing, editing or deletion.
        </p>
        {errorMessage && (
          <p className="student-inline-message student-inline-error" role="alert">{errorMessage}</p>
        )}
        {success && (
          <div className="student-inline-message student-inline-success" role="status">
            Created {success.role} account {success.fullName} ({success.email}), ID {success.id}.
          </div>
        )}
        <form className="company-job-form admin-company-user-form" onSubmit={handleSubmit}>
          <label>
            Full name
            <input autoComplete="name" maxLength={100} name="fullName" onChange={updateField} required value={form.fullName} />
          </label>
          <label>
            Email
            <input autoComplete="email" maxLength={254} name="email" onChange={updateField} required type="email" value={form.email} />
          </label>
          <label className="company-job-form-wide">
            Temporary password
            <input
              autoComplete="new-password"
              maxLength={72}
              minLength={8}
              name="password"
              onChange={updateField}
              required
              type="password"
              value={form.password}
            />
            <span className="student-muted-caption">Minimum 8 and maximum 72 characters. It is cleared when you submit.</span>
          </label>
          <div className="company-job-form-actions company-job-form-wide">
            <button className="button button-primary" disabled={isSubmitting} type="submit">
              {isSubmitting ? "Creating account..." : "Create company account"}
            </button>
          </div>
        </form>
      </section>
    </div>
  );
}
