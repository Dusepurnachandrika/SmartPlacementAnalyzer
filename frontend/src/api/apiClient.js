import axios from "axios";
import { getAccessToken } from "../utils/authStorage.js";

const configuredBaseUrl = import.meta.env.VITE_API_BASE_URL?.trim() ?? "";

export const apiClient = axios.create({
  baseURL: configuredBaseUrl.replace(/\/+$/, ""),
  headers: {
    Accept: "application/json",
  },
});

export class ApiError extends Error {
  constructor(message, status = null) {
    super(message);
    this.name = "ApiError";
    this.status = status;
  }
}

apiClient.interceptors.request.use((config) => {
  if (config.requiresAuth !== false) {
    const token = getAccessToken();
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
  }
  return config;
});

apiClient.interceptors.response.use(
  (response) => response,
  (error) => {
    const apiError = normalizeApiError(error);
    if (apiError.status === 401 && error.config?.requiresAuth !== false) {
      window.dispatchEvent(new Event("auth:unauthorized"));
    }
    return Promise.reject(apiError);
  },
);

export async function loginRequest(credentials) {
  const response = await apiClient.post("/api/auth/login", credentials, {
    requiresAuth: false,
  });
  return response.data;
}

export async function registerRequest(details) {
  const response = await apiClient.post("/api/auth/register", details, {
    requiresAuth: false,
  });
  return response.data;
}

export async function getStudentDashboard({ signal } = {}) {
  const response = await apiClient.get("/api/students/me/dashboard", { signal });
  return response.data;
}

export async function getMyStudentProfile({ signal } = {}) {
  const response = await apiClient.get("/api/students/me/profile", { signal });
  return response.data;
}

export async function updateMyStudentProfile(profile) {
  const response = await apiClient.put("/api/students/me/profile", profile);
  return response.data;
}

export async function getStudents({ signal } = {}) {
  const response = await apiClient.get("/api/students", { signal });
  return response.data;
}

export async function createStudent(student) {
  const response = await apiClient.post("/api/students", student);
  return response.data;
}

export async function updateStudent(studentId, student) {
  const response = await apiClient.put(
    `/api/students/${encodeURIComponent(studentId)}`,
    student,
  );
  return response.data;
}

export async function deleteStudent(studentId) {
  const response = await apiClient.delete(`/api/students/${encodeURIComponent(studentId)}`);
  return response.data;
}

export async function getStudentSkills({ signal } = {}) {
  const response = await apiClient.get("/api/students/me/skills", { signal });
  return response.data;
}

export async function replaceStudentSkills(skills) {
  const response = await apiClient.put("/api/students/me/skills", { skills });
  return response.data;
}

export async function getOpenJobs({ signal } = {}) {
  const response = await apiClient.get("/api/jobs", {
    params: { status: "OPEN" },
    signal,
  });
  return response.data;
}

export async function getJobSkillMatch(jobId, { signal } = {}) {
  const response = await apiClient.get(
    `/api/jobs/${encodeURIComponent(jobId)}/skill-match`,
    { signal },
  );
  return response.data;
}

export async function getJobsPage(page = 0, size = 10, {
  signal,
  status,
  opportunityType,
  companyCategory,
  workMode,
  experienceRequirement,
  targetRole,
  skills,
  location,
} = {}) {
  const response = await apiClient.get("/api/jobs/page", {
    params: {
      page,
      size,
      ...(status ? { status } : {}),
      ...(opportunityType ? { opportunityType } : {}),
      ...(companyCategory ? { companyCategory } : {}),
      ...(workMode ? { workMode } : {}),
      ...(experienceRequirement ? { experienceRequirement } : {}),
      ...(targetRole ? { targetRole } : {}),
      ...(skills ? { skills } : {}),
      ...(location ? { location } : {}),
    },
    signal,
  });
  return response.data;
}

export async function searchExternalOpportunities(criteria, { signal } = {}) {
  const response = await apiClient.get("/api/students/me/external-opportunities", {
    params: criteria,
    signal,
  });
  return response.data;
}

export async function createJob(job) {
  const response = await apiClient.post("/api/jobs", job);
  return response.data;
}

export async function getJobById(jobId, { signal } = {}) {
  const response = await apiClient.get(`/api/jobs/${encodeURIComponent(jobId)}`, { signal });
  return response.data;
}

export async function updateJob(jobId, job) {
  const response = await apiClient.put(`/api/jobs/${encodeURIComponent(jobId)}`, job);
  return response.data;
}

export async function deleteJob(jobId) {
  const response = await apiClient.delete(`/api/jobs/${encodeURIComponent(jobId)}`);
  return response.data;
}

export async function getCompanyById(companyId, { signal } = {}) {
  const response = await apiClient.get(`/api/companies/${encodeURIComponent(companyId)}`, { signal });
  return response.data;
}

export async function getCompanies({ signal } = {}) {
  const response = await apiClient.get("/api/companies", { signal });
  return response.data;
}

