package com.restaurant.booking.order;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Domain event published to RabbitMQ after a food order is persisted and committed.
 */
public record FoodOrderPlacedEvent(
        String eventId,
        String eventVersion,
        Long orderId,
        String orderCode,
        Long reservationId,
        String reservationCode,
        Long userId,
        int totalQuantity,
        BigDecimal totalAmount,
        LocalDateTime occurredAt
) {
    public static final String CURRENT_VERSION = "1.0";
    public static final String EVENT_TYPE = "FOOD_ORDER_PLACED";
}
