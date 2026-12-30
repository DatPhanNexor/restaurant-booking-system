package com.restaurant.booking.menu.internal;

import com.restaurant.booking.menu.MenuCategory;
import com.restaurant.booking.menu.MenuItem;
import com.restaurant.booking.menu.MenuService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller
@RequestMapping("/menu")
public class MenuController {

    private final MenuService menuService;

    public MenuController(MenuService menuService) {
        this.menuService = menuService;
    }

    @GetMapping
    public String listMenu(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String q,
            Model model) {
        List<MenuCategory> categories = menuService.getActiveCategories();
        List<MenuItem> items = menuService.searchPublicMenu(categoryId, q);

        model.addAttribute("categories", categories);
        model.addAttribute("items", items);
        model.addAttribute("selectedCategoryId", categoryId);
        model.addAttribute("keyword", q != null ? q.trim() : "");
        model.addAttribute("hasFilter", categoryId != null || (q != null && !q.isBlank()));
        return "menu/list";
    }

    @GetMapping("/{id}")
    public String itemDetail(@PathVariable Long id, Model model) {
        MenuItem item = menuService.getItemDetail(id);
        List<MenuItem> relatedItems = menuService.searchPublicMenu(item.getCategory().getId(), null).stream()
                .filter(other -> !other.getId().equals(item.getId()) && other.isOrderable())
                .limit(3)
                .toList();

        model.addAttribute("item", item);
        model.addAttribute("relatedItems", relatedItems);
        return "menu/detail";
    }
}
