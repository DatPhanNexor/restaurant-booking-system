package com.restaurant.booking.payment;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Domain event emitted strictly after a server-side verified payment confirmation
 * commits to MySQL (e.g., via verified VNPay IPN callback).
 */
public record PaymentConfirmedEvent(
        String eventId,
        int eventVersion,
        Long paymentId,
        String transactionReference,
        Long orderId,
        String orderCode,
        Long reservationId,
        String reservationCode,
        Long userId,
        BigDecimal amount,
        String currency,
        String paymentMethod,
        LocalDateTime paidAt
) {
    public static final String EVENT_TYPE = "PAYMENT_CONFIRMED";
    public static final int CURRENT_VERSION = 1;
}
