import { useState } from "react";
import { Link } from "react-router-dom";
import AuthPageLayout from "../components/AuthPageLayout.jsx";
import { registerRequest } from "../api/apiClient.js";

export default function RegisterPage() {
  const [fullName, setFullName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [errorMessage, setErrorMessage] = useState("");
  const [successMessage, setSuccessMessage] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage("");
    setSuccessMessage("");

    if (!fullName.trim()) {
      setErrorMessage("Enter your full name.");
      return;
    }
    if (password.length < 8 || password.length > 72) {
      setErrorMessage("Password must be between 8 and 72 characters.");
      return;
    }

    setIsSubmitting(true);
    try {
      const response = await registerRequest({
        fullName: fullName.trim(),
        email: email.trim(),
        password,
      });
      setSuccessMessage(
        response.message || "If registration can be completed, the account is now available.",
      );
      setPassword("");
    } catch (error) {
      setErrorMessage(error.message || "Unable to complete registration. Please try again.");
    } finally {
      setIsSubmitting(false);
    }
  }

  return (
    <AuthPageLayout
      eyebrow="Get started"
      title="Create your student account"
      description="Set up your account to begin your placement journey."
      footer={
        <p>
          Already registered? <Link to="/login">Sign in</Link>
        </p>
      }
    >
      <form className="auth-form" onSubmit={handleSubmit}>
        {errorMessage && (
          <div className="form-message form-message-error" role="alert">
            {errorMessage}
          </div>
        )}
        {successMessage && (
          <div className="form-message form-message-success" role="status">
            {successMessage}
          </div>
        )}

        <div className="form-field">
          <label htmlFor="register-name">Full name</label>
          <input
            autoComplete="name"
            id="register-name"
            maxLength={100}
            name="fullName"
            onChange={(event) => setFullName(event.target.value)}
            placeholder="Your name"
            required
            type="text"
            value={fullName}
          />
        </div>

        <div className="form-field">
          <label htmlFor="register-email">Email address</label>
          <input
            autoComplete="email"
            id="register-email"
            maxLength={254}
            name="email"
            onChange={(event) => setEmail(event.target.value)}
            placeholder="you@example.com"
            required
            type="email"
            value={email}
          />
        </div>

        <div className="form-field">
          <div className="field-label-row">
            <label htmlFor="register-password">Password</label>
            <span className="field-hint">8-72 characters</span>
          </div>
          <input
            autoComplete="new-password"
            id="register-password"
            maxLength={72}
            minLength={8}
            name="password"
            onChange={(event) => setPassword(event.target.value)}
            required
            type="password"
            value={password}
          />
        </div>

        <button className="button button-primary button-wide" disabled={isSubmitting} type="submit">
          {isSubmitting ? "Creating account..." : "Create account"}
        </button>
        <p className="form-footnote">Public registration creates a student account.</p>
      </form>
    </AuthPageLayout>
  );
}
