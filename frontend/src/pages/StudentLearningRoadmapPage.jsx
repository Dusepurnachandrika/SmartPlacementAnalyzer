import { useEffect, useState } from "react";
import {
  getStudentLearningRoadmap,
  updateMyStudentProfile,
  updateStudentLearningProgress,
} from "../api/apiClient.js";

const PROGRESS_STATUSES = ["NOT_STARTED", "IN_PROGRESS", "COMPLETED"];

function skillKey(skillName) {
  return skillName.trim().toLowerCase();
}

function formatLabel(value) {
  return value ? value.replaceAll("_", " ") : "Not available";
}

function formatPercentage(value) {
  const percentage = Number(value);
  return Number.isFinite(percentage) ? `${percentage.toFixed(2)}%` : "0.00%";
}

function validateRoadmapResponse(response) {
  return (
    response &&
    typeof response.studentName === "string" &&
    typeof response.totalRecommendedSkills === "number" &&
    typeof response.totalEstimatedDurationDays === "number" &&
    (response.targetRole == null || typeof response.targetRole === "string") &&
    Array.isArray(response.availableTargetRoles) &&
    typeof response.completedSkills === "number" &&
    typeof response.inProgressSkills === "number" &&
    typeof response.notStartedSkills === "number" &&
    typeof response.progressPercentage === "number" &&
    Number.isFinite(response.progressPercentage) &&
    Array.isArray(response.roadmap) &&
    response.roadmap.every((item) =>
      typeof item?.skillName === "string" &&
      typeof item.learningLevel === "string" &&
      typeof item.estimatedDurationDays === "number" &&
      typeof item.mastered === "boolean" &&
      PROGRESS_STATUSES.includes(item.progressStatus) &&
      Array.isArray(item.learningResources) &&
      item.learningResources.every((resource) =>
        typeof resource?.title === "string" && typeof resource.url === "string"
      ) &&
      Array.isArray(item.learningObjectives) &&
      item.learningObjectives.every((objective) => typeof objective === "string")
    )
  );
}

function RoadmapLoading() {
  return (
    <section className="student-page-state" role="status" aria-live="polite">
      <span className="student-loading-indicator" aria-hidden="true" />
      <div>
        <h1>Loading your learning roadmap</h1>
        <p>Your personalized skill recommendations are being retrieved.</p>
      </div>
    </section>
  );
}

function RoadmapSkillCard({
  item,
  index,
  stepNumber,
  selectedStatus,
  isSaving,
  savingThisSkill,
  saveError,
  savedMessage,
  onStatusChange,
  onSave,
}) {
  const selectId = `roadmap-progress-${index}`;

  return (
    <article className="learning-roadmap-card">
    {stepNumber != null && <p className="learning-sequence-label">Step {stepNumber}</p>}
      <div className="learning-roadmap-card-heading">
        <div>
          <span className={`learning-priority learning-priority-${item.priority?.toLowerCase() ?? "default"}`}>
            {formatLabel(item.priority)}
            {" priority"}
          </span>
          <h2>{item.skillName}</h2>
          {item.mastered && <span className="learning-mastered-label">Already in your skills</span>}
        </div>
        <span className={`learning-status-badge learning-status-${item.progressStatus.toLowerCase()}`}>
          {formatLabel(item.progressStatus)}
        </span>
      </div>

      <div className="learning-skill-metadata">
        <div>
          <span>Difficulty</span>
          <strong>{formatLabel(item.learningLevel)}</strong>
        </div>
        <div>
          <span>Estimated time</span>
          <strong>{item.estimatedDurationDays} {item.estimatedDurationDays === 1 ? "day" : "days"}</strong>
        </div>
      </div>

      {item.description && <p className="learning-skill-description">{item.description}</p>}

      {item.learningObjectives.length > 0 && (
        <section className="learning-roadmap-detail" aria-label={`${item.skillName} learning objectives`}>
          <h3>Learning objectives</h3>
          <ul className="learning-objective-list">
            {item.learningObjectives.map((objective) => <li key={objective}>{objective}</li>)}
          </ul>
        </section>
      )}

      <section className="learning-roadmap-detail" aria-label={`${item.skillName} learning resources`}>
        <h3>Learning resources</h3>
        {item.learningResources.length > 0 ? (
          <ul className="learning-resource-list">
            {item.learningResources.map((resource) => (
              <li key={`${resource.title}-${resource.url}`}>
                <a href={resource.url} target="_blank" rel="noopener noreferrer">
                  {resource.title}
                  <span aria-hidden="true">&#8599;</span>
                </a>
              </li>
            ))}
          </ul>
        ) : (
          <p className="learning-no-resources">No learning resources are available for this skill yet.</p>
        )}
      </section>

      <div className="learning-progress-controls">
        <div className="learning-progress-select">
          <label htmlFor={selectId}>Update progress</label>
          <select
            disabled={isSaving || item.mastered}
            id={selectId}
            onChange={(event) => onStatusChange(item, event.target.value)}
            value={selectedStatus}
          >
            {PROGRESS_STATUSES.map((status) => (
              <option key={status} value={status}>{formatLabel(status)}</option>
            ))}
          </select>
        </div>
        <button
          className="button button-primary"
          disabled={isSaving || item.mastered || selectedStatus === item.progressStatus}
          onClick={() => onSave(item)}
          type="button"
        >
          {savingThisSkill ? "Saving..." : saveError ? "Retry update" : "Save status"}
        </button>
      </div>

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
    </article>
  );
}

