package com.restaurant.booking.order;

import com.restaurant.booking.auth.User;
import com.restaurant.booking.auth.UserRole;
import com.restaurant.booking.auth.internal.UserRepository;
import com.restaurant.booking.diningtable.DiningTable;
import com.restaurant.booking.diningtable.SeatingZone;
import com.restaurant.booking.diningtable.internal.DiningTableRepository;
import com.restaurant.booking.menu.MenuCategory;
import com.restaurant.booking.menu.MenuCategoryForm;
import com.restaurant.booking.menu.MenuItem;
import com.restaurant.booking.menu.MenuItemForm;
import com.restaurant.booking.menu.MenuService;
import com.restaurant.booking.menu.internal.MenuCategoryRepository;
import com.restaurant.booking.menu.internal.MenuItemRepository;
import com.restaurant.booking.messaging.OutboxStatus;
import com.restaurant.booking.messaging.internal.OutboxEventRepository;
import com.restaurant.booking.notification.internal.NotificationRepository;
import com.restaurant.booking.order.internal.FoodOrderRepository;
import com.restaurant.booking.payment.internal.PaymentRepository;
import com.restaurant.booking.reservation.CreateReservationRequest;
import com.restaurant.booking.reservation.Reservation;
import com.restaurant.booking.reservation.ReservationService;
import com.restaurant.booking.reservation.ReservationStatus;
import com.restaurant.booking.reservation.internal.ReservationRepository;
import com.restaurant.booking.restaurant.Restaurant;
import com.restaurant.booking.restaurant.RestaurantService;
import com.restaurant.booking.restaurant.internal.RestaurantRepository;
import com.restaurant.booking.shared.exception.BusinessRuleException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class MenuAndFoodOrderServiceTest {

    @Autowired
    private MenuService menuService;
    @Autowired
    private FoodOrderService foodOrderService;
    @Autowired
    private ReservationService reservationService;
    @Autowired
    private FoodOrderRepository foodOrderRepository;
    @Autowired
    private PaymentRepository paymentRepository;
    @Autowired
    private MenuItemRepository menuItemRepository;
    @Autowired
    private MenuCategoryRepository menuCategoryRepository;
    @Autowired
    private NotificationRepository notificationRepository;
    @Autowired
    private OutboxEventRepository outboxEventRepository;
    @Autowired
    private ReservationRepository reservationRepository;
    @Autowired
    private DiningTableRepository diningTableRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private RestaurantRepository restaurantRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private Clock clock;

    private User customerA;
    private User customerB;
    private Reservation reservationA;
    private MenuCategory category;
    private MenuItem dish1;
    private MenuItem dish2;
    private MenuItem unavailableDish;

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
        DiningTable table = diningTableRepository.save(new DiningTable(
                "M01", "Bàn Test 01", SeatingZone.MAIN_HALL, 4,
                "Bàn kiểm thử đặt món", SeatingZone.MAIN_HALL.getDefaultImageUrl(), restaurant));

        customerA = userRepository.save(new User(
                "Khách A", "a@example.com", passwordEncoder.encode("Secret@123"), "0000000001", UserRole.CUSTOMER));
        customerB = userRepository.save(new User(
                "Khách B", "b@example.com", passwordEncoder.encode("Secret@123"), "0000000002", UserRole.CUSTOMER));

        CreateReservationRequest rReq = new CreateReservationRequest();
        rReq.setDiningTableId(table.getId());
        rReq.setReservationDate(LocalDate.now(clock).plusDays(2));
        rReq.setStartTime(LocalTime.of(18, 0));
        rReq.setGuestCount(2);
        reservationA = reservationService.createReservation(customerA.getId(), rReq);
        outboxEventRepository.deleteAll();

        category = menuCategoryRepository.save(new MenuCategory("Khai vị", "Món khai vị", 1, true));
        dish1 = menuItemRepository.save(new MenuItem(
                category, "Gỏi cuốn tôm", "Tôm tươi cuốn rau", new BigDecimal("65000.00"),
                "/images/menu/goi-cuon-tom.jpg", true, true));
        dish2 = menuItemRepository.save(new MenuItem(
                category, "Bò nướng sốt tiêu", "Bò sốt tiêu đen", new BigDecimal("195000.00"),
                "/images/menu/bo-nuong-sot-tieu.jpg", true, true));
        unavailableDish = menuItemRepository.save(new MenuItem(
                category, "Món tạm hết", "Đang tạm ngưng", new BigDecimal("99000.00"),
                "/images/menu/sup-cua.jpg", false, false));
    }

    @Test
    void placeOrder_calculatesBigDecimalTotalsServerSideAndPreservesSnapshots() {
        Map<Long, Integer> items = new LinkedHashMap<>();
        items.put(dish1.getId(), 2); // 2 * 65,000 = 130,000
        items.put(dish2.getId(), 1); // 1 * 195,000 = 195,000 -> Total 325,000

        FoodOrder placed = foodOrderService.placeOrder(
                customerA.getId(), reservationA.getId(), items, "Ít cay", "idem-key-001");

        assertThat(placed.getOrderCode()).startsWith("ORD-");
        assertThat(placed.getStatus()).isEqualTo(FoodOrderStatus.PENDING);
        assertThat(placed.getTotalAmount()).isEqualByComparingTo(new BigDecimal("325000.00"));
        assertThat(placed.getItems()).hasSize(2);
        assertThat(outboxEventRepository.countByStatus(OutboxStatus.PENDING)).isEqualTo(1);

        // Changing menu item price later MUST NOT alter historical order snapshot
        MenuItemForm updateForm = MenuItemForm.fromEntity(dish1);
        updateForm.setPrice(new BigDecimal("99000.00"));
        updateForm.setName("Gỏi cuốn tôm mới");
        menuService.updateItem(dish1.getId(), updateForm);

        FoodOrder reloaded = foodOrderService.getOrderDetailForUser(placed.getId(), customerA.getId(), false);
        assertThat(reloaded.getTotalAmount()).isEqualByComparingTo(new BigDecimal("325000.00"));
        assertThat(reloaded.getItems().get(0).getItemNameSnapshot()).isEqualTo("Gỏi cuốn tôm");
        assertThat(reloaded.getItems().get(0).getUnitPriceSnapshot()).isEqualByComparingTo(new BigDecimal("65000.00"));
    }

    @Test
    void placeOrder_preventsDuplicateSubmissionWithSameIdempotencyKey() {
        Map<Long, Integer> items = Map.of(dish1.getId(), 1);

        FoodOrder first = foodOrderService.placeOrder(customerA.getId(), reservationA.getId(), items, null, "dup-key-1");
        FoodOrder second = foodOrderService.placeOrder(customerA.getId(), reservationA.getId(), items, null, "dup-key-1");

        assertThat(second.getId()).isEqualTo(first.getId());
        assertThat(foodOrderRepository.count()).isEqualTo(1);
    }

    @Test
    void placeOrder_rejectsUnavailableFoodInvalidQuantityAndUnauthorizedOwner() {
        assertThatThrownBy(() -> foodOrderService.placeOrder(
                customerA.getId(), reservationA.getId(), Map.of(unavailableDish.getId(), 1), null, "k1"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("tạm ngưng");

        assertThatThrownBy(() -> foodOrderService.placeOrder(
                customerA.getId(), reservationA.getId(), Map.of(dish1.getId(), 0), null, "k2"))
                .isInstanceOf(BusinessRuleException.class);

        assertThatThrownBy(() -> foodOrderService.placeOrder(
                customerA.getId(), reservationA.getId(), Map.of(dish1.getId(), 25), null, "k3"))
                .isInstanceOf(BusinessRuleException.class);

        assertThatThrownBy(() -> foodOrderService.placeOrder(
                customerB.getId(), reservationA.getId(), Map.of(dish1.getId(), 1), null, "k4"))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void foodOrderStatusTransitions_andReservationCancellationPolicy() {
        FoodOrder order = foodOrderService.placeOrder(
                customerA.getId(), reservationA.getId(), Map.of(dish1.getId(), 1), null, "state-1");

        // Invalid jump PENDING -> SERVED rejected
        assertThatThrownBy(() -> foodOrderService.updateStatusByAdmin(order.getId(), FoodOrderStatus.SERVED))
                .isInstanceOf(BusinessRuleException.class);

        // Valid chain PENDING -> CONFIRMED -> PREPARING
        foodOrderService.updateStatusByAdmin(order.getId(), FoodOrderStatus.CONFIRMED);
        foodOrderService.updateStatusByAdmin(order.getId(), FoodOrderStatus.PREPARING);

        // Customer cannot cancel reservation while linked order is PREPARING
        assertThatThrownBy(() -> reservationService.cancelReservationByCustomer(
                reservationA.getId(), customerA.getId(), "Hủy muộn"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("đang chế biến");

        // Complete transition PREPARING -> SERVED; cannot transition backwards
        FoodOrder served = foodOrderService.updateStatusByAdmin(order.getId(), FoodOrderStatus.SERVED);
        assertThat(served.getStatus()).isEqualTo(FoodOrderStatus.SERVED);
        assertThatThrownBy(() -> foodOrderService.updateStatusByAdmin(order.getId(), FoodOrderStatus.CANCELLED))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void cancellingReservation_atomicallyCancelsLinkedPendingFoodOrder() {
        FoodOrder pendingOrder = foodOrderService.placeOrder(
                customerA.getId(), reservationA.getId(), Map.of(dish1.getId(), 2), null, "cancel-link-1");

        Reservation cancelled = reservationService.cancelReservationByCustomer(
                reservationA.getId(), customerA.getId(), "Thay đổi lịch");
        assertThat(cancelled.getStatus()).isEqualTo(ReservationStatus.CANCELLED);

        FoodOrder updatedOrder = foodOrderRepository.findById(pendingOrder.getId()).orElseThrow();
        assertThat(updatedOrder.getStatus()).isEqualTo(FoodOrderStatus.CANCELLED);

        // Placing a new order on a cancelled reservation is rejected
        assertThatThrownBy(() -> foodOrderService.placeOrder(
                customerA.getId(), reservationA.getId(), Map.of(dish1.getId(), 1), null, "after-cancel"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("không thể đặt thêm món");
    }

    @Test
    void menuService_rejectsInvalidImagePathTraversalAndDuplicateCategory() {
        MenuCategoryForm dupCat = new MenuCategoryForm();
        dupCat.setName("Khai vị");
        dupCat.setDescription("Trùng tên");
        dupCat.setDisplayOrder(2);
        assertThatThrownBy(() -> menuService.createCategory(dupCat))
                .isInstanceOf(BusinessRuleException.class);

        MenuItemForm badPath = new MenuItemForm();
        badPath.setCategoryId(category.getId());
        badPath.setName("Món kiểm thử đường dẫn");
        badPath.setDescription("Mô tả");
        badPath.setPrice(new BigDecimal("50000.00"));
        badPath.setImagePath("/images/menu/../../etc/passwd");

        assertThatThrownBy(() -> menuService.createItem(badPath))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("thư mục ảnh nội bộ");
    }
}
