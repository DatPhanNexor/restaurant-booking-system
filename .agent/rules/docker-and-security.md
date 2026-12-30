---
description: Docker Compose containerization, VNPay payment security, and application security baseline
---

# Docker and Security Rules

- Use Compose project name `restaurant-booking-system` with strictly 3 default containers started via `docker compose up -d --build`:
  - `restaurant-web` (`restaurant-booking-system:local`, HTTP `127.0.0.1:8080:8080`)
  - `restaurant-database` (`restaurant-database:local`, MySQL 8.0 + phpMyAdmin 5.2.2 supervised by `supervisord` for local demo, HTTP `127.0.0.1:8081:80`, MySQL `:3306` internal only)
  - `restaurant-rabbitmq` (`rabbitmq:4-management`, HTTP Management `127.0.0.1:15672:15672`, AMQP `:5672` internal only)
- Do not publish raw non-HTTP ports (`3307`, `5672`) in the default `compose.yaml`; use optional `compose.external-ports.yaml` only when external desktop DB/AMQP tools are explicitly needed.
- Document clearly that combining MySQL and phpMyAdmin in `restaurant-database` is a local-demo convenience image (not recommended for production).
- Preserve existing persistent volumes (`restaurant_booking_mysql_data`, `restaurant_booking_rabbitmq_data`); never run `docker compose down -v` or `docker system prune` without explicit authorization.
- Use multi-stage `Dockerfile` (`eclipse-temurin:21-jdk` -> `eclipse-temurin:21-jre`), non-root `spring` user on `restaurant-web`, UTF-8 encoding, `Asia/Ho_Chi_Minh` timezone, and health checks covering MySQL + phpMyAdmin + Spring Boot + RabbitMQ.
- Hash passwords with BCrypt, keep Spring Security CSRF enabled globally, enforce RBAC & ownership, and verify VNPay HMAC-SHA512 server-side in IPN without ever logging `VNPAY_HASH_SECRET`.
