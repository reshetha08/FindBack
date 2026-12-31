import { createContext, useCallback, useContext, useEffect, useState } from "react";
import { getMe, login as loginApi } from "../api/authApi";
import { TOKEN_KEY, setUnauthorizedHandler } from "../api/client";

const LAST_ROLE_KEY = "findback_last_role";
const AuthContext = createContext(null);

export function loginPathForRole(role) {
  if (role === "DESK_STAFF") return "/staff/login";
  if (role === "COORDINATOR") return "/admin/login";
  return "/login";
}

export function homePathForRole(role) {
  if (role === "DESK_STAFF") return "/desk";
  if (role === "COORDINATOR") return "/admin";
  return "/";
}

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [token, setToken] = useState(() => localStorage.getItem(TOKEN_KEY));
  const [lastRole, setLastRole] = useState(() => localStorage.getItem(LAST_ROLE_KEY) || "USER");
  const [loading, setLoading] = useState(Boolean(localStorage.getItem(TOKEN_KEY)));

  const logout = useCallback(() => {
    const loginPath = loginPathForRole(localStorage.getItem(LAST_ROLE_KEY) || "USER");
    localStorage.removeItem(TOKEN_KEY);
    setToken(null);
    setUser(null);
    return loginPath;
  }, []);

  useEffect(() => {
    setUnauthorizedHandler(logout);
    return () => setUnauthorizedHandler(null);
  }, [logout]);

  useEffect(() => {
    const storedToken = localStorage.getItem(TOKEN_KEY);
    if (!storedToken) {
      setLoading(false);
      return;
    }

    let cancelled = false;
    setLoading(true);
    getMe()
      .then((me) => {
        if (!cancelled) {
          localStorage.setItem(LAST_ROLE_KEY, me.role);
          setLastRole(me.role);
          setUser(me);
        }
      })
      .catch(() => {
        if (!cancelled) {
          logout();
        }
      })
      .finally(() => {
        if (!cancelled) {
          setLoading(false);
        }
      });

    return () => {
      cancelled = true;
    };
  }, [logout]);

  const login = useCallback(async (email, password, expectedRole) => {
    const data = await loginApi({ email, password });
    if (expectedRole && data.user.role !== expectedRole) {
      const err = new Error("Use the correct login page for your account");
      err.isRoleMismatch = true;
      throw err;
    }
    localStorage.setItem(TOKEN_KEY, data.accessToken);
    localStorage.setItem(LAST_ROLE_KEY, data.user.role);
    setLastRole(data.user.role);
    setToken(data.accessToken);
    setUser(data.user);
    return data.user;
  }, []);

  return (
    <AuthContext.Provider
      value={{
        user,
        token,
        loading,
        lastLoginPath: loginPathForRole(lastRole),
        login,
        logout,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error("useAuth must be used inside AuthProvider");
  }
  return ctx;
}
