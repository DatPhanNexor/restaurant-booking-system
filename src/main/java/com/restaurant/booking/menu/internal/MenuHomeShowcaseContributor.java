package com.restaurant.booking.menu.internal;

import com.restaurant.booking.menu.MenuCategory;
import com.restaurant.booking.menu.MenuItem;
import com.restaurant.booking.menu.MenuService;
import com.restaurant.booking.restaurant.HomeShowcaseContributor;
import org.springframework.stereotype.Component;
import org.springframework.ui.Model;

import java.util.List;

@Component
public class MenuHomeShowcaseContributor implements HomeShowcaseContributor {

    private final MenuService menuService;

    public MenuHomeShowcaseContributor(MenuService menuService) {
        this.menuService = menuService;
    }

    @Override
    public void contributeHome(Model model) {
        List<MenuCategory> categories = menuService.getActiveCategories();
        List<MenuItem> featuredMenu = menuService.getFeaturedItems();
        List<MenuItem> popularDishes = menuService.searchPublicMenu(null, null).stream()
                .filter(MenuItem::isOrderable)
                .filter(item -> !item.isFeatured())
                .limit(4)
                .toList();

        model.addAttribute("menuCategories", categories);
        model.addAttribute("featuredDishes", featuredMenu.stream().limit(6).toList());
        model.addAttribute("popularDishes", popularDishes);
    }

    @Override
    public void contributeAbout(Model model) {
        model.addAttribute("menuCategoryCount", menuService.getActiveCategories().size());
    }
}
