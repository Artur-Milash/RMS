# Restaurant Management System

Run: `docker compose up --build`

- Restaurant client (OIDC login via Keycloak): http://localhost:3000
- Test users: `admin/admin` (MANAGER), `waiter/waiter` (WAITER), `cheff/cheff` (CHEF)
- New accounts can be registered from the client and receive the WAITER role.
- Keycloak administration: http://localhost:8081 (admin/admin)
- API (JWT): http://localhost:8080 (`POST /api/auth/login`, then `Authorization: Bearer <token>`)
- Swagger: http://localhost:8080/swagger-ui.html
- Reservation service status: http://localhost:8083/reservations/status
- Reporting service status: http://localhost:8082/reports/status
- Generate a daily/monthly sales report: `POST http://localhost:8082/reports/sales/DAILY/generate` or `POST http://localhost:8082/reports/sales/MONTHLY/generate`
- Download a generated sales report: `GET http://localhost:8082/reports/sales/DAILY/download`
- Business events consumed by reporting: `GET http://localhost:8082/reports/events`
- RabbitMQ management UI: http://localhost:15672 (`restaurant/restaurant`)
- Requests: `requests.http` or `restaurant-management-system.postman_collection.json`
- `GET /api/orders` is paginated (`page=0`, `size=20` by default; maximum `size=50`).

Tests: `.\gradlew.bat test --console=plain`

Order creation, reservation confirmation, and bill payment are written to a transactional outbox and delivered through RabbitMQ to the reporting service. The reporting service stores each event once and exposes the received records at `/reports/events`.

To inspect event delivery, create an order with `POST /api/orders`, confirm a pending reservation with `POST /api/reservations/{id}/confirm`, or pay a pending bill with `POST /api/bills/{id}/pay`. Then query `GET http://localhost:8082/reports/events`.