export async function createCompany(company) {
  const response = await apiClient.post("/api/companies", company);
  return response.data;
}

export async function updateCompany(companyId, company) {
  const response = await apiClient.put(
    `/api/companies/${encodeURIComponent(companyId)}`,
    company,
  );
  return response.data;
}

export async function deleteCompany(companyId) {
  const response = await apiClient.delete(`/api/companies/${encodeURIComponent(companyId)}`);
  return response.data;
}

export async function createCompanyUser(details) {
  const response = await apiClient.post("/api/admin/company-users", details);
  return response.data;
}

export async function getApplicationsPage(page = 0, size = 10, { signal, status, source } = {}) {
  const response = await apiClient.get("/api/applications/page", {
    params: { page, size, ...(status ? { status } : {}), ...(source ? { source } : {}) },
    signal,
  });
  return response.data;
}

export async function getApplicationById(applicationId, { signal } = {}) {
  const response = await apiClient.get(
    `/api/applications/${encodeURIComponent(applicationId)}`,
    { signal },
  );
  return response.data;
}

export async function updateApplicationStatus(applicationId, status) {
  const response = await apiClient.patch(
    `/api/applications/${encodeURIComponent(applicationId)}/status`,
    { status },
  );
  return response.data;
}

export async function applyForJob(jobId) {
  const response = await apiClient.post("/api/applications", { jobId });
  return response.data;
}

export async function trackExternalApplication(application) {
  const response = await apiClient.post("/api/applications/external", application);
  return response.data;
}

export async function updateApplicationDetails(applicationId, details) {
  const response = await apiClient.patch(
    `/api/applications/${encodeURIComponent(applicationId)}/details`,
    details,
  );
  return response.data;
}

export async function withdrawApplication(applicationId) {
  const response = await apiClient.patch(
    `/api/applications/${encodeURIComponent(applicationId)}/withdraw`,
  );
  return response.data;
}

export async function getStudentApplicationHistory(page = 0, size = 20, { signal } = {}) {
  const response = await apiClient.get("/api/students/me/application-history", {
    params: { page, size },
    signal,
  });
  return response.data;
}

export async function getStudentLearningRoadmap({ signal } = {}) {
  const response = await apiClient.get("/api/students/me/learning-roadmap", { signal });
  return response.data;
}

export async function updateStudentLearningProgress(skillName, status) {
  const response = await apiClient.put("/api/students/me/learning-roadmap/progress", {
    skillName,
    status,
  });
  return response.data;
}

export async function getCodingProblems({
  q,
  difficulty,
  topic,
  platform,
  page = 0,
  size = 12,
  signal,
} = {}) {
  const params = { page, size };
  for (const [key, value] of Object.entries({ q, difficulty, topic, platform })) {
    if (typeof value === "string" && value.trim()) {
      params[key] = value.trim();
    }
  }
  const response = await apiClient.get("/api/coding/problems", { params, signal });
  return response.data;
}

export async function getCodingProblemBySlug(slug, { signal } = {}) {
  const response = await apiClient.get(
    `/api/coding/problems/${encodeURIComponent(slug)}`,
    { signal },
  );
  return response.data;
}

export async function getCodingTopics({ signal } = {}) {
  const response = await apiClient.get("/api/coding/topics", { signal });
  return response.data;
}

export async function executeCode({ language, sourceCode, stdin }) {
  const request = { language, sourceCode };
  if (stdin !== undefined) {
    request.stdin = stdin;
  }
  const response = await apiClient.post("/api/coding/execute", request);
  return response.data;
}

export async function submitCodingSolution(problemSlug, { language, sourceCode }) {
  const response = await apiClient.post(
    `/api/coding/problems/${encodeURIComponent(problemSlug)}/submit`,
    { language, sourceCode },
  );
  return response.data;
}

export async function getCodingSubmissionHistory(
  problemSlug,
  { page = 0, size = 20, signal } = {},
) {
  const url = problemSlug
    ? `/api/coding/problems/${encodeURIComponent(problemSlug)}/submissions`
    : "/api/coding/submissions";
  const response = await apiClient.get(url, {
    params: { page, size },
    signal,
  });
  return response.data;
}

function normalizeApiError(error) {
  const status = error.response?.status ?? null;
  const responseBody = error.response?.data;
  const serverMessage =
    typeof responseBody?.message === "string"
      ? responseBody.message
      : typeof responseBody?.detail === "string"
        ? responseBody.detail
        : null;

  if (serverMessage) {
    return new ApiError(serverMessage, status);
  }

  if (error.response) {
    return new ApiError(
      `The request failed with status ${status}. Please try again.`,
      status,
    );
  }

  if (error.request) {
    return new ApiError(
      "The server could not be reached. Check your connection and API configuration.",
    );
  }

  return new ApiError(error.message || "An unexpected request error occurred.");
}
