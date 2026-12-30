package com.restaurant.booking.diningtable.internal;

import com.restaurant.booking.diningtable.DiningTable;
import com.restaurant.booking.diningtable.DiningTableService;
import com.restaurant.booking.diningtable.SeatingZone;
import com.restaurant.booking.restaurant.HomeShowcaseContributor;
import org.springframework.stereotype.Component;
import org.springframework.ui.Model;

import java.util.List;

@Component
public class DiningTableHomeShowcaseContributor implements HomeShowcaseContributor {

    private final DiningTableService diningTableService;

    public DiningTableHomeShowcaseContributor(DiningTableService diningTableService) {
        this.diningTableService = diningTableService;
    }

    @Override
    public void contributeHome(Model model) {
        List<DiningTable> activeTables = diningTableService.getActiveTables();
        model.addAttribute("featuredTables", activeTables.stream().limit(4).toList());
        model.addAttribute("totalActiveTables", activeTables.size());
        model.addAttribute("zones", SeatingZone.values());
    }

    @Override
    public void contributeAbout(Model model) {
        model.addAttribute("zones", SeatingZone.values());
    }
}
