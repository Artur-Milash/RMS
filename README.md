# Restaurant Management System

Run: `docker compose up --build`

- Restaurant client (OIDC login via Keycloak): http://localhost:3000
- Test users: `admin/admin` (MANAGER), `waiter/waiter` (WAITER), `cheff/cheff` (CHEF)
- New accounts can be registered from the client and receive the WAITER role.
- Keycloak administration: http://localhost:8081 (admin/admin)
- API (JWT): http://localhost:8080 (`POST /api/auth/login`, then `Authorization: Bearer <token>`)
- Swagger: http://localhost:8080/swagger-ui.html
- Requests: `requests.http` or `restaurant-management-system.postman_collection.json`
- `GET /api/orders` is paginated (`page=0`, `size=20` by default; maximum `size=50`).

Local run: start `postgres` and `keycloak` with docker compose, then `gradle bootRun`.

Tests: `.\gradlew.bat test --console=plain`
