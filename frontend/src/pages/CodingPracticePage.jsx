import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { getCodingProblems, getCodingTopics } from "../api/apiClient.js";
import PageNavigation from "../components/PageNavigation.jsx";

const PAGE_SIZE = 12;

const PLATFORM_LABELS = {
  LEETCODE: "LeetCode",
  GEEKSFORGEEKS: "GeeksforGeeks",
  CODEFORCES: "Codeforces",
  HACKERRANK: "HackerRank",
  CUSTOM: "Original catalog",
};

function LoadError({ message, onRetry }) {
  return (
    <div className="coding-state coding-state-error" role="alert">
      <div>
        <h2>We could not load the coding catalog</h2>
        <p>{message}</p>
        <button className="button button-primary" onClick={onRetry} type="button">
          Try again
        </button>
      </div>
    </div>
  );
}

function CodingProblemCard({ problem }) {
  return (
    <article className="coding-problem-card">
      <div className="coding-problem-card-topline">
        <span className={`coding-difficulty coding-difficulty-${problem.difficulty.toLowerCase()}`}>
          {problem.difficulty}
        </span>
        <span className="coding-platform">{PLATFORM_LABELS[problem.platformReference] ?? problem.platformReference}</span>
      </div>
      <h2>
        <Link to={`/student/coding/problems/${encodeURIComponent(problem.slug)}`}>
          {problem.title}
        </Link>
      </h2>
      <ul className="coding-topic-list" aria-label="Problem topics">
        {problem.topics.map((topic) => (
          <li key={topic.slug}>{topic.name}</li>
        ))}
      </ul>
      <Link
        className="coding-problem-card-link"
        to={`/student/coding/problems/${encodeURIComponent(problem.slug)}`}
      >
        View problem <span aria-hidden="true">&rarr;</span>
      </Link>
    </article>
  );
}

