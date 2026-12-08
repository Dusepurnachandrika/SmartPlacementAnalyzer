import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { getCodingProblemBySlug } from "../api/apiClient.js";
import CodingCodeEditor from "../components/CodingCodeEditor.jsx";

const PLATFORM_LABELS = {
  LEETCODE: "LeetCode",
  GEEKSFORGEEKS: "GeeksforGeeks",
  CODEFORCES: "Codeforces",
  HACKERRANK: "HackerRank",
  CUSTOM: "Original catalog",
};

function ProblemLoadError({ message, onRetry }) {
  return (
    <section className="coding-state coding-state-error" role="alert">
      <div>
        <h1>Problem unavailable</h1>
        <p>{message}</p>
        <button className="button button-primary" onClick={onRetry} type="button">
          Try again
        </button>
      </div>
    </section>
  );
}

export default function CodingProblemDetailPage() {
  const { slug } = useParams();
  const [problem, setProblem] = useState(null);
  const [errorMessage, setErrorMessage] = useState("");
  const [isLoading, setIsLoading] = useState(true);
  const [requestNumber, setRequestNumber] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    setIsLoading(true);
    setErrorMessage("");

    getCodingProblemBySlug(slug, { signal: controller.signal })
      .then((response) => {
        if (!response || response.slug !== slug) {
          throw new Error("The server returned an invalid problem.");
        }
        if (!controller.signal.aborted) {
          setProblem(response);
        }
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setProblem(null);
          setErrorMessage(error.message || "An unexpected error occurred.");
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) {
          setIsLoading(false);
        }
      });

    return () => controller.abort();
  }, [slug, requestNumber]);

  if (isLoading) {
    return (
      <div className="coding-state" role="status" aria-live="polite">
        <span className="student-loading-indicator" aria-hidden="true" />
        <div>
          <h1>Loading problem</h1>
          <p>Retrieving the problem details.</p>
        </div>
      </div>
    );
  }
  if (errorMessage || !problem) {
    return (
      <div className="coding-page">
        <Link className="coding-back-link" to="/student/coding">&larr; Back to coding practice</Link>
        <ProblemLoadError
          message={errorMessage || "No problem details were returned."}
          onRetry={() => setRequestNumber((value) => value + 1)}
        />
      </div>
    );
  }

  return (
    <article className="coding-detail-page">
      <Link className="coding-back-link" to="/student/coding">&larr; Back to coding practice</Link>
      <header className="coding-detail-heading">
        <div>
          <p className="eyebrow">Curated problem</p>
          <h1>{problem.title}</h1>
          <div className="coding-detail-meta">
            <span className={`coding-difficulty coding-difficulty-${problem.difficulty.toLowerCase()}`}>
              {problem.difficulty}
            </span>
            <span className="coding-platform">
              Reference: {PLATFORM_LABELS[problem.platformReference] ?? problem.platformReference}
            </span>
          </div>
        </div>
        {problem.externalUrl && (
          <a
            className="button button-quiet coding-external-link"
            href={problem.externalUrl}
            target="_blank"
            rel="noopener noreferrer"
          >
            View external reference <span aria-hidden="true">&#8599;</span>
          </a>
        )}
      </header>

      <ul className="coding-topic-list coding-detail-topics" aria-label="Problem topics">
        {problem.topics.map((topic) => <li key={topic.slug}>{topic.name}</li>)}
      </ul>

      <div className="coding-detail-layout">
        <div className="coding-detail-main">
          <section className="coding-detail-section">
            <h2>Problem statement</h2>
            <p className="coding-problem-statement">{problem.statement}</p>
          </section>
          <section className="coding-detail-section">
            <h2>Input</h2>
            <p>{problem.inputDescription}</p>
          </section>
          <section className="coding-detail-section">
            <h2>Output</h2>
            <p>{problem.outputDescription}</p>
          </section>
          <section className="coding-detail-section">
            <h2>Constraints</h2>
            <p className="coding-constraints">{problem.constraints}</p>
          </section>
          <section className="coding-detail-section">
            <h2>Examples</h2>
            <div className="coding-example-list">
              {problem.examples.map((example) => (
                <article className="coding-example" key={example.order}>
                  <h3>Example {example.order}</h3>
                  <div>
                    <span>Input</span>
                    <pre><code>{example.input}</code></pre>
                  </div>
                  <div>
                    <span>Expected output</span>
                    <pre><code>{example.expectedOutput}</code></pre>
                  </div>
                  {example.explanation && <p>{example.explanation}</p>}
                </article>
              ))}
            </div>
          </section>
          <section className="coding-detail-section">
            <h2>Hints</h2>
            <ol className="coding-hint-list">
              {problem.hints.map((hint) => <li key={hint.order}>{hint.text}</li>)}
            </ol>
          </section>
          <p className="coding-attribution-note">
            Problem descriptions are original catalog content. External references are links only; no platform affiliation is implied.
          </p>
        </div>
        <CodingCodeEditor key={problem.slug} problemSlug={problem.slug} />
      </div>
    </article>
  );
}
