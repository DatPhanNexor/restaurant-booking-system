---
name: docker-compose
description: Build, run, inspect, and troubleshoot the 3-container restaurant-booking-system Docker Compose stack (restaurant-web, restaurant-database, restaurant-rabbitmq).
---

# Docker Compose Skill

## Project & 3 Default Containers (`name: restaurant-booking-system`)
- `restaurant-web` (`image: restaurant-booking-system:local`, HTTP `127.0.0.1:8080:8080`, non-root `spring`)
- `restaurant-database` (`image: restaurant-database:local`, MySQL 8.0 + phpMyAdmin 5.2.2 via `supervisord`, HTTP `127.0.0.1:8081:80`, internal MySQL `:3306`, volume `restaurant_booking_mysql_data`) — *local demo custom image*
- `restaurant-rabbitmq` (`image: rabbitmq:4-management`, HTTP `127.0.0.1:15672:15672`, internal AMQP `:5672`, volume `restaurant_booking_rabbitmq_data`)

## Standard Commands
- Validate config: `docker compose config --quiet`
- Start/rebuild 3 containers: `docker compose up -d --build`
- Optional external desktop DB/AMQP ports (only if needed): `docker compose -f compose.yaml -f compose.external-ports.yaml up -d`
- Inspect health & ports: `docker compose ps`
- View logs: `docker compose logs --tail=100 restaurant-web` (or `restaurant-database`, `restaurant-rabbitmq`)
- Run SQL inside Docker network: `docker compose exec restaurant-database mysql -urestaurant_app -prestaurant_app_2026 restaurant_booking_db`
- Stop without deleting data: `docker compose stop`

## Verification Checklist
- `http://127.0.0.1:8080/actuator/health` returns `UP` and `http://127.0.0.1:8080` opens Restaurant Booking System.
- `http://127.0.0.1:8081` opens phpMyAdmin login (cookie auth, no arbitrary server, no auto-root) and browses `restaurant_booking_db`.
- `http://127.0.0.1:15672` opens RabbitMQ Management (`restaurant_mq` / `restaurant_mq_2026`) showing exchange, queue (4 routing keys), and DLQ.
- Never run `docker compose down -v` or `docker system prune` without explicit authorization.
