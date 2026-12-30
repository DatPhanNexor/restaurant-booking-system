package com.restaurant.booking.order;

import java.time.LocalDateTime;

/**
 * Domain event published to RabbitMQ after an administrator updates a food order status.
 */
public record FoodOrderStatusChangedEvent(
        String eventId,
        String eventVersion,
        Long orderId,
        String orderCode,
        Long reservationId,
        String reservationCode,
        Long userId,
        String previousStatus,
        String newStatus,
        String newStatusDisplayName,
        LocalDateTime occurredAt
) {
    public static final String CURRENT_VERSION = "1.0";
    public static final String EVENT_TYPE = "FOOD_ORDER_STATUS_CHANGED";
}
