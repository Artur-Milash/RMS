# Restaurant Management System

Run: `docker compose up --build`

- Restaurant client (OIDC login via Keycloak): http://localhost:3000
- Test users: `admin/admin` (MANAGER), `waiter/waiter` (WAITER), `cheff/cheff` (CHEF)
- New accounts can be registered from the client and receive the WAITER role.
- Keycloak administration: http://localhost:8081 (admin/admin)
- API gateway (JWT): http://localhost:8080 (`POST /api/auth/login`, then `Authorization: Bearer <token>`)
- Swagger: http://localhost:8080/swagger-ui.html
- Order service Swagger: use the dynamically published port shown by `docker compose ps`.
- Reservation service Swagger: http://localhost:8083/swagger-ui.html
- Reporting service Swagger: http://localhost:8082/swagger-ui.html
- Reservation service status: http://localhost:8083/reservations/status
- Order service status: http://localhost:8084/orders/status
- Reporting service status: http://localhost:8082/reports/status
- RabbitMQ management UI: http://localhost:15672 (`restaurant/restaurant`)

Tests: `.\gradlew.bat test --console=plain`

Postman Lab 10 checks: import [postman/lab10.postman_collection.json](./postman/lab10.postman_collection.json) and run the `lab10` folder in order. The collection includes setup, idempotency replay and user-scoping checks, the not-found resilience check, and a circuit-breaker failure loop. The collection description includes the steps for running two order-service instances to inspect ShedLock behavior.

To inspect event delivery, create an order with `POST /api/orders`, confirm a pending reservation with `POST /api/reservations/{id}/confirm`, or pay a pending bill with `POST /api/bills/{id}/pay`. Then query `GET http://localhost:8082/reports/events`.