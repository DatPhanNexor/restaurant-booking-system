package com.restaurant.booking.payment;

import java.util.Locale;

public enum PaymentStatus {
    PENDING("Chờ thanh toán", "Pending", "badge-pending", "payment.status.pending"),
    PAID("Đã thanh toán", "Paid", "badge-confirmed", "payment.status.paid"),
    FAILED("Thất bại", "Failed", "badge-cancelled", "payment.status.failed"),
    CANCELLED("Đã hủy", "Cancelled", "badge-cancelled", "payment.status.cancelled"),
    EXPIRED("Hết hạn", "Expired", "badge-inactive", "payment.status.expired");

    private final String displayNameVi;
    private final String displayNameEn;
    private final String badgeClass;
    private final String messageKey;

    PaymentStatus(String displayNameVi, String displayNameEn, String badgeClass, String messageKey) {
        this.displayNameVi = displayNameVi;
        this.displayNameEn = displayNameEn;
        this.badgeClass = badgeClass;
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

    public String getBadgeClass() {
        return badgeClass;
    }

    public String getMessageKey() {
        return messageKey;
    }

    /**
     * Only PENDING payments may transition to a terminal state.
     * A PAID payment is strictly terminal and can never be downgraded by duplicate or stale callbacks.
     */
    public boolean canTransitionTo(PaymentStatus target) {
        if (target == null || target == this) {
            return false;
        }
        return this == PENDING && (target == PAID || target == FAILED || target == CANCELLED || target == EXPIRED);
    }
}
