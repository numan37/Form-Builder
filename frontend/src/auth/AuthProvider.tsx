import { createContext, useContext, type ReactNode } from 'react';

interface AuthContextValue {
  authenticated: boolean;
}

const AuthContext = createContext<AuthContextValue>({ authenticated: false });

export function AuthProvider({ children }: { children: ReactNode }) {
  return <AuthContext.Provider value={{ authenticated: true }}>{children}</AuthContext.Provider>;
}

export function useAuthContext() {
  return useContext(AuthContext);
}
