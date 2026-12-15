import { Component, useEffect, useState } from "react";
import Editor from "@monaco-editor/react";
import {
  executeCode,
  getCodingSubmissionHistory,
  submitCodingSolution,
} from "../api/apiClient.js";
import "./CodingCodeEditor.css";

export const CODING_LANGUAGES = [
  { id: "java", apiId: "JAVA", label: "Java" },
  { id: "python", apiId: "PYTHON", label: "Python" },
  { id: "c", apiId: "C", label: "C" },
  { id: "cpp", apiId: "CPP", label: "C++" },
  { id: "javascript", apiId: "JAVASCRIPT", label: "JavaScript" },
];

export const CODING_STARTER_CODE = {
  java: `public class Main {
    public static void main(String[] args) {
    }
}`,
  python: `def main():
    pass


if __name__ == "__main__":
    main()
`,
  c: `#include <stdio.h>

int main(void) {
    return 0;
}`,
  cpp: `#include <iostream>

int main() {
    return 0;
}`,
  javascript: `function main() {
}

main();
`,
};

function draftStorageKey(problemSlug, language) {
  return `smart-placement.coding-draft.${encodeURIComponent(problemSlug)}.${language}`;
}

function languageStorageKey(problemSlug) {
  return `smart-placement.coding-language.${encodeURIComponent(problemSlug)}`;
}

function loadDraftState(problemSlug) {
  const drafts = { ...CODING_STARTER_CODE };

  try {
    for (const { id } of CODING_LANGUAGES) {
      const savedCode = window.sessionStorage.getItem(draftStorageKey(problemSlug, id));
      if (savedCode !== null) {
        drafts[id] = savedCode;
      }
    }

    const savedLanguage = window.sessionStorage.getItem(languageStorageKey(problemSlug));
    const language = CODING_LANGUAGES.some(({ id }) => id === savedLanguage)
      ? savedLanguage
      : "java";
    return { drafts, language, storageUnavailable: false };
  } catch {
    return { drafts, language: "java", storageUnavailable: true };
  }
}

function executionErrorMessage(error) {
  switch (error?.status) {
    case 400:
      return "The code or input was not accepted. Check it and try again.";
    case 401:
      return "Your session has expired. Sign in again to run code.";
    case 403:
      return "Only student accounts can run code.";
    case 503:
      return "The code execution service is temporarily unavailable. Try again shortly.";
    case 504:
      return "Execution timed out. Check your program and try again.";
    default:
      return "We could not run your code right now. Please try again.";
  }
}

function ExecutionOutput({ label, value }) {
  return (
    <div className="coding-execution-output">
      <h4>{label}</h4>
      <pre><code>{value || "No output."}</code></pre>
    </div>
  );
}

class EditorErrorBoundary extends Component {
  state = { hasError: false };

  static getDerivedStateFromError() {
    return { hasError: true };
  }

  render() {
    if (this.state.hasError) {
      return (
        <div className="coding-editor-error" role="alert">
          <p>The code editor could not be loaded.</p>
          <button className="button button-quiet" onClick={this.props.onRetry} type="button">
            Retry editor
          </button>
        </div>
      );
    }

    return this.props.children;
  }
}

