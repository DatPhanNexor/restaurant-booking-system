package com.restaurant.booking.reservation;

import java.util.Locale;
import java.util.Set;

public enum ReservationStatus {
    PENDING("Chờ xác nhận", "Pending", "badge-pending"),
    CONFIRMED("Đã xác nhận", "Confirmed", "badge-confirmed"),
    CANCELLED("Đã hủy", "Cancelled", "badge-cancelled"),
    COMPLETED("Hoàn thành", "Completed", "badge-completed");

    public static final Set<ReservationStatus> ACTIVE_STATUSES = Set.of(PENDING, CONFIRMED);

    private final String displayName;
    private final String displayNameEn;
    private final String badgeClass;

    ReservationStatus(String displayName, String displayNameEn, String badgeClass) {
        this.displayName = displayName;
        this.displayNameEn = displayNameEn;
        this.badgeClass = badgeClass;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDisplayName(Locale locale) {
        return (locale != null && "en".equalsIgnoreCase(locale.getLanguage())) ? displayNameEn : displayName;
    }

    public String getBadgeClass() {
        return badgeClass;
    }

    public boolean isActive() {
        return ACTIVE_STATUSES.contains(this);
    }

    public boolean canTransitionTo(ReservationStatus target) {
        if (target == null || target == this) {
            return false;
        }
        return switch (this) {
            case PENDING -> target == CONFIRMED || target == CANCELLED;
            case CONFIRMED -> target == COMPLETED || target == CANCELLED;
            case CANCELLED, COMPLETED -> false;
        };
    }
}