export default function CodingPracticePage() {
  const [topics, setTopics] = useState([]);
  const [topicsError, setTopicsError] = useState("");
  const [topicsRequest, setTopicsRequest] = useState(0);
  const [searchInput, setSearchInput] = useState("");
  const [filters, setFilters] = useState({
    q: "",
    difficulty: "",
    topic: "",
    platform: "",
  });
  const [page, setPage] = useState(0);
  const [problemPage, setProblemPage] = useState(null);
  const [problemError, setProblemError] = useState("");
  const [isLoading, setIsLoading] = useState(true);
  const [problemsRequest, setProblemsRequest] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    getCodingTopics({ signal: controller.signal })
      .then((response) => {
        if (!Array.isArray(response)) {
          throw new Error("The server returned an invalid topic list.");
        }
        if (!controller.signal.aborted) {
          setTopics(response);
          setTopicsError("");
        }
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setTopics([]);
          setTopicsError(error.message || "An unexpected error occurred.");
        }
      });

    return () => controller.abort();
  }, [topicsRequest]);

  useEffect(() => {
    const controller = new AbortController();
    setIsLoading(true);
    setProblemError("");

    getCodingProblems({ ...filters, page, size: PAGE_SIZE, signal: controller.signal })
      .then((response) => {
        if (!response || !Array.isArray(response.content)) {
          throw new Error("The server returned an invalid problem list.");
        }
        if (!controller.signal.aborted) {
          setProblemPage(response);
        }
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setProblemPage(null);
          setProblemError(error.message || "An unexpected error occurred.");
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) {
          setIsLoading(false);
        }
      });

    return () => controller.abort();
  }, [filters, page, problemsRequest]);

  function applySearch(event) {
    event.preventDefault();
    setFilters((current) => ({ ...current, q: searchInput.trim() }));
    setPage(0);
  }

  function updateFilter(name, value) {
    setFilters((current) => ({ ...current, [name]: value }));
    setPage(0);
  }

  function clearFilters() {
    setSearchInput("");
    setFilters({ q: "", difficulty: "", topic: "", platform: "" });
    setPage(0);
  }

  return (
    <div className="coding-page">
      <header className="coding-page-heading">
        <div>
          <p className="eyebrow">Student workspace</p>
          <h1>Coding practice</h1>
          <p>Browse original catalog descriptions and discover related problems by topic and difficulty.</p>
        </div>
        {problemPage && (
          <div className="coding-result-count" aria-live="polite">
            <strong>{problemPage.totalElements}</strong>
            <span>problems</span>
          </div>
        )}
      </header>

      <section className="coding-catalog-panel" aria-label="Search and filter problems">
        <form className="coding-search-form" onSubmit={applySearch}>
          <label className="coding-search-field">
            <span>Search by title</span>
            <input
              type="search"
              value={searchInput}
              onChange={(event) => setSearchInput(event.target.value)}
              maxLength={100}
              placeholder="For example, binary search"
            />
          </label>
          <button className="button button-primary" type="submit">Search</button>
        </form>

        <div className="coding-filter-grid">
          <label className="coding-filter-field">
            <span>Difficulty</span>
            <select
              value={filters.difficulty}
              onChange={(event) => updateFilter("difficulty", event.target.value)}
            >
              <option value="">All difficulties</option>
              <option value="EASY">Easy</option>
              <option value="MEDIUM">Medium</option>
              <option value="HARD">Hard</option>
            </select>
          </label>
          <label className="coding-filter-field">
            <span>Topic</span>
            <select
              value={filters.topic}
              onChange={(event) => updateFilter("topic", event.target.value)}
            >
              <option value="">All topics</option>
              {topics.map((topic) => (
                <option key={topic.slug} value={topic.slug}>{topic.name}</option>
              ))}
            </select>
          </label>
          <label className="coding-filter-field">
            <span>Platform reference</span>
            <select
              value={filters.platform}
              onChange={(event) => updateFilter("platform", event.target.value)}
            >
              <option value="">All references</option>
              <option value="LEETCODE">LeetCode</option>
              <option value="GEEKSFORGEEKS">GeeksforGeeks</option>
              <option value="CODEFORCES">Codeforces</option>
              <option value="HACKERRANK">HackerRank</option>
              <option value="CUSTOM">Original catalog</option>
            </select>
          </label>
          <button className="button button-quiet coding-clear-button" onClick={clearFilters} type="button">
            Clear filters
          </button>
        </div>
        {topicsError && (
          <div className="coding-inline-error" role="alert">
            <span>Topic filters are unavailable: {topicsError}</span>
            <button type="button" onClick={() => setTopicsRequest((value) => value + 1)}>
              Retry topics
            </button>
          </div>
        )}
      </section>

      {isLoading ? (
        <div className="coding-state" role="status" aria-live="polite">
          <span className="student-loading-indicator" aria-hidden="true" />
          <div>
            <h2>Loading problems</h2>
            <p>Retrieving the current catalog.</p>
          </div>
        </div>
      ) : problemError ? (
        <LoadError
          message={problemError}
          onRetry={() => setProblemsRequest((value) => value + 1)}
        />
      ) : problemPage?.content.length ? (
        <>
          <div className="coding-problem-grid">
            {problemPage.content.map((problem) => (
              <CodingProblemCard key={problem.id} problem={problem} />
            ))}
          </div>
          <PageNavigation
            page={problemPage.page}
            totalPages={problemPage.totalPages}
            hasNext={problemPage.hasNext}
            hasPrevious={problemPage.hasPrevious}
            onPageChange={setPage}
            label="Coding problem pages"
          />
        </>
      ) : (
        <section className="coding-state coding-empty-state">
          <div>
            <h2>No problems match these filters</h2>
            <p>Try a different search or clear some filters to see more of the catalog.</p>
            <button className="button button-quiet" onClick={clearFilters} type="button">
              Clear filters
            </button>
          </div>
        </section>
      )}
    </div>
  );
}
