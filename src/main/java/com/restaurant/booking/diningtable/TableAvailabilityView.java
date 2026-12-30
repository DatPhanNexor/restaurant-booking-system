package com.restaurant.booking.diningtable;

public record TableAvailabilityView(
        DiningTable table,
        boolean available
) {
}
