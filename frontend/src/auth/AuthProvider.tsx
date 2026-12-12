import { createContext, useContext, useEffect, useMemo, useState, type ReactNode } from 'react';
import { UserManager, type User } from 'oidc-client-ts';
import { apiRuntimeConfig, loadRuntimeConfig } from '../api/runtimeConfig';

interface AuthContextValue {
  authenticated: boolean;
  loading: boolean;
  error?: string;
  login: () => Promise<void>;
  logout: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue>({
  authenticated: false,
  loading: true,
  login: async () => {},
  logout: async () => {},
});

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [manager, setManager] = useState<UserManager>();
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string>();

  useEffect(() => {
    let active = true;
    let currentManager: UserManager | undefined;
    let loadedHandler: ((user: User) => void) | undefined;
    let unloadedHandler: (() => void) | undefined;
    const initialize = async () => {
      try {
        await loadRuntimeConfig();
        if (!apiRuntimeConfig.oidc.authority || !apiRuntimeConfig.oidc.clientId) {
          throw new Error('OIDC authority and clientId must be configured in public/config.json');
        }
        currentManager = new UserManager({
          authority: apiRuntimeConfig.oidc.authority,
          client_id: apiRuntimeConfig.oidc.clientId,
          redirect_uri: apiRuntimeConfig.oidc.redirectUri,
          post_logout_redirect_uri: apiRuntimeConfig.oidc.postLogoutRedirectUri,
          response_type: 'code',
          scope: 'openid profile email',
          automaticSilentRenew: true,
        });
        loadedHandler = (next: User) => {
          setUser(next);
          localStorage.setItem('oidc_access_token', next.access_token);
        };
        unloadedHandler = () => {
          setUser(null);
          localStorage.removeItem('oidc_access_token');
        };
        currentManager.events.addUserLoaded(loadedHandler);
        currentManager.events.addUserUnloaded(unloadedHandler);
        if (window.location.pathname === '/callback') {
          const callbackUser = await currentManager.signinRedirectCallback();
          loadedHandler(callbackUser);
          window.history.replaceState({}, document.title, '/forms');
        } else {
          const existing = await currentManager.getUser();
          if (existing && !existing.expired) loadedHandler(existing);
          else unloadedHandler();
        }
        if (active) setManager(currentManager);
      } catch (initializationError) {
        if (active) setError(initializationError instanceof Error ? initializationError.message : 'Authentication initialization failed');
      } finally {
        if (active) setLoading(false);
      }
    };
    void initialize();
    return () => {
      active = false;
      if (currentManager) {
        if (loadedHandler) currentManager.events.removeUserLoaded(loadedHandler);
        if (unloadedHandler) currentManager.events.removeUserUnloaded(unloadedHandler);
      }
    };
  }, []);

  const value = useMemo<AuthContextValue>(() => ({
    authenticated: Boolean(user && !user.expired),
    loading,
    error,
    login: async () => {
      if (!manager) throw new Error('OIDC is not initialized');
      await manager.signinRedirect();
    },
    logout: async () => {
      if (!manager) throw new Error('OIDC is not initialized');
      await manager.signoutRedirect();
    },
  }), [user, loading, error, manager]);

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuthContext() {
  return useContext(AuthContext);
}
