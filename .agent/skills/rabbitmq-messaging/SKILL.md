---
name: rabbitmq-messaging
description: Implement and verify Spring AMQP / RabbitMQ async workflows with transactional outbox, publisher confirms, idempotent consumers, retries, and dead-letter queues.
---

# RabbitMQ Messaging Skill

## Pattern Used in This Project
1. Persist business state (`Reservation` or `FoodOrder`) + `OutboxEvent` atomically inside one MySQL transaction.
2. Trigger `OutboxRelayService` via `TransactionSynchronization.afterCommit()` using `PESSIMISTIC_WRITE` on the outbox row so concurrent relays cannot double-publish.
3. Verify RabbitMQ correlated publisher confirms (`spring.rabbitmq.publisher-confirm-type=correlated`, `mandatory=true`) and zero unroutable returns before marking `OutboxEvent` as `PUBLISHED`.
4. Reuse one durable exchange (`restaurant.reservation.exchange`) and one durable notification queue (`restaurant.reservation.notification.queue`) bound to `reservation.confirmed`, `order.placed`, and `order.status.changed`.
5. Ensure `@RabbitListener` / `@RabbitHandler` consumer idempotency via unique `notifications.event_id`, with 3 retries routing persistent failures to `restaurant.reservation.notification.dlq`.
