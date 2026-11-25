// OIDC authorization code flow with PKCE for the public Keycloak client.
const Auth = (() => {
  const config = window.CONFIG;
  const endpoint = `${config.keycloakUrl}/realms/${config.realm}/protocol/openid-connect`;
  const redirectUri = `${location.origin}/`;
  const storage = sessionStorage;
  let tokens = null;

  try {
    tokens = JSON.parse(storage.getItem('tokens') || 'null');
    if (!tokens || typeof tokens.access_token !== 'string' || typeof tokens.expiresAt !== 'number') {
      tokens = null;
      storage.removeItem('tokens');
    }
  } catch {
    storage.removeItem('tokens');
  }

  const base64Url = bytes => btoa(String.fromCharCode(...new Uint8Array(bytes)))
    .replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
  const randomValue = () => base64Url(crypto.getRandomValues(new Uint8Array(32)));

  function saveTokens(response) {
    if (!response.access_token || !response.expires_in) {
      throw new Error('Keycloak returned an invalid token response.');
    }
    tokens = { ...response, expiresAt: Date.now() + response.expires_in * 1000 };
    storage.setItem('tokens', JSON.stringify(tokens));
  }

  async function requestTokens(params) {
    const response = await fetch(`${endpoint}/token`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
      body: new URLSearchParams({ client_id: config.clientId, ...params })
    });
    if (!response.ok) {
      throw new Error(`Keycloak token request failed (${response.status}).`);
    }
    saveTokens(await response.json());
  }

  async function authenticate(action) {
    const verifier = randomValue();
    const state = randomValue();
    storage.setItem('pkce', JSON.stringify({ verifier, state }));

    try {
      const challenge = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(verifier));
      const query = new URLSearchParams({
        client_id: config.clientId,
        redirect_uri: redirectUri,
        response_type: 'code',
        scope: 'openid profile email',
        state,
        code_challenge: base64Url(challenge),
        code_challenge_method: 'S256'
      });
      const authEndpoint = action === 'register' ? `${endpoint}/registrations` : `${endpoint}/auth`;
      location.assign(`${authEndpoint}?${query}`);
    } catch (error) {
      storage.removeItem('pkce');
      throw error;
    }
  }

  async function init() {
    const query = new URLSearchParams(location.search);
    if (query.has('error')) {
      history.replaceState(null, '', '/');
      throw new Error(query.get('error_description') || 'Sign-in was cancelled or failed.');
    }
    if (query.has('code')) {
      let saved;
      try {
        saved = JSON.parse(storage.getItem('pkce') || 'null');
      } catch {
        saved = null;
      }
      storage.removeItem('pkce');
      history.replaceState(null, '', '/');
      if (!saved || query.get('state') !== saved.state) {
        throw new Error('The sign-in response could not be verified. Please try again.');
      }
      await requestTokens({
        grant_type: 'authorization_code',
        code: query.get('code'),
        redirect_uri: redirectUri,
        code_verifier: saved.verifier
      });
    }
    return Boolean(tokens);
  }

  async function getToken() {
    if (!tokens) {
      await authenticate();
      return new Promise(() => {});
    }
    if (tokens.expiresAt - Date.now() < 30000) {
      try {
        await requestTokens({ grant_type: 'refresh_token', refresh_token: tokens.refresh_token });
      } catch {
        clear();
        await authenticate();
        return new Promise(() => {});
      }
    }
    return tokens.access_token;
  }

  function logout() {
    const idToken = tokens && tokens.id_token;
    clear();
    const query = new URLSearchParams({ post_logout_redirect_uri: redirectUri, client_id: config.clientId });
    if (idToken) query.set('id_token_hint', idToken);
    location.assign(`${endpoint}/logout?${query}`);
  }

  function clear() {
    storage.removeItem('tokens');
    tokens = null;
  }

  return {
    init,
    isAuthenticated: () => Boolean(tokens),
    getToken,
    login: () => authenticate(),
    register: () => authenticate('register'),
    logout,
    clear
  };
})();
