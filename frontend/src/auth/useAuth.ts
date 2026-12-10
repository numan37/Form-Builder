import { useEffect, useState } from 'react';

export function useAuth() {
  const [authenticated, setAuthenticated] = useState(false);

  useEffect(() => {
    setAuthenticated(Boolean(localStorage.getItem('oidc_access_token')));
  }, []);

  return {
    authenticated,
    login: () => {
      localStorage.setItem('oidc_access_token', 'development');
      setAuthenticated(true);
    },
    logout: () => {
      localStorage.removeItem('oidc_access_token');
      setAuthenticated(false);
    },
  };
}
