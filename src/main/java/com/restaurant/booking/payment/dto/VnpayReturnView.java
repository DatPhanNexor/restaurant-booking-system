package com.restaurant.booking.payment.dto;

import com.restaurant.booking.payment.Payment;

public record VnpayReturnView(
        boolean signatureValid,
        Payment payment,
        String responseCode,
        String statusHintKey
) {
}
