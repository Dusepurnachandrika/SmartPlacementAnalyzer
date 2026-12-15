export const API = process.env.PLAYWRIGHT_API_BASE_URL ?? "http://127.0.0.1:8080";

export async function postJson(request, path, body, token) {
  const response = await request.post(`${API}${path}`, {
    data: body,
    headers: token ? { Authorization: `Bearer ${token}` } : {},
  });
  return { status: response.status(), body: await response.json().catch(() => null) };
}

export async function getJson(request, path, token) {
  const response = await request.get(`${API}${path}`, {
    headers: token ? { Authorization: `Bearer ${token}` } : {},
  });
  return { status: response.status(), body: await response.json().catch(() => null) };
}

export async function putJson(request, path, body, token) {
  const response = await request.put(`${API}${path}`, {
    data: body,
    headers: token ? { Authorization: `Bearer ${token}` } : {},
  });
  return { status: response.status(), body: await response.json().catch(() => null) };
}

export async function login(request, email, password) {
  const result = await postJson(request, "/api/auth/login", { email, password });
  if (result.status !== 200 || !result.body?.accessToken) {
    throw new Error(`Login failed for ${email}: ${result.status}`);
  }
  return result.body;
}

export async function registerStudent(request, suffix) {
  const student = {
    fullName: `E2E Student ${suffix}`,
    email: `e2e-student-${suffix}@example.test`,
    password: "E2eStudent!2026",
  };
  const result = await postJson(request, "/api/auth/register", student);
  if (result.status !== 202) {
    throw new Error(`Student registration failed: ${result.status}`);
  }
  return student;
}
