# Restaurant Management System

Run: `docker compose up --build`

- Restaurant client (OIDC login via Keycloak): http://localhost:3000
- Test users: `admin/admin` (MANAGER), `waiter/waiter` (WAITER), `cheff/cheff` (CHEF)
- New accounts can be registered from the client and receive the WAITER role.
- Keycloak administration: http://localhost:8081 (admin/admin)
- API gateway (JWT): http://localhost:8080 (`POST /api/auth/login`, then `Authorization: Bearer <token>`)
- Swagger: http://localhost:8080/swagger-ui.html
- Order service Swagger: http://localhost:8084/swagger-ui.html
- Reservation service Swagger: http://localhost:8083/swagger-ui.html
- Reporting service Swagger: http://localhost:8082/swagger-ui.html
- Reservation service status: http://localhost:8083/reservations/status
- Order service status: http://localhost:8084/orders/status
- Reporting service status: http://localhost:8082/reports/status
- RabbitMQ management UI: http://localhost:15672 (`restaurant/restaurant`)

Tests: `.\gradlew.bat test --console=plain`

Order creation, reservation confirmation, and bill payment publish events asynchronously to RabbitMQ, so core service requests do not wait for reporting storage. The reporting service stores each received event once and exposes records at `/reports/events`.

The reporting service keeps Quartz schedules in its PostgreSQL database (the `QRTZ_*` tables are managed by Liquibase): scheduled reports cover the last completed day/month, and generated report PDFs older than 90 days are cleaned up daily at 04:00. Manual report generation covers the current day/month to date. All schedules use the configured time zone.

Sales reports use the reporting service's deduplicated `BILL_PAID` event projection rather than querying the order service's private bills table.

To inspect event delivery, create an order with `POST /api/orders`, confirm a pending reservation with `POST /api/reservations/{id}/confirm`, or pay a pending bill with `POST /api/bills/{id}/pay`. Then query `GET http://localhost:8082/reports/events`.