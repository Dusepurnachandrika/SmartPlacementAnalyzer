function safeHttpsUrl(value) {
  if (typeof value !== "string") {
    return null;
  }
  try {
    const url = new URL(value);
    return url.protocol === "https:" && url.hostname && !url.username && !url.password
      ? value
      : null;
  } catch {
    return null;
  }
}

function formatAmount(value) {
  const amount = Number(value);
  return Number.isFinite(amount) ? amount.toLocaleString() : null;
}

function formatSalary(job) {
  const minimum = formatAmount(job.minSalary);
  const maximum = formatAmount(job.maxSalary);
  if (!minimum && !maximum) {
    return null;
  }

  const range = minimum && maximum
    ? `${minimum}–${maximum}`
    : minimum || maximum;
  const currency = typeof job.currency === "string" ? `${job.currency} ` : "";
  const period = typeof job.salaryPeriod === "string" ? ` / ${job.salaryPeriod}` : "";
  return `${currency}${range}${period}`;
}

function formatDate(value) {
  if (!value || Number.isNaN(Date.parse(value))) {
    return null;
  }
  return new Date(value).toLocaleDateString();
}

export default function ExternalRemoteListings({
  result,
  isLoading,
  error,
  canSearch,
  hasMore,
  onSearch,
  onRetry,
  onLoadMore,
}) {
  const jobs = Array.isArray(result?.jobs) ? result.jobs : [];

  return (
    <section className="student-feature-panel external-remote-panel" aria-labelledby="himalayas-listings-title">
      <div className="student-feature-panel-heading">
        <div>
          <p className="eyebrow">External remote listings · Himalayas</p>
          <h2 id="himalayas-listings-title">Remote opportunities</h2>
        </div>
        <span className="student-panel-count">{result ? `${jobs.length} shown` : "Not searched"}</span>
      </div>

      <p className="external-remote-disclaimer">
        Results come from Himalayas. Country, experience and opportunity filters are applied where
        supported; your city, work mode and company type are not. Check each listing's location
        restrictions and eligibility on the original site.
      </p>
      <a
        className="button button-quiet"
        href="https://himalayas.app/jobs"
        rel="noopener noreferrer"
        target="_blank"
      >
        Browse jobs on Himalayas
      </a>

      <button className="button button-primary" disabled={!canSearch || isLoading} onClick={onSearch} type="button">
        {isLoading && !result ? "Searching..." : "Search Listings"}
      </button>

      {isLoading && (
        <p className="external-remote-status" role="status">Loading remote listings from Himalayas...</p>
      )}
      {error && (
        <div className="student-inline-message student-inline-error" role="alert">
          <p>{error}</p>
          <button className="button button-quiet" disabled={isLoading} onClick={onRetry} type="button">
            Retry
          </button>
        </div>
      )}
      {result && !isLoading && !error && jobs.length === 0 && (
        <p className="student-section-empty" role="status">
          No active remote listings matched these criteria. Try another role or country.
        </p>
      )}

      {jobs.length > 0 && (
        <div className="external-remote-listing-grid">
          {jobs.map((job) => {
            const applicationLink = safeHttpsUrl(job.applicationLink);
            const salary = formatSalary(job);
            const publishedDate = formatDate(job.publishedAt);
            return (
              <article className="student-job-listing-card external-remote-listing-card" key={job.providerId}>
                <div>
                  <p className="eyebrow">Remote · Himalayas</p>
                  <h3>{job.title}</h3>
                  {job.company && <p>{job.company}</p>}
                </div>
                <dl className="external-remote-details">
                  {job.seniority?.length > 0 && (
                    <div><dt>Seniority</dt><dd>{job.seniority.join(", ")}</dd></div>
                  )}
                  {job.employmentType && (
                    <div><dt>Employment type</dt><dd>{job.employmentType}</dd></div>
                  )}
                  {salary && <div><dt>Salary</dt><dd>{salary}</dd></div>}
                  {publishedDate && <div><dt>Published</dt><dd>{publishedDate}</dd></div>}
                  {job.locationRestrictions?.length > 0 && (
                    <div><dt>Location restrictions</dt><dd>{job.locationRestrictions.join(", ")}</dd></div>
                  )}
                </dl>
                {applicationLink && (
                  <a
                    className="button button-secondary"
                    href={applicationLink}
                    rel="noopener noreferrer"
                    target="_blank"
                  >
                    Apply Now
                  </a>
                )}
              </article>
            );
          })}
        </div>
      )}

      {hasMore && !error && (
        <button className="button button-quiet external-remote-more" disabled={isLoading} onClick={onLoadMore} type="button">
          {isLoading ? "Loading..." : "Load more"}
        </button>
      )}
    </section>
  );
}
