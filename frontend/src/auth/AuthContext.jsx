import { createContext, useCallback, useContext, useEffect, useMemo, useState } from "react";
import { api, setUnauthorizedHandler, tokenStore } from "../api/client";

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(Boolean(tokenStore.get()));

  const logout = useCallback(() => {
    tokenStore.clear();
    setUser(null);
  }, []);

  // when the API says "401" for a saved token, log out automatically
  useEffect(() => {
    setUnauthorizedHandler(logout);
  }, [logout]);

  // on page load, restore the user from the saved token
  useEffect(() => {
    if (!tokenStore.get()) {
      return;
    }
    api("/api/auth/me")
      .then(setUser)
      .catch(() => tokenStore.clear())
      .finally(() => setLoading(false));
  }, []);

  const login = useCallback(async (email, password) => {
    const result = await api("/api/auth/login", {
      method: "POST",
      body: { email, password },
      auth: false,
    });
    tokenStore.set(result.accessToken);
    setUser(result.user);
  }, []);

  const register = useCallback(
    async (form) => {
      await api("/api/auth/register", { method: "POST", body: form, auth: false });
      await login(form.email, form.password);
    },
    [login],
  );

  const value = useMemo(
    () => ({ user, loading, login, register, logout }),
    [user, loading, login, register, logout],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  return useContext(AuthContext);
}