export default function StudentLearningRoadmapPage() {
  const [roadmapResponse, setRoadmapResponse] = useState(null);
  const [selectedStatuses, setSelectedStatuses] = useState({});
  const [saveErrors, setSaveErrors] = useState({});
  const [savedSkillKey, setSavedSkillKey] = useState("");
  const [loadingError, setLoadingError] = useState("");
  const [isLoading, setIsLoading] = useState(true);
  const [savingSkillKey, setSavingSkillKey] = useState("");
  const [loadAttempt, setLoadAttempt] = useState(0);
  const [selectedTargetRole, setSelectedTargetRole] = useState("");
  const [isSavingRole, setIsSavingRole] = useState(false);
  const [roleSaveError, setRoleSaveError] = useState("");
  const [roleSaveNotice, setRoleSaveNotice] = useState("");

  useEffect(() => {
    const controller = new AbortController();
    setIsLoading(true);
    setLoadingError("");

    getStudentLearningRoadmap({ signal: controller.signal })
      .then((response) => {
        if (!validateRoadmapResponse(response)) {
          throw new Error("The server returned an invalid learning roadmap response.");
        }
        if (!controller.signal.aborted) {
          setRoadmapResponse(response);
          setSelectedTargetRole(response.targetRole ?? "");
          setSelectedStatuses(
            Object.fromEntries(
              response.roadmap.map((item) => [skillKey(item.skillName), item.progressStatus]),
            ),
          );
          setSaveErrors({});
          setSavedSkillKey("");
        }
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setRoadmapResponse(null);
          setLoadingError(error.message || "Unable to load your learning roadmap.");
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) {
          setIsLoading(false);
        }
      });

    return () => controller.abort();
  }, [loadAttempt]);

  function handleStatusChange(item, status) {
    const key = skillKey(item.skillName);
    setSelectedStatuses((current) => ({ ...current, [key]: status }));
    setSaveErrors((current) => ({ ...current, [key]: "" }));
    setSavedSkillKey("");
  }

  async function handleTargetRoleSave(event) {
    event.preventDefault();
    if (!selectedTargetRole || !roadmapResponse?.availableTargetRoles.includes(selectedTargetRole)) {
      setRoleSaveError("Choose a supported target role.");
      return;
    }

    setIsSavingRole(true);
    setRoleSaveError("");
    setRoleSaveNotice("");
    try {
      const updatedProfile = await updateMyStudentProfile({ targetRole: selectedTargetRole });
      if (updatedProfile?.targetRole !== selectedTargetRole) {
        throw new Error("The server did not confirm the selected target role.");
      }
      setRoleSaveNotice("Your roadmap is being updated for this role.");
      setLoadAttempt((current) => current + 1);
    } catch (error) {
      setRoleSaveError(error.message || "Unable to save your target role.");
    } finally {
      setIsSavingRole(false);
    }
  }

  async function handleSaveProgress(item) {
    if (item.mastered) {
      return;
    }
    const key = skillKey(item.skillName);
    const status = selectedStatuses[key] ?? item.progressStatus;
    if (!PROGRESS_STATUSES.includes(status) || status === item.progressStatus) {
      return;
    }

    setSavingSkillKey(key);
    setSaveErrors((current) => ({ ...current, [key]: "" }));
    setSavedSkillKey("");

    try {
      const response = await updateStudentLearningProgress(item.skillName, status);
      if (
        !response ||
        typeof response.skillName !== "string" ||
        !PROGRESS_STATUSES.includes(response.progressStatus)
      ) {
        throw new Error("The server returned an invalid progress update response.");
      }

      const responseKey = skillKey(response.skillName);
      if (!roadmapResponse.roadmap.some((roadmapItem) =>
        skillKey(roadmapItem.skillName) === responseKey
      )) {
        throw new Error("The server returned a skill that is not in this roadmap.");
      }
      const updatedItems = roadmapResponse.roadmap.map((roadmapItem) =>
        skillKey(roadmapItem.skillName) === responseKey
          ? { ...roadmapItem, progressStatus: response.progressStatus }
          : roadmapItem,
      );
      const completedSkills = updatedItems.filter((roadmapItem) =>
        roadmapItem.progressStatus === "COMPLETED"
      ).length;
      const inProgressSkills = updatedItems.filter((roadmapItem) =>
        roadmapItem.progressStatus === "IN_PROGRESS"
      ).length;
      const notStartedSkills = updatedItems.filter((roadmapItem) =>
        roadmapItem.progressStatus === "NOT_STARTED"
      ).length;
      const progressPercentage = updatedItems.length === 0
        ? 0
        : Number(((completedSkills / updatedItems.length) * 100).toFixed(2));

      setRoadmapResponse((current) => current && ({
        ...current,
        roadmap: updatedItems,
        completedSkills,
        inProgressSkills,
        notStartedSkills,
        progressPercentage,
      }));
      setSelectedStatuses((current) => ({ ...current, [responseKey]: response.progressStatus }));
      setSavedSkillKey(responseKey);
    } catch (error) {
      setSaveErrors((current) => ({
        ...current,
        [key]: error.message || "Unable to save this progress update.",
      }));
    } finally {
      setSavingSkillKey("");
    }
  }

  if (isLoading) {
    return <RoadmapLoading />;
  }

  if (loadingError) {
    return (
      <section className="student-page-state student-page-error" role="alert">
        <div className="student-dashboard-state-icon" aria-hidden="true">!</div>
        <div>
          <p className="eyebrow">Roadmap unavailable</p>
          <h1>We could not load your learning roadmap</h1>
          <p>{loadingError}</p>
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

  if (!roadmapResponse) {
    return null;
  }

  const { roadmap } = roadmapResponse;
  const outstandingRoadmap = roadmap.filter((item) =>
    !item.mastered && item.progressStatus !== "COMPLETED"
  );
  const completedRoadmap = roadmap.filter((item) =>
    item.mastered || item.progressStatus === "COMPLETED"
  );

  return (
    <div className="student-feature-page">
      <header className="student-feature-heading">
        <div>
          <p className="eyebrow">Student workspace</p>
          <h1>Learning roadmap</h1>
          <p>
            {roadmapResponse.studentName
              ? `A personalized learning plan for ${roadmapResponse.studentName}.`
              : "Track your progress on recommended skills."}
          </p>
        </div>
        <span className="student-panel-count">
          {roadmapResponse.totalRecommendedSkills} {roadmapResponse.totalRecommendedSkills === 1 ? "skill" : "skills"}
        </span>
      </header>

      <section className="student-feature-panel learning-role-panel" aria-labelledby="learning-role-title">
        <div className="student-feature-panel-heading">
          <div>
            <p className="eyebrow">Personalize your plan</p>
            <h2 id="learning-role-title">Target career role</h2>
          </div>
        </div>
        <form className="learning-role-form" onSubmit={handleTargetRoleSave}>
          <label htmlFor="learning-target-role">Choose the role you are preparing for</label>
          <div className="learning-role-controls">
            <select
              id="learning-target-role"
              onChange={(event) => {
                setSelectedTargetRole(event.target.value);
                setRoleSaveError("");
                setRoleSaveNotice("");
              }}
              value={selectedTargetRole}
            >
              <option value="">Select a target role</option>
              {roadmapResponse.availableTargetRoles.map((role) => (
                <option key={role} value={role}>{role}</option>
              ))}
            </select>
            <button
              className="button button-primary"
              disabled={isSavingRole || !selectedTargetRole || selectedTargetRole === roadmapResponse.targetRole}
              type="submit"
            >
              {isSavingRole ? "Saving..." : "Update roadmap"}
            </button>
          </div>
        </form>
        {roleSaveError && (
          <p className="student-inline-message student-inline-error" role="alert">{roleSaveError}</p>
        )}
        {roleSaveNotice && (
          <p className="student-inline-message student-inline-success" role="status">{roleSaveNotice}</p>
        )}
      </section>

      <section className="learning-progress-overview" aria-labelledby="learning-progress-title">
        <div className="learning-progress-overview-heading">
          <div>
            <p className="eyebrow">Your progress</p>
            <h2 id="learning-progress-title">Roadmap overview</h2>
          </div>
          <strong className="learning-progress-percentage">
            {formatPercentage(roadmapResponse.progressPercentage)}
          </strong>
        </div>
        <progress
          aria-label={`Overall learning progress ${formatPercentage(roadmapResponse.progressPercentage)}`}
          className="learning-progress-bar"
          max="100"
          value={Number(roadmapResponse.progressPercentage) || 0}
        />
        <div className="learning-progress-stat-grid">
          <div>
            <strong>{roadmapResponse.completedSkills}</strong>
            <span>Completed</span>
          </div>
          <div>
            <strong>{roadmapResponse.inProgressSkills}</strong>
            <span>In progress</span>
          </div>
          <div>
            <strong>{roadmapResponse.notStartedSkills}</strong>
            <span>Not started</span>
          </div>
          <div>
            <strong>{roadmapResponse.totalEstimatedDurationDays}</strong>
            <span>Estimated learning days</span>
          </div>
        </div>
      </section>

      {!roadmapResponse.targetRole ? (
        <section className="student-feature-empty" aria-label="Choose a target role">
          <span className="student-empty-mark" aria-hidden="true">+</span>
          <div>
            <h2>Choose a target role to build your roadmap</h2>
            <p>Your recommendations use the role requirements and your saved skills, not available job listings.</p>
          </div>
        </section>
      ) : outstandingRoadmap.length > 0 ? (
        <section className="learning-roadmap-list" aria-labelledby="recommended-skills-title">
          <div className="student-section-heading">
            <div>
              <p className="eyebrow">Recommended learning sequence</p>
              <h2 id="recommended-skills-title">Skills to develop</h2>
            </div>
          </div>
          <div className="learning-roadmap-grid">
            {outstandingRoadmap.map((item, index) => {
              const key = skillKey(item.skillName);
              return (
                <RoadmapSkillCard
                  index={index}
                  stepNumber={index + 1}
                  isSaving={savingSkillKey !== ""}
                  item={item}
                  savingThisSkill={savingSkillKey === key}
                  key={key}
                  onSave={handleSaveProgress}
                  onStatusChange={handleStatusChange}
                  saveError={saveErrors[key]}
                  savedMessage={savedSkillKey === key ? "Your progress has been saved." : ""}
                  selectedStatus={selectedStatuses[key] ?? item.progressStatus}
                />
              );
            })}
          </div>
        </section>
      ) : (
        <section className="student-feature-empty" aria-label="No outstanding roadmap skills">
          <span className="student-empty-mark" aria-hidden="true">+</span>
          <div>
            <h2>You’re all caught up</h2>
            <p>All required skills for {roadmapResponse.targetRole} are already mastered or completed.</p>
          </div>
        </section>
      )}
      {completedRoadmap.length > 0 && (
        <section className="learning-roadmap-list" aria-labelledby="completed-skills-title">
          <div className="student-section-heading">
            <div>
              <p className="eyebrow">Progress retained</p>
              <h2 id="completed-skills-title">Completed and mastered skills</h2>
            </div>
          </div>
          <div className="learning-roadmap-grid">
            {completedRoadmap.map((item, index) => {
              const key = skillKey(item.skillName);
              return (
                <RoadmapSkillCard
                  index={index + outstandingRoadmap.length}
                  isSaving={savingSkillKey !== ""}
                  item={item}
                  savingThisSkill={savingSkillKey === key}
                  key={key}
                  onSave={handleSaveProgress}
                  onStatusChange={handleStatusChange}
                  saveError={saveErrors[key]}
                  savedMessage={savedSkillKey === key ? "Your progress has been saved." : ""}
                  selectedStatus={selectedStatuses[key] ?? item.progressStatus}
                />
              );
            })}
          </div>
        </section>
      )}
    </div>
  );
}
