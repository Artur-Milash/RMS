# Restaurant Management System

Run: `docker compose up --build`

The system uses independent services:

- Restaurant core service: tables, menu, products, recipes, inventory, users, and authentication
- Order service: orders and order items
- Reservation service: reservations
- Reporting service: business events and sales reports

The API gateway on port 8080 routes order, reservation, and reporting paths to their owning services and sends other API paths to the restaurant core service. The order and reservation services use REST to validate core data and publish reporting events through RabbitMQ. Docker Compose provides a separate PostgreSQL database for each service.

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
- Generate a daily/monthly sales report: `POST http://localhost:8082/reports/sales/DAILY/generate` or `POST http://localhost:8082/reports/sales/MONTHLY/generate`
- Download a generated sales report: `GET http://localhost:8082/reports/sales/DAILY/download`
- Business events consumed by reporting: `GET http://localhost:8082/reports/events`
- RabbitMQ management UI: http://localhost:15672 (`restaurant/restaurant`)
- Requests: `requests.http`, `role-based-requests.http`, `products.http`, or the Postman collection in `postman/collections/Restaurant Management System`

Tests: `.\gradlew.bat test --console=plain`

Order creation, reservation confirmation, and bill payment publish events asynchronously to RabbitMQ, so core service requests do not wait for reporting storage. The reporting service stores each received event once and exposes records at `/reports/events`.

To inspect event delivery, create an order with `POST /api/orders`, confirm a pending reservation with `POST /api/reservations/{id}/confirm`, or pay a pending bill with `POST /api/bills/{id}/pay`. Then query `GET http://localhost:8082/reports/events`.