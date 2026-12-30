package com.restaurant.booking.payment;

import java.util.Locale;

public enum PaymentMethod {
    PAY_AT_RESTAURANT("Thanh toán tại nhà hàng", "Pay at restaurant", "payment.method.pay_at_restaurant"),
    VNPAY_SANDBOX("VNPay QR — Sandbox", "VNPay QR — Sandbox", "payment.method.vnpay_sandbox");

    private final String displayNameVi;
    private final String displayNameEn;
    private final String messageKey;

    PaymentMethod(String displayNameVi, String displayNameEn, String messageKey) {
        this.displayNameVi = displayNameVi;
        this.displayNameEn = displayNameEn;
        this.messageKey = messageKey;
    }

    public String getDisplayName() {
        return displayNameVi;
    }

    public String getDisplayName(Locale locale) {
        if (locale != null && "en".equalsIgnoreCase(locale.getLanguage())) {
            return displayNameEn;
        }
        return displayNameVi;
    }

    public String getMessageKey() {
        return messageKey;
    }
}
