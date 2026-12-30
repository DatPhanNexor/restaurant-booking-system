---
description: Java 21 clean coding standards for Restaurant Booking System
---

# Java Coding Rules

- Target **Java 21 LTS** consistently across `pom.xml`, `Dockerfile`, and GitHub Actions.
- Use standard PascalCase class names, camelCase methods/fields, and UPPER_SNAKE_CASE constants. Never use Vietnamese class names or lowercase class identifiers.
- Prefer **constructor injection** exclusively; do not use field `@Autowired`.
- Use Java `record` for immutable DTOs, view projections, and RabbitMQ events (`ReservationConfirmedEvent`, `TableAvailabilityView`, `AdminDashboardStats`).
- Use explicit `enum` types (`UserRole`, `SeatingZone`, `ReservationStatus`, `NotificationStatus`, `OutboxStatus`) instead of magic integers or raw strings.
- Use `java.time` (`LocalDate`, `LocalTime`, `LocalDateTime`, `Clock`) pinned to `Asia/Ho_Chi_Minh`; never use legacy `java.util.Date`.
- Throw domain-specific exceptions (`BusinessRuleException`, `ReservationConflictException`, `ResourceNotFoundException`) with clear Vietnamese user-facing messages.
