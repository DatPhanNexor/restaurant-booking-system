package com.restaurant.booking.admin;

public record AdminDashboardStats(
        long totalReservations,
        long todayReservations,
        long totalTables,
        long activeTables,
        long pendingReservations,
        long confirmedReservations,
        long completedReservations,
        long cancelledReservations,
        long totalMenuItems,
        long availableMenuItems,
        long pendingFoodOrders,
        long preparingFoodOrders,
        long servedFoodOrders,
        long pendingOutboxEvents,
        long paidPayments,
        long pendingPayments
) {
}
