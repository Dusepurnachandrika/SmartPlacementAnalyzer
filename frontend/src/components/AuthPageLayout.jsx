import { Link } from "react-router-dom";

export default function AuthPageLayout({
  eyebrow,
  title,
  description,
  children,
  footer,
}) {
  return (
    <main className="auth-page">
      <section className="auth-intro" aria-label="About Smart Placement">
        <Link className="brand brand-link auth-brand" to="/" aria-label="Smart Placement">
          <span className="brand-mark" aria-hidden="true">SP</span>
          <span className="brand-copy">
            <strong>Smart Placement</strong>
            <span>Skills &amp; career workspace</span>
          </span>
        </Link>
        <div className="intro-content">
          <p className="eyebrow eyebrow-light">Make your next move count</p>
          <h1>Build skills. Find opportunity. Move forward.</h1>
          <p className="intro-description">
            One workspace for placement journeys, company opportunities, and
            the people who bring them together.
          </p>
          <div className="intro-points" aria-label="Workspace highlights">
            <span><span className="point-check" aria-hidden="true">+</span> A clearer view of your next step</span>
            <span><span className="point-check" aria-hidden="true">+</span> Tools shaped around your role</span>
            <span><span className="point-check" aria-hidden="true">+</span> Progress you can build on</span>
          </div>
        </div>
        <p className="intro-note">A focused foundation for placement readiness.</p>
      </section>

      <section className="auth-form-region">
        <div className="auth-card">
          <p className="eyebrow">{eyebrow}</p>
          <h2>{title}</h2>
          <p className="auth-description">{description}</p>
          {children}
          <div className="auth-footer">{footer}</div>
        </div>
      </section>
    </main>
  );
}
