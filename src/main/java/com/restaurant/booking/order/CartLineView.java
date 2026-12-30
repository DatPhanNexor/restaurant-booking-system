package com.restaurant.booking.order;

import com.restaurant.booking.menu.MenuItem;

import java.math.BigDecimal;

public record CartLineView(
        MenuItem item,
        int quantity,
        BigDecimal lineTotal
) {
}
