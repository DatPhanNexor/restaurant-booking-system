package com.restaurant.booking.payment.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Official VNPay IPN JSON response structure: {"RspCode":"00","Message":"Confirm Success"}.
 */
public record VnpayIpnResponse(
        @JsonProperty("RspCode") String rspCode,
        @JsonProperty("Message") String message
) {
    public static VnpayIpnResponse confirmSuccess() {
        return new VnpayIpnResponse("00", "Confirm Success");
    }

    public static VnpayIpnResponse orderNotFound() {
        return new VnpayIpnResponse("01", "Order not Found");
    }

    public static VnpayIpnResponse alreadyConfirmed() {
        return new VnpayIpnResponse("02", "Order already confirmed");
    }

    public static VnpayIpnResponse invalidAmount() {
        return new VnpayIpnResponse("04", "Invalid Amount");
    }

    public static VnpayIpnResponse invalidSignature() {
        return new VnpayIpnResponse("97", "Invalid Signature");
    }

    public static VnpayIpnResponse unknownError() {
        return new VnpayIpnResponse("99", "Unknown error");
    }
}
