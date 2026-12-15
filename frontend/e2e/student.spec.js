import { test, expect } from "@playwright/test";
import { postJson, putJson, getJson, login } from "./helpers.js";

test("student registration, login, dashboard, skills, roadmap, jobs, readiness, and coding", async ({
  page,
  request,
}) => {
  const suffix = `${Date.now()}`;
  const account = {
    fullName: `E2E Student ${suffix}`,
    email: `e2e-student-${suffix}@example.test`,
    password: "E2eStudent!2026",
  };

  expect((await getJson(request, "/api/students/me/dashboard")).status).toBe(401);

  await page.goto("/register");
  await page.getByLabel("Full name").fill(account.fullName);
  await page.getByLabel("Email address").fill(account.email);
  await page.getByLabel("Password").fill(account.password);
  await page.getByRole("button", { name: "Create account" }).click();
  await expect(page.getByRole("status")).toContainText(
    "If registration can be completed, the account is now available.",
  );
  const loginResult = await login(request, account.email, account.password);

  const admin = await login(request, "e2e-admin@example.test", "E2eAdmin!2026");
  const companyResult = await postJson(request, "/api/companies", {
    companyName: `E2E Student Job Company ${suffix}`,
    industry: "Software",
    website: "https://example.test",
    location: "Test City",
    description: "Disposable company for student workflow",
  }, admin.accessToken);
  expect(companyResult.status).toBe(201);

  const companyUserResult = await postJson(request, "/api/admin/company-users", {
    fullName: `E2E Student Job Company User ${suffix}`,
    email: `e2e-job-company-${suffix}@example.test`,
    password: "E2eCompany!2026",
  }, admin.accessToken);
  expect(companyUserResult.status).toBe(201);
  await putJson(request, `/api/companies/${companyResult.body.id}/owner`, {
    userId: companyUserResult.body.id,
  }, admin.accessToken);

  const companyLogin = await login(
    request,
    `e2e-job-company-${suffix}@example.test`,
    "E2eCompany!2026",
  );
  const jobResult = await postJson(request, "/api/jobs", {
    title: `E2E Matching Job ${suffix}`,
    companyId: null,
    description: "Disposable Java and SQL position",
    location: "Test City",
    jobType: "FULL_TIME",
    minimumCgpa: 7,
    requiredSkills: "Java, SQL",
    salaryMin: 300000,
    salaryMax: 500000,
    applicationDeadline: "2030-12-31",
    status: "OPEN",
  }, companyLogin.accessToken);
  expect(jobResult.status).toBe(201);

  await page.goto("/login");
  await page.getByLabel("Email address").fill("invalid-e2e@example.test");
  await page.getByLabel("Password").fill("wrong-password");
  await page.getByRole("button", { name: "Sign in" }).click();
  await expect(page.getByRole("alert")).toBeVisible();

  await page.goto("/login");
  await page.getByLabel("Email address").fill(account.email);
  await page.getByLabel("Password").fill(account.password);
  await page.getByRole("button", { name: "Sign in" }).click();
  await expect(page).toHaveURL(/\/student\/dashboard$/);
  await expect(page.getByRole("heading", { name: /Welcome back/ })).toBeVisible();

  const dashboard = await getJson(request, "/api/students/me/dashboard", loginResult.accessToken);
  expect(dashboard.status).toBe(200);
  expect(dashboard.body).toHaveProperty("studentName");
  expect(["READY", "DEVELOPING", "NEEDS_IMPROVEMENT"]).toContain(
    dashboard.body.placementReadiness,
  );
  await expect(page.getByText("Placement readiness")).toBeVisible();

  const ownProfiles = await getJson(request, "/api/students", loginResult.accessToken);
  expect(ownProfiles.status).toBe(200);
  const ownProfile = ownProfiles.body.find((student) => student.email === account.email);
  expect(ownProfile).toBeTruthy();
  const updatedName = `${account.fullName} Updated`;
  await page.getByRole("button", { name: "Edit profile" }).click();
  await page.getByLabel("Full name").fill(updatedName);
  await page.getByLabel("Phone").fill("9876543210");
  await page.getByLabel("Department").fill("Computer Science");
  await page.getByLabel("Graduation year").fill("2028");
  await page.getByLabel(/CGPA/).fill("8.25");
  await page.getByRole("button", { name: "Save profile" }).click();
  await expect(page.getByRole("status")).toContainText("Your profile has been updated.");
  await expect(page.getByRole("heading", { name: `Welcome back, ${updatedName}` })).toBeVisible();

  const profileReadback = await getJson(
    request,
    "/api/students/me/profile",
    loginResult.accessToken,
  );
  expect(profileReadback.status).toBe(200);
  expect(profileReadback.body).toMatchObject({
    fullName: updatedName,
    email: account.email,
    phone: "9876543210",
    branch: "Computer Science",
    graduationYear: 2028,
    cgpa: 8.25,
  });

  await page.goto("/student/skills");
  await page.getByLabel("Add a skill").fill("Java");
  await page.getByRole("button", { name: "Add skill" }).click();
  await page.getByRole("button", { name: "Save changes" }).click();
  await expect(page.getByText("Your skills have been saved.", { exact: true })).toBeVisible();

  const skillsReadback = await getJson(request, "/api/students/me/skills", loginResult.accessToken);
  expect(skillsReadback.status).toBe(200);
  expect(skillsReadback.body.skills).toContain("Java");

  await page.goto("/student/learning-roadmap");
  await expect(page.getByRole("heading", { name: "Learning roadmap" })).toBeVisible();
  const roadmap = await getJson(request, "/api/students/me/learning-roadmap", loginResult.accessToken);
  expect(roadmap.status).toBe(200);
  const firstProgress = page.getByLabel("Update progress").first();
  await expect(firstProgress).toBeVisible();
  const progressSkill = await page.locator(".learning-roadmap-card h2").first().textContent();
  await firstProgress.selectOption("IN_PROGRESS");
  await page.getByRole("button", { name: "Save status" }).first().click();
  await expect(page.getByText("Your progress has been saved.", { exact: true })).toBeVisible();
  const progressReadback = await getJson(
    request,
    "/api/students/me/learning-progress-history",
    loginResult.accessToken,
  );
  expect(progressReadback.status).toBe(200);
  expect(progressReadback.body.content.some((entry) =>
    entry.skillName === progressSkill && entry.newStatus === "IN_PROGRESS"
  )).toBe(true);

  await page.goto("/student/jobs");
  await expect(page.getByRole("heading", { name: "Browse jobs" })).toBeVisible();
  await expect(page.locator(".student-job-listing-card").first()).toBeVisible();
  await page.goto(`/student/jobs/${jobResult.body.id}`);
  await expect(page.getByRole("heading", { name: `E2E Matching Job ${suffix}` })).toBeVisible();
  await page.getByRole("button", { name: "Apply for this job" }).click();
  await expect(page.getByText("Application submitted", { exact: true })).toBeVisible();

  const applications = await getJson(request, "/api/applications", loginResult.accessToken);
  expect(applications.status).toBe(200);
  const application = applications.body.find((item) => item.jobId === jobResult.body.id);
  expect(application).toBeTruthy();
  expect(application.status).toBe("PENDING");

  const skillMatch = await getJson(
    request,
    `/api/jobs/${jobResult.body.id}/skill-match`,
    loginResult.accessToken,
  );
  expect(skillMatch.status).toBe(200);
  expect(skillMatch.body).toMatchObject({
    totalRequiredSkills: 2,
    matchedSkills: ["Java"],
    missingSkills: ["SQL"],
    matchedCount: 1,
    missingCount: 1,
    matchPercentage: 50,
  });

  await page.goto("/student/applications");
  await expect(page.getByRole("heading", { name: "My applications" })).toBeVisible();

  await page.getByRole("button", { name: "Log out" }).click();
  await expect(page).toHaveURL(/\/login$/);
  await page.goto("/login");
  await page.getByLabel("Email address").fill(`e2e-job-company-${suffix}@example.test`);
  await page.getByLabel("Password").fill("E2eCompany!2026");
  await page.getByRole("button", { name: "Sign in" }).click();
  await expect(page).toHaveURL(/\/company\/dashboard$/);
  await page.goto("/company/applications");
  await expect(page.getByRole("heading", { name: "Applications", exact: true })).toBeVisible();
  await page.getByRole("button", { name: "Shortlist" }).first().click();
  await expect(page.getByText("Application status updated.", { exact: true })).toBeVisible();

  const applicationReadback = await getJson(
    request,
    `/api/applications/${application.applicationId}`,
    companyLogin.accessToken,
  );
  expect(applicationReadback.status).toBe(200);
  expect(applicationReadback.body.status).toBe("SHORTLISTED");

  await page.getByRole("button", { name: "Log out" }).click();
  await page.getByLabel("Email address").fill(account.email);
  await page.getByLabel("Password").fill(account.password);
  await page.getByRole("button", { name: "Sign in" }).click();
  await expect(page).toHaveURL(/\/student\/dashboard$/);

  await page.goto("/student/coding");
  await expect(page.getByRole("heading", { name: "Coding practice" })).toBeVisible();
  await page.goto("/student/coding/problems/find-pair-target-sum");
  await expect(page.getByRole("heading", { name: "Find a Pair with a Target Sum" })).toBeVisible();
  await expect(page.getByRole("heading", { name: "Constraints" })).toBeVisible();
  await expect(page.getByText("2 <= list length <= 100000; values and target are in [-1000000000, 1000000000].")).toBeVisible();
  await expect(page.getByLabel("Programming language")).toBeVisible();
  await expect(page.getByRole("button", { name: "Run code" })).toBeVisible();
  await expect(page.getByRole("button", { name: "Submit code" })).toBeVisible();
  await expect(page.getByRole("heading", { name: "Submission history" })).toBeVisible();
  await page.getByLabel("Programming language").selectOption("python");
  await expect(page.getByRole("textbox", { name: "Python code editor" })).toBeVisible();
  await page.locator(".monaco-editor").click();
  await page.keyboard.press("Control+A");
  await page.keyboard.insertText("import sys\nprint(sys.stdin.read().strip())");
  await page.getByLabel("Standard input (optional)").fill("2 7\n9\n");
  await page.getByRole("button", { name: "Run code" }).click();
  await expect(page.locator(".coding-execution-panel").getByText("SUCCESS")).toBeVisible();
  await expect(page.locator(".coding-execution-panel").getByText("2 7\n9", { exact: true })).toBeVisible();
  await page.getByRole("button", { name: "Submit code" }).click();
  await expect(
    page.getByRole("region", { name: "Submission result" }).getByText("WRONG ANSWER"),
  ).toBeVisible();
  const codingHistory = await getJson(
    request,
    "/api/coding/problems/find-pair-target-sum/submissions?page=0&size=20",
    loginResult.accessToken,
  );
  expect(codingHistory.status).toBe(200);
  expect(codingHistory.body.content[0]).toMatchObject({
    verdict: "WRONG_ANSWER",
    passedTestCases: 0,
    totalTestCases: 2,
  });

  await page.locator(".monaco-editor").click();
  await page.keyboard.press("Control+A");
  await page.keyboard.insertText(`import sys
d=list(map(int, sys.stdin.read().split())); n=d[0]; a=d[1:n+1]; t=d[n+1]; seen={}; print(next(([seen[t-x],i] for i,x in enumerate(a) if t-x in seen or (seen.setdefault(x,i) and False)), []))`);
  await page.getByRole("button", { name: "Submit code" }).click();
  await expect(
    page.getByRole("region", { name: "Submission result" }).getByText("ACCEPTED"),
  ).toBeVisible();
  const acceptedAttempt = await getJson(
    request,
    "/api/coding/problems/find-pair-target-sum/submissions?page=0&size=20",
    loginResult.accessToken,
  );
  expect(acceptedAttempt.body.content[0].verdict).toBe("ACCEPTED");

  const placement = await getJson(request, "/api/students/me/placement-analytics", loginResult.accessToken);
  expect(placement.status).toBe(200);
});
