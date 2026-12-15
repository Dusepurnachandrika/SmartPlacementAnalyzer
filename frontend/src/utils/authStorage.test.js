import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import {
  clearAuthSession,
  getAccessToken,
  readAuthSession,
  writeAuthSession,
} from "./authStorage.js";

function createSessionStorage() {
  const values = new Map();
  return {
    getItem: (key) => values.get(key) ?? null,
    setItem: (key, value) => values.set(key, String(value)),
    removeItem: (key) => values.delete(key),
  };
}

describe("authentication session storage", () => {
  beforeEach(() => {
    vi.stubGlobal("window", { sessionStorage: createSessionStorage() });
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it("writes and reads a supported user session", () => {
    const session = {
      accessToken: "test-token",
      user: { userId: 7, fullName: "Test User", email: "test@example.com", role: "STUDENT" },
    };

    writeAuthSession(session);

    expect(readAuthSession()).toEqual(session);
    expect(getAccessToken()).toBe("test-token");
  });

  it("clears a session whose stored user JSON is malformed", () => {
    window.sessionStorage.setItem("smart-placement.access-token", "stale-token");
    window.sessionStorage.setItem("smart-placement.user", "{");

    expect(readAuthSession()).toBeNull();
    expect(getAccessToken()).toBeNull();
  });

  it("clears sessions with unsupported roles", () => {
    window.sessionStorage.setItem("smart-placement.access-token", "stale-token");
    window.sessionStorage.setItem(
      "smart-placement.user",
      JSON.stringify({ role: "UNKNOWN" }),
    );

    expect(readAuthSession()).toBeNull();
    expect(getAccessToken()).toBeNull();
  });

  it("removes both session values on logout", () => {
    writeAuthSession({
      accessToken: "test-token",
      user: { role: "COMPANY" },
    });

    clearAuthSession();

    expect(getAccessToken()).toBeNull();
    expect(readAuthSession()).toBeNull();
  });
});