export default function CodingCodeEditor({ problemSlug }) {
  const [draftState, setDraftState] = useState(() => loadDraftState(problemSlug));
  const [editorRetry, setEditorRetry] = useState(0);
  const [storageUnavailable, setStorageUnavailable] = useState(
    draftState.storageUnavailable,
  );
  const [stdin, setStdin] = useState("");
  const [isExecuting, setIsExecuting] = useState(false);
  const [executionResult, setExecutionResult] = useState(null);
  const [executionError, setExecutionError] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [submissionResult, setSubmissionResult] = useState(null);
  const [submissionError, setSubmissionError] = useState("");
  const [submissionHistory, setSubmissionHistory] = useState([]);
  const [historyError, setHistoryError] = useState("");
  const { drafts, language } = draftState;
  const selectedLanguage = CODING_LANGUAGES.find((item) => item.id === language);
  const sourceCode = drafts[language] ?? CODING_STARTER_CODE[language];

  useEffect(() => {
    const controller = new AbortController();
    setHistoryError("");
    getCodingSubmissionHistory(problemSlug, { page: 0, size: 20, signal: controller.signal })
      .then((response) => {
        if (!controller.signal.aborted) {
          setSubmissionHistory(Array.isArray(response?.content) ? response.content : []);
        }
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setSubmissionHistory([]);
          setHistoryError(error.message || "Submission history could not be loaded.");
        }
      });
    return () => controller.abort();
  }, [problemSlug]);

  function chooseLanguage(nextLanguage) {
    setDraftState((current) => ({ ...current, language: nextLanguage }));
    try {
      window.sessionStorage.setItem(languageStorageKey(problemSlug), nextLanguage);
    } catch {
      setStorageUnavailable(true);
    }
  }

  function updateCode(nextCode) {
    const code = nextCode ?? "";
    setDraftState((current) => ({
      ...current,
      drafts: { ...current.drafts, [language]: code },
    }));
    try {
      window.sessionStorage.setItem(draftStorageKey(problemSlug, language), code);
    } catch {
      setStorageUnavailable(true);
    }
  }

  async function runCode() {
    setIsExecuting(true);
    setExecutionResult(null);
    setExecutionError("");
    try {
      const result = await executeCode({
        language: selectedLanguage.apiId,
        sourceCode,
        stdin,
      });
      setExecutionResult(result);
    } catch (error) {
      setExecutionError(executionErrorMessage(error));
    } finally {
      setIsExecuting(false);
    }
  }

  async function submitCode() {
    setIsSubmitting(true);
    setSubmissionResult(null);
    setSubmissionError("");
    try {
      const result = await submitCodingSolution(problemSlug, {
        language: selectedLanguage.apiId,
        sourceCode,
      });
      setSubmissionResult(result);
      setSubmissionHistory((current) => [result, ...current].slice(0, 20));
    } catch (error) {
      setSubmissionError(executionErrorMessage(error));
    } finally {
      setIsSubmitting(false);
    }
  }

  return (
    <section className="coding-editor-panel" aria-label="Code editor">
      <header className="coding-editor-toolbar">
        <div>
          <p className="eyebrow">Practice workspace</p>
          <h2>Code editor</h2>
        </div>
        <label className="coding-language-select">
          <span>Language</span>
          <select
            value={language}
            onChange={(event) => chooseLanguage(event.target.value)}
            aria-label="Programming language"
          >
            {CODING_LANGUAGES.map((item) => (
              <option key={item.id} value={item.id}>{item.label}</option>
            ))}
          </select>
        </label>
      </header>
      {storageUnavailable && (
        <p className="coding-storage-warning" role="status">
          Browser storage is unavailable. Drafts remain editable but may not be retained after leaving this page.
        </p>
      )}
      <EditorErrorBoundary
        key={`${problemSlug}-${editorRetry}`}
        onRetry={() => setEditorRetry((current) => current + 1)}
      >
        <div className="coding-monaco-shell">
          <Editor
            height="100%"
            language={language}
            value={sourceCode}
            onChange={updateCode}
            loading={(
              <div className="coding-editor-loading" role="status" aria-live="polite">
                <span className="student-loading-indicator" aria-hidden="true" />
                <span>Loading {selectedLanguage.label} editor...</span>
              </div>
            )}
            key={`${problemSlug}-${language}`}
            options={{
              ariaLabel: `${selectedLanguage.label} code editor`,
              automaticLayout: true,
              fontSize: 14,
              minimap: { enabled: false },
              padding: { top: 16, bottom: 16 },
              scrollBeyondLastLine: false,
              tabSize: 4,
              wordWrap: "on",
            }}
          />
        </div>
      </EditorErrorBoundary>
      <div className="coding-execution-controls">
        <label className="coding-stdin-field" htmlFor="coding-stdin">
          <span>Standard input (optional)</span>
          <textarea
            id="coding-stdin"
            value={stdin}
            onChange={(event) => setStdin(event.target.value)}
            maxLength={16_384}
            rows={4}
            placeholder="Enter input your program should read"
          />
        </label>
        <div className="coding-action-buttons">
          <button
            className="button button-primary coding-run-button"
            type="button"
            onClick={runCode}
            disabled={isExecuting || isSubmitting}
          >
            {isExecuting ? "Running..." : "Run code"}
          </button>
          <button
            className="button button-quiet coding-submit-button"
            type="button"
            onClick={submitCode}
            disabled={isExecuting || isSubmitting}
          >
            {isSubmitting ? "Submitting..." : "Submit code"}
          </button>
        </div>
      </div>
      <section
        className="coding-execution-panel"
        aria-label="Execution output"
        aria-busy={isExecuting}
      >
        <h3>Execution output</h3>
        {isExecuting ? (
          <p className="coding-execution-loading" role="status" aria-live="polite">
            <span className="student-loading-indicator" aria-hidden="true" />
            Running your code...
          </p>
        ) : executionError ? (
          <p className="coding-execution-error" role="alert">{executionError}</p>
        ) : executionResult ? (
          <>
            <dl className="coding-execution-metadata">
              <div>
                <dt>Status</dt>
                <dd className={`coding-execution-status coding-execution-status-${executionResult.status?.toLowerCase()}`}>
                  {executionResult.status ?? "Unknown"}
                </dd>
              </div>
              <div>
                <dt>Exit code</dt>
                <dd>{executionResult.exitCode ?? "Not reported"}</dd>
              </div>
              <div>
                <dt>Execution time</dt>
                <dd>
                  {Number.isFinite(executionResult.executionTimeMs)
                    ? `${executionResult.executionTimeMs} ms`
                    : "Not reported"}
                </dd>
              </div>
            </dl>
            <ExecutionOutput label="Standard output" value={executionResult.stdout} />
            <ExecutionOutput label="Standard error" value={executionResult.stderr} />
            <ExecutionOutput label="Compilation output" value={executionResult.compileOutput} />
          </>
        ) : (
          <p className="coding-execution-empty">Run your code to see its output here.</p>
        )}
      </section>
      <section className="coding-submission-panel" aria-label="Submission result">
        <h3>Submission</h3>
        {isSubmitting ? (
          <p className="coding-execution-loading" role="status">Running test cases...</p>
        ) : submissionError ? (
          <p className="coding-execution-error" role="alert">{submissionError}</p>
        ) : submissionResult ? (
          <div className="coding-submission-result">
            <strong className={`coding-verdict coding-verdict-${submissionResult.verdict?.toLowerCase()}`}>
              {submissionResult.verdict?.replaceAll("_", " ") ?? "UNKNOWN"}
            </strong>
            <span>{submissionResult.passedTestCases}/{submissionResult.totalTestCases} test cases passed</span>
          </div>
        ) : (
          <p className="coding-execution-empty">Submit code to validate all test cases.</p>
        )}
      </section>
      <section className="coding-history-panel" aria-label="Submission history">
        <h3>Submission history</h3>
        {historyError ? (
          <p className="coding-execution-error" role="alert">{historyError}</p>
        ) : submissionHistory.length === 0 ? (
          <p className="coding-execution-empty">No submissions for this problem yet.</p>
        ) : (
          <ul className="coding-history-list">
            {submissionHistory.map((submission) => (
              <li key={submission.id}>
                <strong className={`coding-verdict coding-verdict-${submission.verdict?.toLowerCase()}`}>
                  {submission.verdict?.replaceAll("_", " ")}
                </strong>
                <span>{submission.language}</span>
                <span>{submission.passedTestCases}/{submission.totalTestCases}</span>
                {submission.submittedAt && (
                  <time dateTime={submission.submittedAt}>
                    {new Date(submission.submittedAt).toLocaleString()}
                  </time>
                )}
              </li>
            ))}
          </ul>
        )}
      </section>
      <p className="coding-editor-note">
        Code drafts are saved in this browser session.
      </p>
    </section>
  );
}
