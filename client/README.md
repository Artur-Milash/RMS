# Restaurant client

The static client is served by nginx and built with Docker Compose; no frontend build step is required.

- Open the client at `http://localhost:3000`.
- Sign-in and self-registration use the Keycloak realm `restaurant` with the public OIDC client `restaurant-web` and authorization code flow with PKCE.
- New Keycloak accounts receive the `WAITER` realm role by default.
- API requests use the Keycloak access token as a Bearer token. nginx forwards `/api/*` to the Spring Boot service, keeping API calls same-origin.
- `public/config.js` contains the browser-facing Keycloak URL. `API_URL` in Compose configures the nginx-to-backend route.

Start the application with `docker compose up --build` from the repository root. If Keycloak has already imported the realm, recreate it to load realm configuration changes:

```sh
docker compose up -d --force-recreate keycloak
```
