package com.restaurant.booking.diningtable;

import com.restaurant.booking.restaurant.Restaurant;
import com.restaurant.booking.restaurant.RestaurantService;
import com.restaurant.booking.shared.exception.BusinessRuleException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/**
 * Focused Spring Modulith @ApplicationModuleTest verifying the diningtable module
 * with only its direct module dependencies (shared + restaurant) and a mocked
 * TableReservationLookup SPI port instead of loading reservation/order/payment/admin.
 */
@ApplicationModuleTest(
        mode = ApplicationModuleTest.BootstrapMode.DIRECT_DEPENDENCIES,
        extraIncludes = "shared"
)
@ActiveProfiles("test")
@Transactional
class DiningTableModuleTest {

    @Autowired
    private RestaurantService restaurantService;

    @Autowired
    private DiningTableService diningTableService;

    @MockitoBean
    private TableReservationLookup tableReservationLookup;

    @Test
    void searchAvailableTables_excludesOccupiedTablesViaSpiPortAndBlocksDisableWhenBooked() {
        Restaurant restaurant = restaurantService.ensurePrimaryRestaurantSeeded();
        diningTableService.seedDemoTablesIfNeeded(restaurant);

        List<DiningTable> activeTables = diningTableService.getActiveTables();
        assertThat(activeTables).hasSizeGreaterThanOrEqualTo(2);

        DiningTable occupied = activeTables.get(0);
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        LocalTime slotStart = LocalTime.of(18, 0);

        when(tableReservationLookup.findBookedTableIdsForSlot(
                eq(tomorrow), eq(slotStart), eq(slotStart.plusMinutes(restaurant.getReservationDurationMinutes()))))
                .thenReturn(Set.of(occupied.getId()));
        when(tableReservationLookup.existsUpcomingActiveForTable(eq(occupied.getId()), any(LocalDate.class)))
                .thenReturn(true);

        List<TableAvailabilityView> available = diningTableService.searchAvailableTables(
                tomorrow, slotStart, 2, null);

        assertThat(available)
                .extracting(v -> v.table().getId())
                .doesNotContain(occupied.getId());

        assertThatThrownBy(() -> diningTableService.toggleTableActive(occupied.getId()))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("tạm ngưng");
    }
}
