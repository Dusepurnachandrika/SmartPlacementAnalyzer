const ACCESS_TOKEN_KEY = "smart-placement.access-token";
const USER_KEY = "smart-placement.user";
const SUPPORTED_ROLES = new Set(["STUDENT", "COMPANY", "ADMIN"]);

export function getAccessToken() {
  return window.sessionStorage.getItem(ACCESS_TOKEN_KEY);
}

export function readAuthSession() {
  try {
    const accessToken = window.sessionStorage.getItem(ACCESS_TOKEN_KEY);
    const userJson = window.sessionStorage.getItem(USER_KEY);
    if (!accessToken || !userJson) {
      clearAuthSession();
      return null;
    }

    let user;
    try {
      user = JSON.parse(userJson);
    } catch {
      clearAuthSession();
      return null;
    }

    if (!user || !SUPPORTED_ROLES.has(user.role)) {
      clearAuthSession();
      return null;
    }

    return { accessToken, user };
  } catch {
    return null;
  }
}

export function writeAuthSession(session) {
  try {
    window.sessionStorage.setItem(ACCESS_TOKEN_KEY, session.accessToken);
    window.sessionStorage.setItem(USER_KEY, JSON.stringify(session.user));
  } catch {
    try {
      clearAuthSession();
    } catch {
      throw new Error("This browser could not save your session. Check its storage settings.");
    }
    throw new Error("This browser could not save your session. Check its storage settings.");
  }
}

export function clearAuthSession() {
  window.sessionStorage.removeItem(ACCESS_TOKEN_KEY);
  window.sessionStorage.removeItem(USER_KEY);
}
