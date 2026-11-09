import { create } from "zustand";
import { createJSONStorage, persist } from "zustand/middleware";
import type { Role } from "../api/auth";

interface AuthState {
  token: string | null;
  name: string | null;
  role: Role | null;
  setSession: (token: string, name: string, role: Role) => void;
  logout: () => void;
}

export const useAuthStore = create<AuthState>()(
  persist(
    (set) => ({
      token: null,
      name: null,
      role: null,
      setSession: (token, name, role) => set({ token, name, role }),
      logout: () => set({ token: null, name: null, role: null }),
    }),
    {
      name: "ycyw-auth",
      // One session per tab: a client and an agent can be open side by side.
      storage: createJSONStorage(() => sessionStorage),
    },
  ),
);
