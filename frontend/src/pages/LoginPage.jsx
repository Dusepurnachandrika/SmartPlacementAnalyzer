import { useState } from "react";
import { Link, useLocation, useNavigate } from "react-router-dom";
import AuthPageLayout from "../components/AuthPageLayout.jsx";
import { loginRequest } from "../api/apiClient.js";
import { useAuth } from "../context/AuthContext.jsx";
import { dashboardPathForRole } from "../routes/ProtectedRoutes.jsx";

export default function LoginPage() {
  const { signIn } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [errorMessage, setErrorMessage] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage("");
    setIsSubmitting(true);

    try {
      const loginResponse = await loginRequest({
        email: email.trim(),
        password,
      });
      signIn(loginResponse);
      const requestedPath = location.state?.from;
      navigate(
        typeof requestedPath === "string"
          ? requestedPath
          : dashboardPathForRole(loginResponse.role),
        { replace: true },
      );
    } catch (error) {
      setErrorMessage(error.message || "Unable to sign in. Please try again.");
    } finally {
      setIsSubmitting(false);
    }
  }

  return (
    <AuthPageLayout
      eyebrow="Welcome back"
      title="Sign in to your account"
      description="Use your account email and password to continue."
      footer={
        <p>
          New to Smart Placement? <Link to="/register">Create a student account</Link>
        </p>
      }
    >
      <form className="auth-form" onSubmit={handleSubmit}>
        {errorMessage && (
          <div className="form-message form-message-error" role="alert">
            {errorMessage}
          </div>
        )}

        <div className="form-field">
          <label htmlFor="login-email">Email address</label>
          <input
            autoComplete="email"
            id="login-email"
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
            <label htmlFor="login-password">Password</label>
            <span className="field-hint">Up to 72 characters</span>
          </div>
          <input
            autoComplete="current-password"
            id="login-password"
            maxLength={72}
            name="password"
            onChange={(event) => setPassword(event.target.value)}
            required
            type="password"
            value={password}
          />
        </div>

        <button className="button button-primary button-wide" disabled={isSubmitting} type="submit">
          {isSubmitting ? "Signing in..." : "Sign in"}
        </button>
      </form>
    </AuthPageLayout>
  );
}
