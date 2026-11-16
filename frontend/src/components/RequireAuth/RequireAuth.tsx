import { useEffect } from "react";
import { Navigate, Outlet } from "react-router";
import { decodeToken } from "../../api/auth";
import { useAuthStore } from "../../store/auth";

/**
 * Route guard: anonymous visitors go to the login page. Also ends the session when the token expires,
 * so a page that is only receiving messages doesn't keep looking connected.
 */
export default function RequireAuth() {
  const token = useAuthStore((state) => state.token);
  const logout = useAuthStore((state) => state.logout);

  useEffect(() => {
    if (!token) return;
    const { exp } = decodeToken(token);
    if (!exp) return;
    const timer = setTimeout(logout, exp * 1000 - Date.now());
    return () => clearTimeout(timer);
  }, [token, logout]);

  if (!token) {
    return <Navigate to="/login" replace />;
  }
  return <Outlet />;
}
