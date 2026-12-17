export const EXPERIENCE_FILTERS = [
  { value: "any", label: "Any experience" },
  { value: "internship", label: "Internship" },
  { value: "fresher", label: "Fresher / 0 years" },
  { value: "entry-level", label: "Entry-level / 0–1 years" },
  { value: "experienced", label: "Experience required" },
];

export function toExperienceRequirement(experience, opportunityType) {
  if (experience === "internship" || opportunityType === "INTERNSHIP") {
    return undefined;
  }
  switch (experience) {
    case "any":
      return undefined;
    case "fresher":
      return "FRESHER";
    case "entry-level":
      return "ENTRY_LEVEL";
    case "experienced":
      return "EXPERIENCED";
    default:
      throw new Error("Choose a supported experience filter.");
  }
}

export function toOpportunityType(experience, opportunityType) {
  if (experience === "internship" || opportunityType === "INTERNSHIP") {
    return "INTERNSHIP";
  }
  return opportunityType === "any" ? undefined : opportunityType;
}

export const WORK_MODE_FILTERS = [
  { value: "any", label: "Any" },
  { value: "remote", label: "Remote" },
  { value: "hybrid", label: "Hybrid" },
  { value: "onsite", label: "On-site" },
];

export const OPPORTUNITY_FILTERS = [
  { value: "any", label: "Jobs & internships" },
  { value: "JOB", label: "Job" },
  { value: "INTERNSHIP", label: "Internship" },
];

