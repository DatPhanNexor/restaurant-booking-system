package com.restaurant.booking.payment.dto;

import com.restaurant.booking.payment.Payment;

public record VnpayCheckoutResult(
        Payment payment,
        String redirectUrl
) {
}
