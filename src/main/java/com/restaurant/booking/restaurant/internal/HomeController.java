package com.restaurant.booking.restaurant.internal;

import com.restaurant.booking.restaurant.HomeShowcaseContributor;
import com.restaurant.booking.restaurant.Restaurant;
import com.restaurant.booking.restaurant.RestaurantService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Controller
public class HomeController {

    private final RestaurantService restaurantService;
    private final List<HomeShowcaseContributor> showcaseContributors;
    private final Clock clock;

    public HomeController(
            RestaurantService restaurantService,
            List<HomeShowcaseContributor> showcaseContributors,
            Clock clock) {
        this.restaurantService = restaurantService;
        this.showcaseContributors = showcaseContributors;
        this.clock = clock;
    }

    @GetMapping("/")
    public String home(Model model) {
        Restaurant restaurant = restaurantService.getPrimaryRestaurantOrDefault();
        LocalDate today = LocalDate.now(clock);

        model.addAttribute("featuredTables", List.of());
        model.addAttribute("totalActiveTables", 0);
        model.addAttribute("zones", List.of());
        model.addAttribute("menuCategories", List.of());
        model.addAttribute("featuredDishes", List.of());
        model.addAttribute("popularDishes", List.of());

        for (HomeShowcaseContributor contributor : showcaseContributors) {
            contributor.contributeHome(model);
        }

        model.addAttribute("timeSlots", restaurantService.getAvailableStartSlots(restaurant));
        model.addAttribute("defaultDate", today.plusDays(1));
        model.addAttribute("minDate", today);
        model.addAttribute("maxDate", today.plusDays(restaurant.getMaxAdvanceDays()));
        model.addAttribute("defaultTime", LocalTime.of(18, 0));
        return "index";
    }

    @GetMapping("/about")
    public String about(Model model) {
        model.addAttribute("zones", List.of());
        model.addAttribute("menuCategoryCount", 0);
        for (HomeShowcaseContributor contributor : showcaseContributors) {
            contributor.contributeAbout(model);
        }
        return "about";
    }
}
