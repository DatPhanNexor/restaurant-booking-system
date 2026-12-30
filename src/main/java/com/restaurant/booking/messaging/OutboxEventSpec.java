package com.restaurant.booking.messaging;

/**
 * Declarative routing specification registered by owning domain modules so the messaging
 * outbox relay can deserialize and route domain events without importing business modules.
 */
public record OutboxEventSpec(
        String eventType,
        String routingKey,
        Class<?> payloadType
) {
}
