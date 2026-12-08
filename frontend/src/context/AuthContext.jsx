import { createContext, useCallback, useContext, useEffect, useMemo, useState } from "react";
import {
  clearAuthSession,
  readAuthSession,
  writeAuthSession,
} from "../utils/authStorage.js";

const AuthContext = createContext(null);
const SUPPORTED_ROLES = new Set(["STUDENT", "COMPANY", "ADMIN"]);

export function AuthProvider({ children }) {
  const [session, setSession] = useState(() => readAuthSession());

  const signIn = useCallback((loginResponse) => {
    if (
      typeof loginResponse?.accessToken !== "string" ||
      !loginResponse.accessToken.trim() ||
      !SUPPORTED_ROLES.has(loginResponse.role)
    ) {
      throw new Error("The server returned an invalid login response.");
    }

    const nextSession = {
      accessToken: loginResponse.accessToken,
      user: {
        userId: loginResponse.userId,
        fullName: loginResponse.fullName,
        email: loginResponse.email,
        role: loginResponse.role,
      },
    };

    writeAuthSession(nextSession);
    setSession(nextSession);
  }, []);

  const signOut = useCallback(() => {
    clearAuthSession();
    setSession(null);
  }, []);

  useEffect(() => {
    window.addEventListener("auth:unauthorized", signOut);
    return () => window.removeEventListener("auth:unauthorized", signOut);
  }, [signOut]);

  const value = useMemo(
    () => ({
      accessToken: session?.accessToken ?? null,
      user: session?.user ?? null,
      signIn,
      signOut,
    }),
    [session, signIn, signOut],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error("useAuth must be used within an AuthProvider.");
  }
  return context;
}
