import { test, expect } from "@playwright/test";
import { postJson, getJson, login } from "./helpers.js";

test("admin login, dashboard, and management workflows", async ({ page, request }) => {
  expect((await getJson(request, "/api/students/me/dashboard")).status).toBe(401);
  const admin = await login(request, "e2e-admin@example.test", "E2eAdmin!2026");
  const suffix = `${Date.now()}`;

  await page.goto("/login");
  await page.getByLabel("Email address").fill("e2e-admin@example.test");
  await page.getByLabel("Password").fill("E2eAdmin!2026");
  await page.getByRole("button", { name: "Sign in" }).click();
  await expect(page).toHaveURL(/\/admin\/dashboard$/);
  await expect(page.getByRole("heading", { name: "Placement operations" })).toBeVisible();

  await page.goto("/admin/students");
  await expect(page.getByRole("heading", { name: "Student management" })).toBeVisible();
  await page.getByRole("button", { name: "Add student profile" }).click();
  await page.getByLabel("Full name").fill(`Admin E2E Student ${suffix}`);
  await page.getByLabel("Profile email").fill(`admin-e2e-student-${suffix}@example.test`);
  await page.getByLabel("Branch").fill("CSE");
  await page.getByLabel("Graduation year").fill("2028");
  await page.getByLabel("CGPA (0–10)").fill("8.25");
  await page.getByRole("button", { name: "Create profile" }).click();
  await expect(page.getByText("Student profile created.", { exact: true })).toBeVisible();

  const students = await getJson(request, "/api/students", admin.accessToken);
  expect(students.status).toBe(200);
  expect(students.body.some((student) =>
    student.email === `admin-e2e-student-${suffix}@example.test`
  )).toBe(true);

  await page.goto("/admin/companies");
  await expect(page.getByRole("heading", { name: "Company management" })).toBeVisible();

  await page.goto("/admin/jobs");
  await expect(page.getByRole("heading", { name: "Job management" })).toBeVisible();

  await page.goto("/admin/applications");
  await expect(page.getByRole("heading", { name: "Application management" })).toBeVisible();

  await page.goto("/admin/company-users");
  await expect(page.getByRole("heading", { name: "Create company user" })).toBeVisible();
});
