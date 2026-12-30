package com.restaurant.booking.order;

/**
 * Extension point invoked before cancelling a food order so downstream modules (payment)
 * can reject cancellations of paid orders without creating a circular dependency.
 */
public interface OrderCancellationHook {

    void validateOrderCancellation(Long orderId, String orderCode, boolean byAdmin);
}
