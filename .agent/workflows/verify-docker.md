---
description: Verify Docker image builds, 3-container startup under restaurant-booking-system, all 3 HTTP web ports, and data persistence
---

# Verify Docker Workflow

1. Validate Compose config: `docker compose config --quiet`.
2. Build and start the 3 containers under project `restaurant-booking-system` (`restaurant-web`, `restaurant-database`, `restaurant-rabbitmq`):
   ```powershell
   docker compose up -d --build
   ```
3. Verify all 3 containers report `Up (healthy)`: `docker compose ps`.
4. Verify all 3 clickable HTTP web ports return HTTP 200 without errors:
   - `Invoke-RestMethod http://127.0.0.1:8080/actuator/health` -> `UP` (`restaurant-web`)
   - `Invoke-WebRequest http://127.0.0.1:8081` -> `200` phpMyAdmin (`restaurant-database`)
   - `Invoke-WebRequest http://127.0.0.1:15672` -> `200` RabbitMQ Management (`restaurant-rabbitmq`)
5. Confirm restart preserves data (`docker compose restart restaurant-web restaurant-database`; never run `docker compose down -v`).
