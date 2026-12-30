package com.restaurant.booking.auth;

import org.springframework.ui.Model;

/**
 * Extension point allowing downstream modules (e.g., reservation) to enrich the customer profile view
 * without creating circular dependencies from auth to reservation.
 */
public interface ProfileStatsContributor {

    void contributeProfileStats(Long userId, Model model);
}
