package com.restaurant.booking.shared.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;

/**
 * Extension point allowing business modules to populate shared layout model attributes
 * (such as restaurant profile, cart count, unread notifications) without introducing
 * dependencies from the shared module back into business modules.
 */
public interface GlobalModelContributor {

    void contribute(Model model, HttpServletRequest request, Authentication authentication);

    default void contributeErrorDefaults(Model model) {
        // Optional hook for error rendering fallback attributes.
    }
}
