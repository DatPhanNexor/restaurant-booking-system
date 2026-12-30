package com.restaurant.booking.reservation;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Domain event published to RabbitMQ after a reservation is confirmed and committed.
 * Contains only required booking metadata and identifiers (no user PII or credentials).
 */
public record ReservationConfirmedEvent(
        String eventId,
        String eventVersion,
        Long reservationId,
        String reservationCode,
        Long userId,
        String tableCode,
        String tableName,
        String tableZone,
        LocalDate reservationDate,
        LocalTime startTime,
        LocalTime endTime,
        int guestCount,
        LocalDateTime occurredAt
) {
    public static final String CURRENT_VERSION = "1.0";
    public static final String EVENT_TYPE = "RESERVATION_CONFIRMED";
}
