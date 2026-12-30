package com.restaurant.booking.security;

import com.restaurant.booking.auth.CustomUserDetails;
import com.restaurant.booking.auth.User;
import com.restaurant.booking.auth.UserRole;
import com.restaurant.booking.auth.internal.UserRepository;
import com.restaurant.booking.diningtable.DiningTable;
import com.restaurant.booking.diningtable.SeatingZone;
import com.restaurant.booking.diningtable.internal.DiningTableRepository;
import com.restaurant.booking.menu.MenuCategory;
import com.restaurant.booking.menu.MenuItem;
import com.restaurant.booking.menu.internal.MenuCategoryRepository;
import com.restaurant.booking.menu.internal.MenuItemRepository;
import com.restaurant.booking.messaging.internal.OutboxEventRepository;
import com.restaurant.booking.notification.internal.NotificationRepository;
import com.restaurant.booking.order.FoodOrder;
import com.restaurant.booking.order.FoodOrderService;
import com.restaurant.booking.order.internal.FoodOrderRepository;
import com.restaurant.booking.payment.internal.PaymentRepository;
import com.restaurant.booking.reservation.Reservation;
import com.restaurant.booking.reservation.ReservationStatus;
import com.restaurant.booking.reservation.internal.ReservationRepository;
import com.restaurant.booking.restaurant.Restaurant;
import com.restaurant.booking.restaurant.RestaurantService;
import com.restaurant.booking.restaurant.internal.RestaurantRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WebSecurityAndControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RestaurantRepository restaurantRepository;
    @Autowired
    private DiningTableRepository diningTableRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private ReservationRepository reservationRepository;
    @Autowired
    private MenuCategoryRepository menuCategoryRepository;
    @Autowired
    private MenuItemRepository menuItemRepository;
    @Autowired
    private FoodOrderRepository foodOrderRepository;
    @Autowired
    private PaymentRepository paymentRepository;
    @Autowired
    private FoodOrderService foodOrderService;
    @Autowired
    private NotificationRepository notificationRepository;
    @Autowired
    private OutboxEventRepository outboxEventRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private Clock clock;

    private DiningTable table;
    private MenuItem dish;
    private User customer1;
    private User customer2;
    private User admin;
    private Reservation customer1Reservation;
    private FoodOrder customer1Order;

    @BeforeEach
    void setUp() {
        paymentRepository.deleteAll();
        foodOrderRepository.deleteAll();
        notificationRepository.deleteAll();
        outboxEventRepository.deleteAll();
        reservationRepository.deleteAll();
        menuItemRepository.deleteAll();
        menuCategoryRepository.deleteAll();
        diningTableRepository.deleteAll();
        userRepository.deleteAll();
        restaurantRepository.deleteAll();

        Restaurant restaurant = restaurantRepository.save(RestaurantService.createDefaultProfile());
        table = diningTableRepository.save(new DiningTable(
                "S01", "Bàn Security Test", SeatingZone.MAIN_HALL, 4,
                "Bàn kiểm thử phân quyền", SeatingZone.MAIN_HALL.getDefaultImageUrl(), restaurant));

        MenuCategory cat = menuCategoryRepository.save(new MenuCategory("Khai vị", "Khai vị", 1, true));
        dish = menuItemRepository.save(new MenuItem(
                cat, "Gỏi cuốn tôm", "Mô tả món", new BigDecimal("65000.00"),
                "/images/menu/goi-cuon-tom.jpg", true, true));

        customer1 = userRepository.save(new User(
                "Khách Một", "c1@example.com", passwordEncoder.encode("Pass@123"), "0000000001", UserRole.CUSTOMER));
        customer2 = userRepository.save(new User(
                "Khách Hai", "c2@example.com", passwordEncoder.encode("Pass@123"), "0000000002", UserRole.CUSTOMER));
        admin = userRepository.save(new User(
                "Quản Trị", "admin@example.com", passwordEncoder.encode("Admin@123"), "0000000000", UserRole.ADMIN));

        customer1Reservation = reservationRepository.save(new Reservation(
                "RSV-SEC-001", customer1, table, LocalDate.now(clock).plusDays(2),
                LocalTime.of(18, 0), LocalTime.of(19, 30), 2, ReservationStatus.CONFIRMED, null));
        customer1Order = foodOrderService.placeOrder(
                customer1.getId(), customer1Reservation.getId(), Map.of(dish.getId(), 2), null, "sec-ord-1");
    }

    @Test
    void publicEndpoints_accessibleWithoutLogin() throws Exception {
        mockMvc.perform(get("/")).andExpect(status().isOk());
        mockMvc.perform(get("/menu")).andExpect(status().isOk());
        mockMvc.perform(get("/menu/" + dish.getId())).andExpect(status().isOk());
        mockMvc.perform(get("/cart")).andExpect(status().isOk());
        mockMvc.perform(get("/tables")).andExpect(status().isOk());
        mockMvc.perform(get("/about")).andExpect(status().isOk());
        mockMvc.perform(get("/login")).andExpect(status().isOk());
        mockMvc.perform(get("/register")).andExpect(status().isOk());
        mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    @Test
    void protectedEndpoints_redirectAnonymousToLogin() throws Exception {
        mockMvc.perform(get("/reservations/history"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
        mockMvc.perform(get("/orders/history"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
        mockMvc.perform(get("/admin"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void customer_cannotAccessAdminOrOtherCustomerReservationOrOrder() throws Exception {
        CustomUserDetails c2Details = new CustomUserDetails(customer2);

        mockMvc.perform(get("/admin").with(user(c2Details))).andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/reservations").with(user(c2Details))).andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/menu").with(user(c2Details))).andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/orders").with(user(c2Details))).andExpect(status().isForbidden());

        mockMvc.perform(get("/reservations/" + customer1Reservation.getId()).with(user(c2Details)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/reservations/" + customer1Reservation.getId() + "/cancel")
                        .with(user(c2Details)).with(csrf()))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/orders/" + customer1Order.getId()).with(user(c2Details)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/orders/" + customer1Order.getId() + "/cancel")
                        .with(user(c2Details)).with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    void customer_canViewOwnReservationAndOrder_andRequiresCsrfOnPost() throws Exception {
        CustomUserDetails c1Details = new CustomUserDetails(customer1);

        mockMvc.perform(get("/reservations/" + customer1Reservation.getId()).with(user(c1Details)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/orders/" + customer1Order.getId()).with(user(c1Details)))
                .andExpect(status().isOk());

        // Missing CSRF on state-changing POST is blocked
        mockMvc.perform(post("/reservations")
                        .with(user(c1Details))
                        .param("diningTableId", String.valueOf(table.getId()))
                        .param("reservationDate", LocalDate.now(clock).plusDays(3).toString())
                        .param("startTime", "18:00")
                        .param("guestCount", "2"))
                .andExpect(status().isForbidden());

        // Valid CSRF POST succeeds and redirects
        mockMvc.perform(post("/reservations")
                        .with(user(c1Details))
                        .with(csrf())
                        .param("diningTableId", String.valueOf(table.getId()))
                        .param("reservationDate", LocalDate.now(clock).plusDays(3).toString())
                        .param("startTime", "18:00")
                        .param("guestCount", "2"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    void admin_canAccessAllAdminPagesAndUpdateOrderStatus() throws Exception {
        CustomUserDetails adminDetails = new CustomUserDetails(admin);

        mockMvc.perform(get("/admin").with(user(adminDetails))).andExpect(status().isOk());
        mockMvc.perform(get("/admin/reservations").with(user(adminDetails))).andExpect(status().isOk());
        mockMvc.perform(get("/admin/tables").with(user(adminDetails))).andExpect(status().isOk());
        mockMvc.perform(get("/admin/menu").with(user(adminDetails))).andExpect(status().isOk());
        mockMvc.perform(get("/admin/orders").with(user(adminDetails))).andExpect(status().isOk());

        mockMvc.perform(post("/admin/orders/" + customer1Order.getId() + "/status")
                        .with(user(adminDetails))
                        .with(csrf())
                        .param("targetStatus", "CONFIRMED"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/orders"));
    }

    @Test
    void loginPage_hasCleanEmptyInputsWithoutDemoPlaceholder_andIncludesSecurityHeaders() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(header().string("Referrer-Policy", "strict-origin-when-cross-origin"))
                .andExpect(header().string("Permissions-Policy", "camera=(), microphone=(), geolocation=()"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(content().string(not(containsString("placeholder=\"customer@example.com\""))))
                .andExpect(content().string(not(containsString("value=\"customer@example.com\""))))
                .andExpect(content().string(containsString("autocomplete=\"email\"")))
                .andExpect(content().string(containsString("autocomplete=\"current-password\"")));
    }

    @Test
    void registration_rejectsDuplicateEmailWithClean400() throws Exception {
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("fullName", "Khách hàng trùng")
                        .param("email", "C1@example.com")
                        .param("phone", "0000000099")
                        .param("password", "StrongPass@1")
                        .param("confirmPassword", "StrongPass@1"))
                .andExpect(status().isBadRequest());
    }
}
