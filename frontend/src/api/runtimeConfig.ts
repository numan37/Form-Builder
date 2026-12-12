import { Log } from 'oidc-client-ts';

export const apiRuntimeConfig = {
  apiUrl: 'http://localhost:8080',
  oidc: {
    authority: '',
    clientId: '',
    redirectUri: `${window.location.origin}/callback`,
    postLogoutRedirectUri: window.location.origin,
  },
};

export async function loadRuntimeConfig() {
  const response = await fetch('/config.json', { cache: 'no-store' });
  if (!response.ok) throw new Error(`Could not load runtime config (${response.status})`);
  const config = await response.json();
  if (config.apiUrl) apiRuntimeConfig.apiUrl = config.apiUrl;
  if (config.oidc) apiRuntimeConfig.oidc = { ...apiRuntimeConfig.oidc, ...config.oidc };
  return apiRuntimeConfig;
}

export const enableOidcLogs = () => {
  Log.setLogger(console);
  Log.setLevel(Log.DEBUG);
};
