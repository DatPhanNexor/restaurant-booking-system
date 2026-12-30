package com.restaurant.booking.diningtable.internal;

import com.restaurant.booking.diningtable.DiningTable;
import com.restaurant.booking.diningtable.DiningTableService;
import com.restaurant.booking.diningtable.SeatingZone;
import com.restaurant.booking.diningtable.TableAvailabilityView;
import com.restaurant.booking.restaurant.Restaurant;
import com.restaurant.booking.restaurant.RestaurantService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Controller
public class DiningTableController {

    private final DiningTableService diningTableService;
    private final RestaurantService restaurantService;
    private final Clock clock;

    public DiningTableController(
            DiningTableService diningTableService,
            RestaurantService restaurantService,
            Clock clock) {
        this.diningTableService = diningTableService;
        this.restaurantService = restaurantService;
        this.clock = clock;
    }

    @GetMapping({"/tables", "/availability"})
    public String listTables(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) @DateTimeFormat(pattern = "HH:mm") LocalTime startTime,
            @RequestParam(required = false) Integer guestCount,
            @RequestParam(required = false) SeatingZone zone,
            Model model) {
        Restaurant restaurant = restaurantService.getPrimaryRestaurantOrDefault();
        LocalDate today = LocalDate.now(clock);
        boolean hasSearchFilter = (date != null || startTime != null || guestCount != null || zone != null);

        LocalDate effectiveDate = date != null ? date : today.plusDays(1);
        LocalTime effectiveTime = startTime != null ? startTime : LocalTime.of(18, 0);
        int effectiveGuests = (guestCount != null && guestCount > 0) ? guestCount : 2;

        List<TableAvailabilityView> tables = hasSearchFilter
                ? diningTableService.searchAvailableTables(date, startTime, guestCount, zone)
                : diningTableService.getActiveTables().stream()
                .map(table -> new TableAvailabilityView(table, true))
                .toList();

        model.addAttribute("tables", tables);
        model.addAttribute("zones", SeatingZone.values());
        model.addAttribute("timeSlots", restaurantService.getAvailableStartSlots(restaurant));
        model.addAttribute("selectedDate", effectiveDate);
        model.addAttribute("selectedTime", effectiveTime);
        model.addAttribute("selectedGuests", effectiveGuests);
        model.addAttribute("selectedZone", zone);
        model.addAttribute("hasSearchFilter", hasSearchFilter);
        model.addAttribute("minDate", today);
        model.addAttribute("maxDate", today.plusDays(restaurant.getMaxAdvanceDays()));
        return "tables/list";
    }

    @GetMapping("/tables/{id}")
    public String tableDetail(
            @PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) @DateTimeFormat(pattern = "HH:mm") LocalTime startTime,
            @RequestParam(required = false) Integer guestCount,
            Model model) {
        DiningTable table = diningTableService.getTableById(id);
        Restaurant restaurant = restaurantService.getPrimaryRestaurantOrDefault();
        LocalDate today = LocalDate.now(clock);

        model.addAttribute("table", table);
        model.addAttribute("timeSlots", restaurantService.getAvailableStartSlots(restaurant));
        model.addAttribute("defaultDate", date != null ? date : today.plusDays(1));
        model.addAttribute("defaultTime", startTime != null ? startTime : LocalTime.of(18, 0));
        model.addAttribute("defaultGuests",
                guestCount != null ? Math.min(guestCount, table.getCapacity()) : Math.min(2, table.getCapacity()));
        model.addAttribute("minDate", today);
        model.addAttribute("maxDate", today.plusDays(restaurant.getMaxAdvanceDays()));
        return "tables/detail";
    }
}
