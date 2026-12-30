package com.restaurant.booking.restaurant.internal;

import com.restaurant.booking.restaurant.RestaurantService;
import com.restaurant.booking.shared.web.GlobalModelContributor;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.ui.Model;

@Component
public class RestaurantGlobalModelContributor implements GlobalModelContributor {

    private final RestaurantService restaurantService;

    public RestaurantGlobalModelContributor(RestaurantService restaurantService) {
        this.restaurantService = restaurantService;
    }

    @Override
    public void contribute(Model model, HttpServletRequest request, Authentication authentication) {
        model.addAttribute("restaurant", restaurantService.getPrimaryRestaurantOrDefault());
    }

    @Override
    public void contributeErrorDefaults(Model model) {
        try {
            model.addAttribute("restaurant", restaurantService.getPrimaryRestaurantOrDefault());
        } catch (RuntimeException ignored) {
            model.addAttribute("restaurant", RestaurantService.createDefaultProfile());
        }
    }
}
