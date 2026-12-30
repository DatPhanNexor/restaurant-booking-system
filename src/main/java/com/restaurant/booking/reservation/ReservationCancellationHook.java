package com.restaurant.booking.reservation;

/**
 * Extension point invoked inside the reservation cancellation transaction so downstream modules
 * (payment, order) can reject invalid cancellations or atomically cascade cancellation
 * without creating circular dependencies from reservation to order/payment.
 */
public interface ReservationCancellationHook {

    void validateCancellation(Long reservationId, boolean byAdmin);

    default void onCancellationApproved(Long reservationId, boolean byAdmin) {
        // Optional post-validation cascade hook executed inside the same transaction.
    }
}
