import { AxiosError } from "axios";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import {
  apiClient,
  applyForJob,
  getApplicationsPage,
  getJobsPage,
  getMyStudentProfile,
  loginRequest,
  searchExternalOpportunities,
  trackExternalApplication,
  updateApplicationDetails,
  updateApplicationStatus,
  updateMyStudentProfile,
} from "./apiClient.js";

function successAdapter(data) {
  return vi.fn(async (config) => ({
    data,
    status: 200,
    statusText: "OK",
    headers: {},
    config,
    request: {},
  }));
}

function installWindow(token = null) {
  const windowStub = {
    sessionStorage: {
      getItem: (key) => key === "smart-placement.access-token" ? token : null,
    },
    dispatchEvent: vi.fn(),
  };
  vi.stubGlobal("window", windowStub);
  return windowStub;
}

describe("API client authentication and error handling", () => {
  let originalAdapter;

  beforeEach(() => {
    originalAdapter = apiClient.defaults.adapter;
  });

  afterEach(() => {
    apiClient.defaults.adapter = originalAdapter;
    vi.unstubAllGlobals();
  });

  it("uses the configured backend base URL", () => {
    expect(apiClient.defaults.baseURL).toBe("http://localhost:8080");
  });

  it("attaches the stored bearer token to authenticated requests", async () => {
    installWindow("test-token");
    const adapter = successAdapter({ ok: true });

    await apiClient.get("/api/students/me/dashboard", { adapter });

    expect(adapter.mock.calls[0][0].headers.Authorization).toBe("Bearer test-token");
  });

  it("does not attach a bearer token to login requests", async () => {
    installWindow("existing-token");
    const adapter = successAdapter({ accessToken: "new-token" });
    apiClient.defaults.adapter = adapter;

    await loginRequest({ email: "test@example.com", password: "example-password" });

    expect(adapter.mock.calls[0][0].url).toBe("/api/auth/login");
    expect(adapter.mock.calls[0][0].headers.Authorization).toBeUndefined();
  });

  it("reads and updates only the authenticated student's profile endpoint", async () => {
    installWindow("student-token");
    const profile = {
      fullName: "Updated Student",
      phone: "5551234567",
      branch: "Computer Science",
      graduationYear: 2028,
      cgpa: 8.25,
    };
    const adapter = successAdapter(profile);
    apiClient.defaults.adapter = adapter;

    await getMyStudentProfile();
    await updateMyStudentProfile(profile);

    expect(adapter).toHaveBeenCalledTimes(2);
    expect(adapter.mock.calls[0][0]).toMatchObject({
      method: "get",
      url: "/api/students/me/profile",
    });
    expect(adapter.mock.calls[1][0]).toMatchObject({
      method: "put",
      url: "/api/students/me/profile",
      headers: { Authorization: "Bearer student-token" },
    });
    expect(JSON.parse(adapter.mock.calls[1][0].data)).toEqual(profile);
  });

  it("can update only the authenticated student's target role", async () => {
    installWindow("student-token");
    const adapter = successAdapter({ targetRole: "Data Analyst" });
    apiClient.defaults.adapter = adapter;

    await updateMyStudentProfile({ targetRole: "Data Analyst" });

    expect(adapter.mock.calls[0][0]).toMatchObject({
      method: "put",
      url: "/api/students/me/profile",
      headers: { Authorization: "Bearer student-token" },
    });
    expect(JSON.parse(adapter.mock.calls[0][0].data)).toEqual({ targetRole: "Data Analyst" });
  });

  it("passes discovery filters to the authenticated internal job search", async () => {
    installWindow("student-token");
    const adapter = successAdapter({ content: [] });
    apiClient.defaults.adapter = adapter;

    await getJobsPage(0, 20, {
      status: "OPEN",
      opportunityType: "INTERNSHIP",
      companyCategory: "PRODUCT_BASED",
      workMode: "REMOTE",
      experienceRequirement: "FRESHER",
      targetRole: "Python Developer",
      skills: "Python, SQL",
      location: "Pune",
    });

    expect(adapter.mock.calls[0][0].params).toEqual({
      page: 0,
      size: 20,
      status: "OPEN",
      opportunityType: "INTERNSHIP",
      companyCategory: "PRODUCT_BASED",
      workMode: "REMOTE",
      experienceRequirement: "FRESHER",
      targetRole: "Python Developer",
      skills: "Python, SQL",
      location: "Pune",
    });
  });

  it("searches the authenticated remote listings endpoint with the selected filters", async () => {
    installWindow("student-token");
    const adapter = successAdapter({ jobs: [], page: 1, totalCount: 0 });
    apiClient.defaults.adapter = adapter;

    await searchExternalOpportunities({
      role: "Java Developer",
      skills: "Java, SQL",
      country: "IN",
      experience: "ENTRY_LEVEL",
      opportunityType: "INTERNSHIP",
      page: 2,
    });

    expect(adapter.mock.calls[0][0]).toMatchObject({
      method: "get",
      url: "/api/students/me/external-opportunities",
      headers: { Authorization: "Bearer student-token" },
      params: {
        role: "Java Developer",
        skills: "Java, SQL",
        country: "IN",
        experience: "ENTRY_LEVEL",
        opportunityType: "INTERNSHIP",
        page: 2,
      },
    });
  });

  it("creates and updates only the authenticated student's application tracker records", async () => {
    installWindow("student-token");
    const adapter = successAdapter({ applicationId: 7, status: "APPLIED" });
    apiClient.defaults.adapter = adapter;
    const externalApplication = {
      companyName: "Example",
      jobTitle: "Engineer",
      source: "LINKEDIN",
      applicationUrl: "https://linkedin.example/jobs/7",
      appliedDate: "2026-12-01",
      notes: null,
      followUpDate: null,
    };

    await applyForJob(11);
    await trackExternalApplication(externalApplication);
    await updateApplicationStatus(7, "INTERVIEW");
    await updateApplicationDetails(7, { notes: "Follow up", followUpDate: "2026-12-15" });
    await getApplicationsPage(0, 10, { status: "APPLIED", source: "LINKEDIN" });

    expect(adapter.mock.calls.map(([config]) => config.url)).toEqual([
      "/api/applications",
      "/api/applications/external",
      "/api/applications/7/status",
      "/api/applications/7/details",
      "/api/applications/page",
    ]);
    expect(adapter.mock.calls.every(([config]) =>
      config.headers.Authorization === "Bearer student-token"
    )).toBe(true);
    expect(JSON.parse(adapter.mock.calls[0][0].data)).toEqual({ jobId: 11 });
    expect(JSON.parse(adapter.mock.calls[1][0].data)).toEqual(externalApplication);
    expect(JSON.parse(adapter.mock.calls[2][0].data)).toEqual({ status: "INTERVIEW" });
  });

  it("turns an authenticated 401 into a session-expiration event", async () => {
    const windowStub = installWindow("expired-token");
    const adapter = vi.fn(async (config) => {
      const response = {
        data: { detail: "Token has expired." },
        status: 401,
        statusText: "Unauthorized",
        headers: {},
        config,
        request: {},
      };
      throw new AxiosError("Request failed", "ERR_BAD_REQUEST", config, {}, response);
    });

    await expect(apiClient.get("/api/students/me/dashboard", { adapter }))
      .rejects.toMatchObject({
        name: "ApiError",
        status: 401,
        message: "Token has expired.",
      });

    expect(windowStub.dispatchEvent).toHaveBeenCalledWith(
      expect.objectContaining({ type: "auth:unauthorized" }),
    );
  });
});
