export const EXPERIENCE_FILTERS = [
  { value: "fresher", label: "Fresher" },
  { value: "0-1", label: "0–1 years" },
  { value: "1-2", label: "1–2 years" },
  { value: "internship", label: "Internship" },
];

export const WORK_MODE_FILTERS = [
  { value: "any", label: "Any" },
  { value: "remote", label: "Remote" },
  { value: "onsite", label: "On-site" },
];

export const COMMON_JOB_ROLES = [
  "Java Backend Developer",
  "Python Developer",
  "Full Stack Developer",
  "Frontend Developer",
  "Backend Developer",
  "React Developer",
  "Android Developer",
  "iOS Developer",
  "Data Analyst",
  "Data Scientist",
  "Machine Learning Engineer",
  "AI Engineer",
  "DevOps Engineer",
  "Cloud Engineer",
  "Cybersecurity Analyst",
  "Software Engineer",
  "QA Automation Engineer",
  "Database Administrator",
  "Data Engineer",
  ".NET Developer",
];

const EXPERIENCE_LABELS = Object.fromEntries(
  EXPERIENCE_FILTERS.map(({ value, label }) => [value, label]),
);
const WORK_MODE_LABELS = Object.fromEntries(
  WORK_MODE_FILTERS.map(({ value, label }) => [value, label]),
);

function normalizedSkills(skills) {
  return Array.isArray(skills)
    ? skills.filter((skill) => typeof skill === "string").map((skill) => skill.trim().toLowerCase())
    : [];
}

export function getSuggestedJobRoles(skills) {
  const names = normalizedSkills(skills);
  const has = (name) => names.some((skill) => skill === name || skill.includes(name));
  const suggestions = [];

  if (has("react") && has("java")) {
    suggestions.push("Full Stack Developer");
  }
  if (has("java") && has("spring boot")) {
    suggestions.push("Java Backend Developer");
  }
  if (has("python") && has("sql")) {
    suggestions.push("Python Developer");
  }
  if (has("java")) {
    suggestions.push("Java Backend Developer");
  }
  if (has("python")) {
    suggestions.push("Python Developer");
  }
  if (has("react")) {
    suggestions.push("React Developer");
  }
  if (has("sql")) {
    suggestions.push("Data Analyst");
  }

  return [...new Set(suggestions.length > 0 ? suggestions : ["Software Engineer"])];
}

export function validateJobFinderCriteria(criteria) {
  const role = typeof criteria?.role === "string" ? criteria.role.trim() : "";
  const location = typeof criteria?.location === "string" ? criteria.location.trim() : "";

  if (!role) {
    return "Enter a target role or search keyword.";
  }
  if (role.length > 100) {
    return "Search keywords must be 100 characters or fewer.";
  }
  if (/[\u0000-\u001f\u007f]/.test(role)) {
    return "Search keywords contain invalid characters.";
  }
  if (!location) {
    return "Enter a location.";
  }
  if (location.length > 80) {
    return "Location must be 80 characters or fewer.";
  }
  if (/[\u0000-\u001f\u007f]/.test(location)) {
    return "Location contains invalid characters.";
  }
  if (!Object.hasOwn(EXPERIENCE_LABELS, criteria.experience)) {
    return "Choose a supported experience filter.";
  }
  if (!Object.hasOwn(WORK_MODE_LABELS, criteria.workMode)) {
    return "Choose a supported work mode.";
  }
  return "";
}

function slugify(value) {
  return value
    .normalize("NFKD")
    .replace(/[\u0300-\u036f]/g, "")
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, "-")
    .replace(/^-+|-+$/g, "");
}

export function buildExternalJobSearches(criteria) {
  const validationError = validateJobFinderCriteria(criteria);
  if (validationError) {
    throw new Error(validationError);
  }

  const role = criteria.role.trim();
  const location = criteria.location.trim();
  const experience = EXPERIENCE_LABELS[criteria.experience];
  const workMode = criteria.workMode === "any" ? "" : WORK_MODE_LABELS[criteria.workMode];
  const keywords = [role, experience, workMode].filter(Boolean).join(" ");
  const locationSlug = slugify(location) || "location";
  const roleSlug = slugify(keywords) || "jobs";

  const naukriUrl = new URL(
    `/${roleSlug}-jobs-in-${locationSlug}`,
    "https://www.naukri.com",
  );
  naukriUrl.searchParams.set("keyword", keywords);
  naukriUrl.searchParams.set("location", location);
  naukriUrl.searchParams.set("experience", criteria.experience);
  naukriUrl.searchParams.set("work_mode", criteria.workMode);

  const linkedInUrl = new URL("https://www.linkedin.com/jobs/search/");
  linkedInUrl.searchParams.set("keywords", keywords);
  linkedInUrl.searchParams.set("location", location);
  if (criteria.experience === "internship") {
    linkedInUrl.searchParams.set("f_E", "1");
  } else if (criteria.experience !== "fresher") {
    linkedInUrl.searchParams.set("f_E", "2");
  }
  if (criteria.workMode === "remote") {
    linkedInUrl.searchParams.set("f_WT", "2");
  } else if (criteria.workMode === "onsite") {
    linkedInUrl.searchParams.set("f_WT", "1");
  }

  const indeedUrl = new URL("https://in.indeed.com/jobs");
  indeedUrl.searchParams.set("q", keywords);
  indeedUrl.searchParams.set("l", location);
  if (criteria.workMode === "remote") {
    indeedUrl.searchParams.set("remotejob", "1");
  }

  const founditUrl = new URL("https://www.foundit.in/srp/results");
  founditUrl.searchParams.set("query", keywords);
  founditUrl.searchParams.set("locations", location);

  return [
    { id: "naukri", name: "Naukri", url: naukriUrl.toString() },
    { id: "linkedin", name: "LinkedIn Jobs", url: linkedInUrl.toString() },
    { id: "indeed", name: "Indeed India", url: indeedUrl.toString() },
    { id: "foundit", name: "Foundit", url: founditUrl.toString() },
  ];
}
