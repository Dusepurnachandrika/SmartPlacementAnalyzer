import { useEffect, useMemo, useRef, useState } from "react";
import {
  buildExternalJobSearches,
  COMMON_JOB_ROLES,
  EXPERIENCE_FILTERS,
  getSuggestedJobRoles,
  validateJobFinderCriteria,
  WORK_MODE_FILTERS,
} from "../utils/jobFinder.js";
import { getStudentSkills } from "../api/apiClient.js";

const DEFAULT_LOCATION = "India";
const DEFAULT_ROLE = COMMON_JOB_ROLES[0];

export default function StudentJobFinderPage() {
  const [suggestedRoles, setSuggestedRoles] = useState([DEFAULT_ROLE]);
  const [targetRole, setTargetRole] = useState(DEFAULT_ROLE);
  const [searchKeywords, setSearchKeywords] = useState(DEFAULT_ROLE);
  const [location, setLocation] = useState(DEFAULT_LOCATION);
  const [experience, setExperience] = useState("fresher");
  const [workMode, setWorkMode] = useState("any");
  const [skillLoadMessage, setSkillLoadMessage] = useState("");
  const [validationMessage, setValidationMessage] = useState("");
  const [searchedCriteria, setSearchedCriteria] = useState(null);
  const roleWasEdited = useRef(false);

  useEffect(() => {
    const controller = new AbortController();
    getStudentSkills({ signal: controller.signal })
      .then((response) => {
        if (!Array.isArray(response?.skills)) {
          throw new Error("The server returned an invalid skills response.");
        }
        if (controller.signal.aborted) {
          return;
        }

        const suggestions = getSuggestedJobRoles(response.skills);
        setSuggestedRoles(suggestions);
        if (!roleWasEdited.current) {
          setTargetRole(suggestions[0]);
          setSearchKeywords(suggestions[0]);
        }
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setSkillLoadMessage(
            error.message || "Your skills could not be loaded. You can still search manually.",
          );
        }
      });

    return () => controller.abort();
  }, []);

  const roleOptions = useMemo(
    () => [...new Set([...suggestedRoles, ...COMMON_JOB_ROLES])],
    [suggestedRoles],
  );
  const externalSearches = searchedCriteria
    ? buildExternalJobSearches(searchedCriteria)
    : [];

  function clearSearchResults() {
    setValidationMessage("");
    setSearchedCriteria(null);
  }

  function handleTargetRoleChange(event) {
    const nextRole = event.target.value;
    roleWasEdited.current = true;
    setTargetRole(nextRole);
    setSearchKeywords(nextRole);
    clearSearchResults();
  }

  function handleSearch(event) {
    event.preventDefault();
    const criteria = { role: searchKeywords, location, experience, workMode };
    const error = validateJobFinderCriteria(criteria);
    if (error) {
      setValidationMessage(error);
      setSearchedCriteria(null);
      return;
    }

    setValidationMessage("");
    setSearchedCriteria({
      ...criteria,
      role: criteria.role.trim(),
      location: criteria.location.trim(),
    });
  }

  return (
    <div className="student-feature-page">
      <header className="student-feature-heading">
        <div>
          <p className="eyebrow">Student workspace</p>
          <h1>External Job Finder</h1>
          <p>Build a search from your skills, then explore listings on trusted job platforms.</p>
        </div>
      </header>

      <section className="student-feature-panel job-finder-panel" aria-labelledby="job-finder-form-title">
        <div className="student-feature-panel-heading">
          <div>
            <p className="eyebrow">Search criteria</p>
            <h2 id="job-finder-form-title">Find opportunities beyond this workspace</h2>
          </div>
        </div>

        {suggestedRoles[0] !== DEFAULT_ROLE && (
          <p className="job-finder-suggestion" role="status">
            Suggested from your saved skills: <strong>{suggestedRoles.join(", ")}</strong>
          </p>
        )}
        {skillLoadMessage && (
          <p className="job-finder-skill-note" role="status">{skillLoadMessage}</p>
        )}

        <form className="job-finder-form" noValidate onSubmit={handleSearch}>
          <div className="job-finder-fields">
            <div className="job-finder-field">
              <label htmlFor="job-finder-target-role">Target role</label>
              <select
                id="job-finder-target-role"
                onChange={handleTargetRoleChange}
                value={targetRole}
              >
                {roleOptions.map((role) => (
                  <option key={role} value={role}>{role}</option>
                ))}
              </select>
            </div>

            <div className="job-finder-field">
              <label htmlFor="job-finder-keywords">Search role / keywords</label>
              <input
                autoComplete="off"
                id="job-finder-keywords"
                maxLength={100}
                onChange={(event) => {
                  roleWasEdited.current = true;
                  setSearchKeywords(event.target.value);
                  clearSearchResults();
                }}
                value={searchKeywords}
              />
              <span className="job-finder-hint">Edit the suggested search phrase if needed.</span>
            </div>

            <div className="job-finder-field">
              <label htmlFor="job-finder-location">Location</label>
              <input
                autoComplete="address-level2"
                id="job-finder-location"
                maxLength={80}
                onChange={(event) => {
                  setLocation(event.target.value);
                  clearSearchResults();
                }}
                placeholder="City, state, or country"
                value={location}
              />
            </div>

            <div className="job-finder-field">
              <label htmlFor="job-finder-experience">Experience</label>
              <select
                id="job-finder-experience"
                onChange={(event) => {
                  setExperience(event.target.value);
                  clearSearchResults();
                }}
                value={experience}
              >
                {EXPERIENCE_FILTERS.map(({ value, label }) => (
                  <option key={value} value={value}>{label}</option>
                ))}
              </select>
            </div>

            <div className="job-finder-field">
              <label htmlFor="job-finder-work-mode">Work mode</label>
              <select
                id="job-finder-work-mode"
                onChange={(event) => {
                  setWorkMode(event.target.value);
                  clearSearchResults();
                }}
                value={workMode}
              >
                {WORK_MODE_FILTERS.map(({ value, label }) => (
                  <option key={value} value={value}>{label}</option>
                ))}
              </select>
            </div>
          </div>

          {validationMessage && (
            <p className="student-inline-message student-inline-error" role="alert">
              {validationMessage}
            </p>
          )}

          <div className="job-finder-submit-row">
            <button className="button button-primary job-finder-search-button" type="submit">
              Search external jobs
            </button>
            <span>Searches open on the selected platform; listings and applications stay there.</span>
          </div>
        </form>
      </section>

      {searchedCriteria && (
        <section className="job-finder-results" aria-live="polite">
          <div className="student-feature-panel job-finder-criteria" aria-labelledby="job-finder-criteria-title">
            <div>
              <p className="eyebrow">Selected search</p>
              <h2 id="job-finder-criteria-title">{searchedCriteria.role}</h2>
            </div>
            <dl className="job-finder-criteria-list">
              <div><dt>Location</dt><dd>{searchedCriteria.location}</dd></div>
              <div>
                <dt>Experience</dt>
                <dd>{EXPERIENCE_FILTERS.find(({ value }) => value === searchedCriteria.experience)?.label}</dd>
              </div>
              <div>
                <dt>Work mode</dt>
                <dd>{WORK_MODE_FILTERS.find(({ value }) => value === searchedCriteria.workMode)?.label}</dd>
              </div>
            </dl>
          </div>

          <div className="job-finder-platform-grid">
            {externalSearches.map((platform) => (
              <article className="job-finder-platform-card" key={platform.id}>
                <div>
                  <p className="eyebrow">External platform</p>
                  <h2>{platform.name}</h2>
                  <p>
                    View matching listings on {platform.name}. Review each listing and apply
                    directly through the platform.
                  </p>
                </div>
                <div className="job-finder-platform-actions">
                  <a
                    className="button button-primary"
                    href={platform.url}
                    rel="noopener noreferrer"
                    target="_blank"
                  >
                    View Jobs
                  </a>
                  <a
                    className="button button-quiet"
                    href={platform.url}
                    rel="noopener noreferrer"
                    target="_blank"
                  >
                    Apply on {platform.name}
                  </a>
                </div>
              </article>
            ))}
          </div>
          <p className="job-finder-disclaimer">
            Smart Placement does not scrape or verify external listings. Availability and applications
            are managed by each job platform.
          </p>
        </section>
      )}
    </div>
  );
}
