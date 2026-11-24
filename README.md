# Restaurant Management System

Run: `docker compose up --build`

- UI (OIDC via Keycloak): http://localhost:8080 (users: admin/admin123 MANAGER, waiter/waiter123 WAITER, chef/chef123 CHEF)
- Keycloak: http://localhost:8081 (admin/admin)
- API (JWT): `POST /api/auth/login`, then `Authorization: Bearer <token>`
- Swagger: http://localhost:8080/swagger-ui.html
- Requests: `requests.http` or `restaurant-management-system.postman_collection.json`

Local run: start `postgres` and `keycloak` with docker compose, then `gradle bootRun`.
