import { useEffect, useMemo, useRef, useState } from "react";
import { Link } from "react-router-dom";
import {
  buildExternalJobSearches,
  COMPANY_CATEGORY_FILTERS,
  COMMON_JOB_ROLES,
  EXPERIENCE_FILTERS,
  getSuggestedJobRoles,
  OPPORTUNITY_FILTERS,
  toExperienceRequirement,
  toOpportunityType,
  validateJobFinderCriteria,
  WORK_MODE_FILTERS,
} from "../utils/jobFinder.js";
import { getJobsPage, getStudentSkills, searchExternalOpportunities } from "../api/apiClient.js";
import ExternalRemoteListings from "../components/ExternalRemoteListings.jsx";

const DEFAULT_LOCATION = "India";
const DEFAULT_ROLE = COMMON_JOB_ROLES[0];

export default function StudentJobFinderPage() {
  const [suggestedRoles, setSuggestedRoles] = useState([DEFAULT_ROLE]);
  const [targetRole, setTargetRole] = useState(DEFAULT_ROLE);
  const [searchKeywords, setSearchKeywords] = useState(DEFAULT_ROLE);
  const [location, setLocation] = useState(DEFAULT_LOCATION);
  const [remoteCountry, setRemoteCountry] = useState("IN");
  const [experience, setExperience] = useState("fresher");
  const [workMode, setWorkMode] = useState("any");
  const [opportunityType, setOpportunityType] = useState("any");
  const [companyCategory, setCompanyCategory] = useState("any");
  const [skills, setSkills] = useState("");
  const [skillLoadMessage, setSkillLoadMessage] = useState("");
  const [validationMessage, setValidationMessage] = useState("");
  const [searchedCriteria, setSearchedCriteria] = useState(null);
  const [internalJobs, setInternalJobs] = useState([]);
  const [internalJobsError, setInternalJobsError] = useState("");
  const [isSearchingInternal, setIsSearchingInternal] = useState(false);
  const [externalResult, setExternalResult] = useState(null);
  const [externalError, setExternalError] = useState("");
  const [isSearchingExternal, setIsSearchingExternal] = useState(false);
  const [externalRequestedPage, setExternalRequestedPage] = useState(1);
  const externalSearchController = useRef(null);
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

    return () => {
      controller.abort();
      externalSearchController.current?.abort();
    };
  }, []);

  const roleOptions = useMemo(
    () => [...new Set([...suggestedRoles, ...COMMON_JOB_ROLES])],
    [suggestedRoles],
  );
  const externalSearches = searchedCriteria
    ? buildExternalJobSearches(searchedCriteria)
    : [];

  function clearSearchResults() {
    externalSearchController.current?.abort();
    externalSearchController.current = null;
    setValidationMessage("");
    setSearchedCriteria(null);
    setExternalResult(null);
    setExternalError("");
    setIsSearchingExternal(false);
  }

  function handleTargetRoleChange(event) {
    const nextRole = event.target.value;
    roleWasEdited.current = true;
    setTargetRole(nextRole);
    setSearchKeywords(nextRole);
    clearSearchResults();
  }

  async function handleSearch(event) {
    event.preventDefault();
    const criteria = {
      role: searchKeywords,
      location,
      remoteCountry,
      experience,
      workMode,
      opportunityType,
      companyCategory,
      skills,
    };
    const error = validateJobFinderCriteria(criteria);
    if (error) {
      setValidationMessage(error);
      setSearchedCriteria(null);
      return;
    }

    setValidationMessage("");
    const normalizedCriteria = {
      ...criteria,
      role: criteria.role.trim(),
      location: criteria.location.trim(),
      remoteCountry: criteria.remoteCountry.trim().toUpperCase(),
      skills: criteria.skills.trim(),
      opportunityType: toOpportunityType(experience, opportunityType) ?? "any",
    };
    externalSearchController.current?.abort();
    externalSearchController.current = null;
    setSearchedCriteria(normalizedCriteria);
    setExternalResult(null);
    setExternalError("");
    setExternalRequestedPage(1);
    setIsSearchingExternal(false);
    setInternalJobs([]);
    setInternalJobsError("");
    setIsSearchingInternal(true);
    try {
      const response = await getJobsPage(0, 20, {
        status: "OPEN",
        opportunityType: toOpportunityType(experience, opportunityType),
        companyCategory: companyCategory === "any" ? undefined : companyCategory,
        workMode: workMode === "any" ? undefined : workMode.toUpperCase(),
        experienceRequirement: toExperienceRequirement(experience, opportunityType),
        targetRole: normalizedCriteria.role,
        skills: normalizedCriteria.skills || undefined,
        location: normalizedCriteria.location,
      });
      if (!Array.isArray(response?.content)) {
        throw new Error("The server returned an invalid internal opportunity list.");
      }
      setInternalJobs(response.content);
    } catch (requestError) {
      setInternalJobsError(requestError.message || "Unable to load SmartPlacement opportunities.");
    } finally {
      setIsSearchingInternal(false);
    }
  }

  async function searchRemoteListings(page = 1) {
    if (!searchedCriteria) {
      return;
    }
    if (!/^[A-Za-z]{2}$/.test(searchedCriteria.remoteCountry)) {
      setExternalError("Enter a valid two-letter country code for Himalayas listings.");
      return;
    }

    externalSearchController.current?.abort();
    const controller = new AbortController();
    externalSearchController.current = controller;
    setExternalRequestedPage(page);
    setExternalError("");
    setIsSearchingExternal(true);
    try {
      const experience = {
        fresher: "FRESHER",
        "entry-level": "ENTRY_LEVEL",
        experienced: "EXPERIENCED",
      }[searchedCriteria.experience] ?? "ANY";
      const opportunityType = searchedCriteria.opportunityType === "any"
        ? "ANY"
        : searchedCriteria.opportunityType;
      const response = await searchExternalOpportunities({
        role: searchedCriteria.role,
        skills: searchedCriteria.skills,
        country: searchedCriteria.remoteCountry,
        experience,
        opportunityType,
        page,
      }, { signal: controller.signal });
      if (!Array.isArray(response?.jobs)) {
        throw new Error("The server returned an invalid remote listing response.");
      }

      setExternalResult((previous) => {
        if (page === 1 || !previous) {
          return response;
        }
        const byId = new Map(previous.jobs.map((job) => [job.providerId, job]));
        for (const job of response.jobs) {
          byId.set(job.providerId, job);
        }
        return { ...response, jobs: [...byId.values()] };
      });
    } catch (requestError) {
      if (!controller.signal.aborted) {
        setExternalError(requestError.message || "Unable to load Himalayas remote listings.");
      }
    } finally {
      if (!controller.signal.aborted) {
        setIsSearchingExternal(false);
      }
    }
  }

  function retryRemoteListings() {
    void searchRemoteListings(externalRequestedPage);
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
              <label htmlFor="himalayas-country">Country for remote listings</label>
              <input
                autoComplete="country"
                id="himalayas-country"
                maxLength={2}
                onChange={(event) => {
                  setRemoteCountry(event.target.value.toUpperCase());
                  clearSearchResults();
                }}
                placeholder="IN"
                value={remoteCountry}
              />
              <span className="job-finder-hint">Two-letter country code; city-level matching is not provided.</span>
            </div>

            <div className="job-finder-field">
              <label htmlFor="job-finder-experience">Experience</label>
              <select
                id="job-finder-experience"
                onChange={(event) => {
                  const nextExperience = event.target.value;
                  setExperience(nextExperience);
                  if (nextExperience === "internship") {
                    setOpportunityType("INTERNSHIP");
                  } else if (experience === "internship" && opportunityType === "INTERNSHIP") {
                    setOpportunityType("any");
                  }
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
              <label htmlFor="job-finder-opportunity-type">Opportunity type</label>
              <select
                id="job-finder-opportunity-type"
                onChange={(event) => {
                  const nextOpportunityType = event.target.value;
                  setOpportunityType(nextOpportunityType);
                  if (nextOpportunityType === "INTERNSHIP") {
                    setExperience("internship");
                  } else if (experience === "internship") {
                    setExperience("any");
                  }
                  clearSearchResults();
                }}
                value={opportunityType}
              >
                {OPPORTUNITY_FILTERS.map(({ value, label }) => (
                  <option key={value} value={value}>{label}</option>
                ))}
              </select>
            </div>

            <div className="job-finder-field">
              <label htmlFor="job-finder-company-category">Company type</label>
              <select
                id="job-finder-company-category"
                onChange={(event) => {
                  setCompanyCategory(event.target.value);
                  clearSearchResults();
                }}
                value={companyCategory}
              >
                {COMPANY_CATEGORY_FILTERS.map(({ value, label }) => (
                  <option key={value} value={value}>{label}</option>
                ))}
              </select>
            </div>

            <div className="job-finder-field">
              <label htmlFor="job-finder-skills">Skills</label>
              <input
                autoComplete="off"
                id="job-finder-skills"
                maxLength={200}
                onChange={(event) => {
                  setSkills(event.target.value);
                  clearSearchResults();
                }}
                placeholder="e.g. Java, Spring Boot"
                value={skills}
              />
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
            <button className="button button-primary job-finder-search-button" disabled={isSearchingInternal} type="submit">
              {isSearchingInternal ? "Searching..." : "Search opportunities"}
            </button>
            <span>External searches open on their platforms. SmartPlacement listings are shown separately.</span>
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
              <div><dt>Remote country</dt><dd>{searchedCriteria.remoteCountry}</dd></div>
              <div><dt>Skills</dt><dd>{searchedCriteria.skills || "Any"}</dd></div>
              <div>
                <dt>Opportunity</dt>
                <dd>{OPPORTUNITY_FILTERS.find(({ value }) => value === searchedCriteria.opportunityType)?.label}</dd>
              </div>
              <div>
                <dt>Company type</dt>
                <dd>{COMPANY_CATEGORY_FILTERS.find(({ value }) => value === searchedCriteria.companyCategory)?.label}</dd>
              </div>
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

          <section className="student-feature-panel" aria-labelledby="internal-opportunities-title">
            <div className="student-feature-panel-heading">
              <div>
                <p className="eyebrow">Internal listings</p>
                <h2 id="internal-opportunities-title">SmartPlacement jobs and internships</h2>
              </div>
              <span className="student-panel-count">{internalJobs.length} found</span>
            </div>
            {isSearchingInternal ? (
              <p role="status">Searching internal listings...</p>
            ) : internalJobsError ? (
              <p className="student-inline-message student-inline-error" role="alert">{internalJobsError}</p>
            ) : internalJobs.length === 0 ? (
              <p className="student-section-empty">No internal listings match these filters. External platform links are below.</p>
            ) : (
              <div className="student-job-listing-grid">
                {internalJobs.map((job) => (
                  <article className="student-job-listing-card" key={job.id}>
                    <div className="student-job-listing-heading">
                      <div>
                        <p className="eyebrow">{job.opportunityType || job.jobType}</p>
                        <h3>{job.title}</h3>
                        <p>{job.companyName || `Company #${job.companyId}`} · {job.location}</p>
                      </div>
                    </div>
                    <p className="student-job-listing-description">{job.description}</p>
                    <p className="student-muted-caption">
                      {(job.companyCategory || "UNKNOWN").replaceAll("_", " ")}
                      {job.workMode ? ` · ${job.workMode.replaceAll("_", " ")}` : ""}
                      {job.requiredSkills ? ` · Skills: ${job.requiredSkills}` : ""}
                    </p>
                    <Link className="button button-secondary" to={`/student/jobs/${job.id}`}>
                      View and apply
                    </Link>
                  </article>
                ))}
              </div>
            )}
          </section>

          <ExternalRemoteListings
            canSearch={Boolean(searchedCriteria.role)}
            error={externalError}
            hasMore={Boolean(
              externalResult &&
              externalResult.page < 100 &&
              externalResult.page * externalResult.pageSize < externalResult.totalCount
            )}
            isLoading={isSearchingExternal}
            onLoadMore={() => void searchRemoteListings(externalResult.page + 1)}
            onRetry={retryRemoteListings}
            onSearch={() => void searchRemoteListings(1)}
            result={externalResult}
          />

          <div className="job-finder-platform-grid">
            {externalSearches.map((platform) => (
              <article className="job-finder-platform-card" key={platform.id}>
                <div>
                  <p className="eyebrow">External platform</p>
                  <h2>{platform.name}</h2>
                  <p>
                    {platform.criteriaNote
                      ? platform.criteriaNote
                      : `View matching listings on ${platform.name}. Review each listing and apply directly through the platform.`}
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
                    Open {platform.name} search
                  </a>
                </div>
              </article>
            ))}
          </div>
          <p className="job-finder-disclaimer">
            SmartPlacement does not scrape or fabricate external listings. Availability and platform
            filters are controlled by each provider, so senior-role exclusions and experience matches
            cannot be guaranteed. We use platform-specific filters where available and search terms elsewhere.
          </p>
        </section>
      )}
    </div>
  );
}
