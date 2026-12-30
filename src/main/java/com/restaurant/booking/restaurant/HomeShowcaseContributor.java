package com.restaurant.booking.restaurant;

import org.springframework.ui.Model;

/**
 * Extension point allowing downstream modules (diningtable, menu) to populate homepage
 * and about-page showcase sections without creating cycles back to restaurant.
 */
public interface HomeShowcaseContributor {

    void contributeHome(Model model);

    default void contributeAbout(Model model) {
        // Optional hook for /about view enrichment.
    }
}
