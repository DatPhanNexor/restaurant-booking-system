package com.restaurant.booking.order;

import java.util.Locale;
import java.util.Set;

public enum FoodOrderStatus {
    PENDING("Chờ xác nhận", "Pending", "badge-pending"),
    CONFIRMED("Đã xác nhận", "Confirmed", "badge-confirmed"),
    PREPARING("Đang chế biến", "Preparing", "badge-preparing"),
    SERVED("Đã phục vụ", "Served", "badge-completed"),
    CANCELLED("Đã hủy", "Cancelled", "badge-cancelled");

    public static final Set<FoodOrderStatus> CANCELLABLE_WITH_RESERVATION = Set.of(PENDING, CONFIRMED);
    public static final Set<FoodOrderStatus> BLOCKS_CUSTOMER_RESERVATION_CANCEL = Set.of(PREPARING, SERVED);

    private final String displayName;
    private final String displayNameEn;
    private final String badgeClass;

    FoodOrderStatus(String displayName, String displayNameEn, String badgeClass) {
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

    public boolean canTransitionTo(FoodOrderStatus target) {
        if (target == null || target == this) {
            return false;
        }
        return switch (this) {
            case PENDING -> target == CONFIRMED || target == CANCELLED;
            case CONFIRMED -> target == PREPARING || target == CANCELLED;
            case PREPARING -> target == SERVED;
            case SERVED, CANCELLED -> false;
        };
    }

    public boolean isCancellableByCustomer() {
        return this == PENDING;
    }
}
