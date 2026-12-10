import { Log } from 'oidc-client-ts';

export const apiRuntimeConfig = {
  apiUrl: 'http://localhost:8080',
};

export async function loadRuntimeConfig() {
  try {
    const response = await fetch('/config.json', { cache: 'no-store' });
    if (!response.ok) return;
    const config = await response.json();
    if (config.apiUrl) apiRuntimeConfig.apiUrl = config.apiUrl;
  } catch {
    // Keep development defaults.
  }
}

export const enableOidcLogs = () => {
  Log.setLogger(console);
  Log.setLevel(Log.DEBUG);
};
