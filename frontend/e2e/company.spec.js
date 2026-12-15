import { test, expect } from "@playwright/test";
import { postJson, putJson, getJson, login } from "./helpers.js";

test("company login, dashboard, job create/update/delete, and application review", async ({
  page,
  request,
}) => {
  const suffix = `${Date.now()}`;
  expect((await getJson(request, "/api/students/me/dashboard")).status).toBe(401);
  const admin = await login(request, "e2e-admin@example.test", "E2eAdmin!2026");

  const companyResult = await postJson(request, "/api/companies", {
    companyName: `E2E Company ${suffix}`,
    industry: "Software",
    website: "https://example.test",
    location: "Test City",
    description: "Safe disposable E2E company",
  }, admin.accessToken);
  expect(companyResult.status).toBe(201);
  const companyId = companyResult.body.id;

  const companyUserResult = await postJson(request, "/api/admin/company-users", {
    fullName: `E2E Company User ${suffix}`,
    email: `e2e-company-${suffix}@example.test`,
    password: "E2eCompany!2026",
  }, admin.accessToken);
  expect(companyUserResult.status).toBe(201);
  const companyUserId = companyUserResult.body.id;

  const ownerResult = await putJson(
    request,
    `/api/companies/${companyId}/owner`,
    { userId: companyUserId },
    admin.accessToken,
  );
  expect(ownerResult.status).toBe(200);

  const companyEmail = `e2e-company-${suffix}@example.test`;
  await page.goto("/login");
  await page.getByLabel("Email address").fill(companyEmail);
  await page.getByLabel("Password").fill("E2eCompany!2026");
  await page.getByRole("button", { name: "Sign in" }).click();
  await expect(page).toHaveURL(/\/company\/dashboard$/);
  await expect(page.getByRole("heading", { name: "Company dashboard" })).toBeVisible();

  await page.goto("/company/jobs");
  await page.getByRole("button", { name: "Create a job" }).click();
  await page.getByLabel("Job title").fill(`E2E Job ${suffix}`);
  await page.getByLabel("Location").fill("Test City");
  await page.getByLabel("Minimum CGPA").fill("7");
  await page.getByLabel("Application deadline").fill("2030-12-31");
  await page.getByLabel("Required skills").fill("Java, SQL");
  await page.getByLabel("Job description").fill("A safe disposable end-to-end test job.");
  await page.getByRole("button", { name: "Create job" }).click();
  await expect(page.getByText("Job created successfully.", { exact: true })).toBeVisible();
  await expect(page.getByRole("heading", { name: `E2E Job ${suffix}` })).toBeVisible();

  const companyLogin = await login(request, companyEmail, "E2eCompany!2026");
  const jobs = await getJson(request, `/api/jobs/page?page=0&size=20&companyId=${companyId}`, companyLogin.accessToken);
  expect(jobs.status).toBe(200);
  const created = jobs.body.content.find((job) => job.title === `E2E Job ${suffix}`);
  expect(created).toBeTruthy();

  await page.getByRole("button", { name: "Edit" }).first().click();
  await expect(page.getByRole("heading", { name: "Edit job" })).toBeVisible();
  await page.getByLabel("Location").fill("Updated Test City");
  await page.getByRole("button", { name: "Save changes" }).click();
  await expect(page.getByText("Job updated successfully.", { exact: true })).toBeVisible();

  const updated = await getJson(request, `/api/jobs/${created.id}`, companyLogin.accessToken);
  expect(updated.status).toBe(200);
  expect(updated.body.location).toBe("Updated Test City");

  await page.goto("/company/applications");
  await expect(page.getByRole("heading", { name: "Applications", exact: true })).toBeVisible();

  await page.goto("/company/jobs");
  page.once("dialog", (dialog) => dialog.accept());
  await page.getByRole("button", { name: "Delete" }).first().click();
  await expect(page.getByText("Job deleted successfully.", { exact: true })).toBeVisible();

  const deleted = await getJson(request, `/api/jobs/${created.id}`, companyLogin.accessToken);
  expect([404, 410]).toContain(deleted.status);
});
