package com.restaurant.booking.admin.internal;

import com.restaurant.booking.auth.AuthService;
import com.restaurant.booking.auth.User;
import com.restaurant.booking.auth.UserRole;
import com.restaurant.booking.diningtable.DiningTableService;
import com.restaurant.booking.menu.MenuService;
import com.restaurant.booking.notification.NotificationService;
import com.restaurant.booking.reservation.Reservation;
import com.restaurant.booking.reservation.ReservationService;
import com.restaurant.booking.restaurant.Restaurant;
import com.restaurant.booking.restaurant.RestaurantService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Idempotent demo data orchestrator delegating cleanly to each module's public service API.
 * Preserves existing user IDs, reservation history, and orders across restarts without duplicating data.
 */
@Component
public class DemoDataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataInitializer.class);

    private final RestaurantService restaurantService;
    private final DiningTableService diningTableService;
    private final AuthService authService;
    private final ReservationService reservationService;
    private final NotificationService notificationService;
    private final MenuService menuService;
    private final boolean seedEnabled;

    public DemoDataInitializer(
            RestaurantService restaurantService,
            DiningTableService diningTableService,
            AuthService authService,
            ReservationService reservationService,
            NotificationService notificationService,
            MenuService menuService,
            @Value("${app.demo-seed.enabled:true}") boolean seedEnabled) {
        this.restaurantService = restaurantService;
        this.diningTableService = diningTableService;
        this.authService = authService;
        this.reservationService = reservationService;
        this.notificationService = notificationService;
        this.menuService = menuService;
        this.seedEnabled = seedEnabled;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!seedEnabled) {
            return;
        }

        // 1. Restaurant profile (create or migrate safely in-place)
        Restaurant restaurant = restaurantService.ensurePrimaryRestaurantSeeded();

        // 2. Dining tables across 4 seating zones
        diningTableService.seedDemoTablesIfNeeded(restaurant);

        // 3. Demo accounts (safe in-place migration + idempotent ensure with clean generic names)
        authService.migrateLegacyDemoUsersIfNeeded();
        User admin = authService.ensureDemoUser(
                "Quản trị viên", "admin@example.com", "Admin@123", "0000000000", UserRole.ADMIN);
        User customer = authService.ensureDemoUser(
                "Khách hàng 01", "customer@example.com", "Customer@123", "0000000001", UserRole.CUSTOMER);
        User secondCustomer = authService.ensureDemoUser(
                "Khách hàng 02", "customer2@example.com", "Customer@123", "0000000002", UserRole.CUSTOMER);

        // 4. Safe in-place migration of legacy reservation codes & notifications
        reservationService.migrateLegacyReservationCodesIfNeeded();
        notificationService.migrateLegacyNotificationTextIfNeeded();

        // 5. Sample reservations + welcome notification when empty
        Optional<Reservation> sampleConfirmed = reservationService.seedDemoReservationsIfEmpty(customer, secondCustomer);
        sampleConfirmed.ifPresent(confirmed -> {
            notificationService.seedWelcomeNotificationIfMissing(
                    customer, confirmed.getId(), confirmed.getReservationCode(), confirmed.getDiningTable().getName());
            log.info("Seeded demo accounts ({}, {}) and 3 sample reservations.",
                    admin.getEmail(), customer.getEmail());
        });

        // 6. Idempotent seeding of 6 categories and 30 Vietnamese/English menu items
        menuService.seedDemoMenuCatalogIdempotently();
    }
}
