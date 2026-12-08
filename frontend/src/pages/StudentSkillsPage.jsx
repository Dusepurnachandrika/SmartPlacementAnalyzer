import { useEffect, useState } from "react";
import { getStudentSkills, replaceStudentSkills } from "../api/apiClient.js";

const MAX_SKILLS = 50;
const MAX_SKILL_LENGTH = 80;

function sameSkills(left, right) {
  return left.length === right.length && left.every((skill, index) => skill === right[index]);
}

function SkillsLoading() {
  return (
    <section className="student-page-state" role="status" aria-live="polite">
      <span className="student-loading-indicator" aria-hidden="true" />
      <div>
        <h1>Loading your skills</h1>
        <p>Your saved skills are being retrieved.</p>
      </div>
    </section>
  );
}

export default function StudentSkillsPage() {
  const [savedSkills, setSavedSkills] = useState([]);
  const [draftSkills, setDraftSkills] = useState([]);
  const [newSkill, setNewSkill] = useState("");
  const [loadError, setLoadError] = useState("");
  const [saveError, setSaveError] = useState("");
  const [validationError, setValidationError] = useState("");
  const [savedMessage, setSavedMessage] = useState("");
  const [isLoading, setIsLoading] = useState(true);
  const [isSaving, setIsSaving] = useState(false);
  const [loadAttempt, setLoadAttempt] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    setIsLoading(true);
    setLoadError("");

    getStudentSkills({ signal: controller.signal })
      .then((response) => {
        if (!Array.isArray(response?.skills)) {
          throw new Error("The server returned an invalid skills response.");
        }
        if (!controller.signal.aborted) {
          setSavedSkills(response.skills);
          setDraftSkills(response.skills);
        }
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setLoadError(error.message || "Unable to load your skills.");
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) {
          setIsLoading(false);
        }
      });

    return () => controller.abort();
  }, [loadAttempt]);

  function addSkill(event) {
    event.preventDefault();
    setValidationError("");
    setSaveError("");
    setSavedMessage("");

    const normalizedName = newSkill.trim();
    if (!normalizedName) {
      setValidationError("Enter a skill name before adding it.");
      return;
    }
    if (normalizedName.length > MAX_SKILL_LENGTH) {
      setValidationError(`Skill names must be ${MAX_SKILL_LENGTH} characters or fewer.`);
      return;
    }
    if (draftSkills.some((skill) => skill.toLowerCase() === normalizedName.toLowerCase())) {
      setValidationError("That skill is already in your list.");
      return;
    }
    if (draftSkills.length >= MAX_SKILLS) {
      setValidationError(`You can add up to ${MAX_SKILLS} skills.`);
      return;
    }

    setDraftSkills((current) => [...current, normalizedName]);
    setNewSkill("");
  }

  function removeSkill(skillToRemove) {
    setDraftSkills((current) => current.filter((skill) => skill !== skillToRemove));
    setValidationError("");
    setSaveError("");
    setSavedMessage("");
  }

  function discardChanges() {
    setDraftSkills(savedSkills);
    setValidationError("");
    setSaveError("");
    setSavedMessage("");
  }

  async function saveSkills(event) {
    event.preventDefault();
    setIsSaving(true);
    setSaveError("");
    setSavedMessage("");

    try {
      const response = await replaceStudentSkills(draftSkills);
      if (!Array.isArray(response?.skills)) {
        throw new Error("The server returned an invalid skills response.");
      }
      setSavedSkills(response.skills);
      setDraftSkills(response.skills);
      setSavedMessage("Your skills have been saved.");
    } catch (error) {
      setSaveError(error.message || "Unable to save your skills. Please try again.");
    } finally {
      setIsSaving(false);
    }
  }

  if (isLoading) {
    return <SkillsLoading />;
  }

  if (loadError) {
    return (
      <section className="student-page-state student-page-error" role="alert">
        <div className="student-dashboard-state-icon" aria-hidden="true">!</div>
        <div>
          <p className="eyebrow">Skills unavailable</p>
          <h1>We could not load your skills</h1>
          <p>{loadError}</p>
          <button
            className="button button-primary student-retry-button"
            onClick={() => setLoadAttempt((current) => current + 1)}
            type="button"
          >
            Try again
          </button>
        </div>
      </section>
    );
  }

  const hasChanges = !sameSkills(savedSkills, draftSkills);

  return (
    <div className="student-feature-page">
      <header className="student-feature-heading">
        <div>
          <p className="eyebrow">Student workspace</p>
          <h1>My skills</h1>
          <p>Keep your skills current to make job matching more useful.</p>
        </div>
        <span className="student-panel-count">{draftSkills.length} / {MAX_SKILLS}</span>
      </header>

      <section className="student-feature-panel" aria-labelledby="skills-list-title">
        <div className="student-feature-panel-heading">
          <div>
            <p className="eyebrow">Your profile</p>
            <h2 id="skills-list-title">Skills in your profile</h2>
          </div>
          <span className="student-muted-caption">
            Skill names are trimmed and compared without case sensitivity.
          </span>
        </div>

        {draftSkills.length > 0 ? (
          <ul className="student-skills-list">
            {draftSkills.map((skill) => (
              <li className="student-skill-item" key={skill}>
                <span className="student-skill-item-name">{skill}</span>
                <button
                  aria-label={`Remove ${skill}`}
                  className="student-remove-skill"
                  disabled={isSaving}
                  onClick={() => removeSkill(skill)}
                  type="button"
                >
                  Remove
                </button>
              </li>
            ))}
          </ul>
        ) : (
          <div className="student-feature-empty">
            <span className="student-empty-mark" aria-hidden="true">+</span>
            <div>
              <h3>No skills added yet</h3>
              <p>Add your first skill below. You can save an empty list to clear your profile skills.</p>
            </div>
          </div>
        )}

        <form className="student-add-skill-form" onSubmit={addSkill}>
          <div className="student-add-skill-input">
            <label htmlFor="new-skill">Add a skill</label>
            <input
              autoComplete="off"
              disabled={isSaving || draftSkills.length >= MAX_SKILLS}
              id="new-skill"
              maxLength={MAX_SKILL_LENGTH + 1}
              onChange={(event) => {
                setNewSkill(event.target.value);
                setValidationError("");
              }}
              placeholder="For example, Java or Data Analysis"
              value={newSkill}
            />
            <span className="student-input-hint">Up to {MAX_SKILL_LENGTH} characters</span>
          </div>
          <button
            className="button button-secondary"
            disabled={isSaving || draftSkills.length >= MAX_SKILLS}
            type="submit"
          >
            Add skill
          </button>
        </form>

        {validationError && (
          <p className="student-inline-message student-inline-error" role="alert">
            {validationError}
          </p>
        )}
        {saveError && (
          <p className="student-inline-message student-inline-error" role="alert">
            {saveError}
          </p>
        )}
        {savedMessage && (
          <p className="student-inline-message student-inline-success" role="status">
            {savedMessage}
          </p>
        )}

        <div className="student-skill-actions">
          <p className="student-muted-caption">
            {hasChanges ? "You have unsaved changes." : "Your list is up to date."}
          </p>
          <div>
            <button
              className="button button-quiet"
              disabled={!hasChanges || isSaving}
              onClick={discardChanges}
              type="button"
            >
              Discard
            </button>
            <button
              className="button button-primary"
              disabled={!hasChanges || isSaving}
              onClick={saveSkills}
              type="button"
            >
              {isSaving ? "Saving..." : saveError ? "Retry save" : "Save changes"}
            </button>
          </div>
        </div>
      </section>
    </div>
  );
}
