package com.restaurant.booking.order;

import java.math.BigDecimal;
import java.util.List;

public record CartView(
        List<CartLineView> lines,
        int totalQuantity,
        BigDecimal totalAmount
) {
    public boolean isEmpty() {
        return lines.isEmpty();
    }
}