export const COMPANY_CATEGORY_FILTERS = [
  { value: "any", label: "Any company type" },
  { value: "PRODUCT_BASED", label: "Product-based" },
  { value: "SERVICE_BASED", label: "Service-based" },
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
  if (criteria.skills != null && (
    typeof criteria.skills !== "string" ||
    criteria.skills.trim().length > 200 ||
    /[\u0000-\u001f\u007f]/.test(criteria.skills)
  )) {
    return "Skills must be 200 characters or fewer and contain no control characters.";
  }
  if (criteria.opportunityType != null && !["any", "JOB", "INTERNSHIP"].includes(criteria.opportunityType)) {
    return "Choose a supported opportunity type.";
  }
  if (criteria.companyCategory != null &&
      !["any", "PRODUCT_BASED", "SERVICE_BASED"].includes(criteria.companyCategory)) {
    return "Choose a supported company type.";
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
  const opportunityType = toOpportunityType(
    criteria.experience,
    criteria.opportunityType ?? "any",
  ) ?? "any";
  const experience = criteria.experience === "internship" || opportunityType === "INTERNSHIP"
    ? "internship"
    : criteria.experience;
  const companyCategory = criteria.companyCategory ?? "any";
  const workMode = criteria.workMode === "any" ? "" : WORK_MODE_LABELS[criteria.workMode];
  const companyLabel = companyCategory === "any"
    ? ""
    : companyCategory === "PRODUCT_BASED" ? "product-based company" : "service-based company";
  const opportunityLabel = opportunityType === "INTERNSHIP"
    ? "internship"
    : "";
  const coreKeywords = [role, criteria.skills?.trim(), opportunityLabel, workMode, companyLabel]
    .filter(Boolean);
  const lowExperiencePreference = ["fresher", "entry-level"].includes(experience);
  const fresherTerms = [
    "fresher",
    '"entry level"',
    '"0 years experience"',
    '"graduate trainee"',
    '"graduate engineer trainee"',
    '"associate engineer"',
  ];
  const entryLevelTerms = [
    '"entry level"',
    '"0-1 years"',
    "fresher",
    '"graduate trainee"',
    '"graduate engineer trainee"',
    '"associate engineer"',
  ];
  const preferenceTerms = experience === "fresher"
      ? ["fresher", ...fresherTerms.slice(1)]
      : experience === "entry-level"
        ? entryLevelTerms
        : [];
  const booleanPreference = preferenceTerms.length > 1
    ? `(${preferenceTerms.join(" OR ")})`
    : preferenceTerms.join(" ");
  const preferenceLabel = experience === "fresher"
    ? "fresher"
    : experience === "entry-level"
      ? '"entry level"'
      : experience === "experienced"
        ? "Experience required"
        : experience === "internship" ? "" : booleanPreference;
  const keywords = [...coreKeywords, preferenceLabel].filter(Boolean).join(" ");
  const strictKeywords = (platform) => {
    if (!lowExperiencePreference || !["linkedin", "indeed"].includes(platform)) {
      return keywords;
    }
    const exclusions = platform === "indeed"
      ? '-senior -lead -manager -"5+ years" -"5 years"'
      : 'NOT senior NOT lead NOT manager NOT "5+ years" NOT "5 years"';
    return `${[...coreKeywords, booleanPreference].filter(Boolean).join(" ")} ${exclusions}`;
  };
  const locationSlug = slugify(location) || "location";
  const roleSlug = slugify(keywords) || "jobs";
  const roleOnlySlug = slugify(role) || "jobs";

  const naukriUrl = new URL(
    `/${roleSlug}-jobs-in-${locationSlug}`,
    "https://www.naukri.com",
  );

  const linkedInUrl = new URL("https://www.linkedin.com/jobs/search/");
  linkedInUrl.searchParams.set("keywords", strictKeywords("linkedin"));
  linkedInUrl.searchParams.set("location", location);
  if (opportunityLabel === "internship") {
    linkedInUrl.searchParams.set("f_JT", "I");
  } else if (["fresher", "entry-level"].includes(experience)) {
    linkedInUrl.searchParams.set("f_E", "2");
  } else if (experience === "experienced") {
    linkedInUrl.searchParams.set("f_E", "3");
  }
  if (criteria.workMode === "remote") {
    linkedInUrl.searchParams.set("f_WT", "2");
  } else if (criteria.workMode === "onsite") {
    linkedInUrl.searchParams.set("f_WT", "1");
  } else if (criteria.workMode === "hybrid") {
    linkedInUrl.searchParams.set("f_WT", "3");
  }

  const indeedUrl = new URL("https://in.indeed.com/jobs");
  indeedUrl.searchParams.set("q", strictKeywords("indeed"));
  indeedUrl.searchParams.set("l", location);
  if (criteria.workMode === "remote") {
    indeedUrl.searchParams.set("remotejob", "1");
  }
  if (opportunityLabel === "internship") {
    indeedUrl.searchParams.set("jt", "internship");
  } else if (opportunityType === "JOB") {
    indeedUrl.searchParams.set("jt", "fulltime");
  }
  if (["fresher", "entry-level"].includes(experience)) {
    indeedUrl.searchParams.set("explvl", "entry_level");
  } else if (experience === "experienced") {
    indeedUrl.searchParams.set("explvl", "mid_level");
  }

  const founditUrl = new URL("https://www.foundit.in/srp/results");
  founditUrl.searchParams.set("query", keywords);
  founditUrl.searchParams.set("locations", location);

  const glassdoorUrl = new URL("https://www.glassdoor.co.in/Job/jobs.htm");
  glassdoorUrl.searchParams.set("sc.keyword", keywords);
  glassdoorUrl.searchParams.set("locKeyword", location);

  const internshalaCategory = experience === "internship"
    ? "internships"
    : experience === "fresher" ? "fresher-jobs" : "jobs";
  const internshalaSuffix = experience === "internship" ? "internship" : "jobs";
  const internshalaUrl = new URL(
    `/${internshalaCategory}/${roleOnlySlug}-${internshalaSuffix}-in-${locationSlug}/`,
    "https://internshala.com",
  );

  const wellfoundUrl = new URL("https://wellfound.com/jobs");

  const cutshortUrl = new URL("https://cutshort.io/search-jobs");
  cutshortUrl.searchParams.set("query", keywords);
  cutshortUrl.searchParams.set("location", location);

  const timesJobsUrl = new URL("https://www.timesjobs.com/job-search");
  timesJobsUrl.searchParams.set("txtKeywords", keywords);
  timesJobsUrl.searchParams.set("txtLocation", location);

  const shineUrl = new URL(
    `/job-search/${roleSlug}-jobs-in-${locationSlug}`,
    "https://www.shine.com",
  );

  return [
    { id: "naukri", name: "Naukri", url: naukriUrl.toString() },
    { id: "linkedin", name: "LinkedIn Jobs", url: linkedInUrl.toString() },
    { id: "indeed", name: "Indeed India", url: indeedUrl.toString() },
    { id: "foundit", name: "Foundit", url: founditUrl.toString() },
    { id: "glassdoor", name: "Glassdoor", url: glassdoorUrl.toString() },
    {
      id: "internshala",
      name: "Internshala",
      url: internshalaUrl.toString(),
      criteriaNote: "Role, location, and listing type are prefilled; apply other filters on Internshala.",
    },
    {
      id: "wellfound",
      name: "Wellfound",
      url: wellfoundUrl.toString(),
      criteriaNote: "Open Wellfound and enter your selected role and location; no search prefill was verified.",
    },
    { id: "cutshort", name: "Cutshort", url: cutshortUrl.toString() },
    { id: "timesjobs", name: "TimesJobs", url: timesJobsUrl.toString() },
    { id: "shine", name: "Shine", url: shineUrl.toString() },
  ];
}
