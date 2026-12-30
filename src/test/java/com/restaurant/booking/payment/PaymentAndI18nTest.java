package com.restaurant.booking.payment;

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
import com.restaurant.booking.notification.NotificationService;
import com.restaurant.booking.notification.internal.NotificationRepository;
import com.restaurant.booking.order.FoodOrder;
import com.restaurant.booking.order.FoodOrderService;
import com.restaurant.booking.order.FoodOrderStatus;
import com.restaurant.booking.order.internal.FoodOrderRepository;
import com.restaurant.booking.payment.dto.VnpayCheckoutResult;
import com.restaurant.booking.payment.dto.VnpayIpnResponse;
import com.restaurant.booking.payment.dto.VnpayReturnView;
import com.restaurant.booking.payment.internal.PaymentRepository;
import com.restaurant.booking.reservation.CreateReservationRequest;
import com.restaurant.booking.reservation.Reservation;
import com.restaurant.booking.reservation.ReservationService;
import com.restaurant.booking.reservation.internal.ReservationRepository;
import com.restaurant.booking.restaurant.Restaurant;
import com.restaurant.booking.restaurant.RestaurantService;
import com.restaurant.booking.restaurant.internal.RestaurantRepository;
import com.restaurant.booking.shared.exception.BusinessRuleException;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PaymentAndI18nTest {

    private static final String TEST_TMN_CODE = "TESTTMN01";
    private static final String TEST_HASH_SECRET = "LOCAL_TEST_ONLY_HMAC_SECRET_KEY_2026_VNPAY";

    @Autowired private MockMvc mockMvc;
    @Autowired private PaymentService paymentService;
    @Autowired private PaymentRepository paymentRepository;
    @Autowired private VnpayProperties vnpayProperties;
    @Autowired private VnpayClient vnpayClient;
    @Autowired private FoodOrderService foodOrderService;
    @Autowired private FoodOrderRepository foodOrderRepository;
    @Autowired private ReservationService reservationService;
    @Autowired private ReservationRepository reservationRepository;
    @Autowired private NotificationService notificationService;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private OutboxEventRepository outboxEventRepository;
    @Autowired private MenuItemRepository menuItemRepository;
    @Autowired private MenuCategoryRepository menuCategoryRepository;
    @Autowired private DiningTableRepository diningTableRepository;
    @Autowired private RestaurantRepository restaurantRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private Clock clock;

    private User customer;
    private User otherCustomer;
    private User admin;
    private Reservation reservation;
    private FoodOrder foodOrder;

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

        // Configure synthetic local test fixtures (never real credentials)
        vnpayProperties.setEnabled(true);
        vnpayProperties.setTmnCode(TEST_TMN_CODE);
        vnpayProperties.setHashSecret(TEST_HASH_SECRET);
        vnpayProperties.setPaymentUrl("https://sandbox.vnpayment.vn/paymentv2/vpcpay.html");
        vnpayProperties.setReturnUrl("http://localhost:8080/payments/vnpay/return");

        Restaurant restaurant = restaurantRepository.save(RestaurantService.createDefaultProfile());
        DiningTable table = diningTableRepository.save(new DiningTable(
                "T10", "Bàn Test Thanh Toán", SeatingZone.MAIN_HALL, 4,
                "Bàn kiểm thử thanh toán.", SeatingZone.MAIN_HALL.getDefaultImageUrl(), restaurant));

        customer = userRepository.save(new User(
                "Khách Hàng Một", "pay-cust1@example.com", passwordEncoder.encode("Customer@123"),
                "0000000011", UserRole.CUSTOMER));
        otherCustomer = userRepository.save(new User(
                "Khách Hàng Hai", "pay-cust2@example.com", passwordEncoder.encode("Customer@123"),
                "0000000012", UserRole.CUSTOMER));
        admin = userRepository.save(new User(
                "Admin Test", "pay-admin@example.com", passwordEncoder.encode("Admin@123"),
                "0000000019", UserRole.ADMIN));

        MenuCategory cat = menuCategoryRepository.save(new MenuCategory(
                "Món chính", "Món chính ngon", 1, true));
        cat.setNameEn("Main Courses");
        cat.setDescriptionEn("Savory main dishes");
        menuCategoryRepository.save(cat);

        MenuItem dish = new MenuItem(
                cat, "Bò nướng sốt tiêu", "Thịt bò nướng sốt tiêu đen",
                new BigDecimal("195000.00"), "/images/menu/bo-nuong-sot-tieu.jpg", true, true);
        dish.setNameEn("Grilled Beef with Black Pepper Sauce");
        dish.setDescriptionEn("Tender seared beef with black pepper sauce.");
        dish = menuItemRepository.save(dish);

        CreateReservationRequest req = new CreateReservationRequest();
        req.setDiningTableId(table.getId());
        req.setReservationDate(LocalDate.now(clock).plusDays(3));
        req.setStartTime(LocalTime.of(18, 0));
        req.setGuestCount(2);
        reservation = reservationService.createReservation(customer.getId(), req);

        foodOrder = foodOrderService.placeOrder(
                customer.getId(), reservation.getId(), Map.of(dish.getId(), 2),
                "Ít cay", "idem-pay-" + UUID.randomUUID());
        outboxEventRepository.deleteAll(); // isolate payment outbox assertions
    }

    @Test
    void vnpayClientBuildsSignedUrlVerifiesSignatureAndRedactsSecret() {
        VnpayCheckoutResult checkout = paymentService.initiateVnpaySandbox(
                customer.getId(), foodOrder.getId(), "127.0.0.1", Locale.forLanguageTag("vi"));

        assertThat(checkout.payment().getAmount()).isEqualByComparingTo("390000.00");
        assertThat(checkout.payment().getStatus()).isEqualTo(PaymentStatus.PENDING);
        assertThat(checkout.redirectUrl())
                .startsWith("https://sandbox.vnpayment.vn/paymentv2/vpcpay.html?")
                .contains("vnp_TmnCode=" + TEST_TMN_CODE)
                .contains("vnp_Amount=39000000")
                .contains("vnp_BankCode=VNPAYQR")
                .contains("vnp_CurrCode=VND")
                .contains("vnp_TxnRef=" + checkout.payment().getTransactionReference())
                .contains("vnp_SecureHash=");
        assertThat(vnpayProperties.toString()).doesNotContain(TEST_HASH_SECRET);
        assertThat(vnpayProperties.toString()).contains("<REDACTED>");

        Map<String, String> signed = signedIpnParams(checkout.payment(), "00", "00", "39000000");
        assertThat(vnpayClient.verifySignature(signed)).isTrue();

        Map<String, String> tampered = new LinkedHashMap<>(signed);
        tampered.put("vnp_Amount", "100000");
        assertThat(vnpayClient.verifySignature(tampered)).isFalse();
    }

    @Test
    void vnpayIpnVerifiesSignatureAmountIdempotencyAndNeverDowngradesPaid() {
        VnpayCheckoutResult checkout = paymentService.initiateVnpaySandbox(
                customer.getId(), foodOrder.getId(), "127.0.0.1", Locale.ENGLISH);
        Payment pending = checkout.payment();

        // 1. Browser return URL MUST NOT mark payment PAID
        Map<String, String> returnParams = signedIpnParams(pending, "00", "00", "39000000");
        VnpayReturnView returnView = paymentService.handleVnpayReturn(returnParams);
        assertThat(returnView.signatureValid()).isTrue();
        assertThat(returnView.statusHintKey()).isEqualTo("payment.return.awaiting_ipn");
        assertThat(paymentRepository.findById(pending.getId()).orElseThrow().getStatus())
                .isEqualTo(PaymentStatus.PENDING);

        // 2. Invalid signature IPN rejected with RspCode 97
        Map<String, String> badSig = new LinkedHashMap<>(returnParams);
        badSig.put("vnp_SecureHash", "deadbeef0000");
        assertThat(paymentService.processVnpayIpn(badSig).rspCode()).isEqualTo("97");

        // 3. Mismatched amount IPN rejected with RspCode 04
        Map<String, String> wrongAmount = signedIpnParams(pending, "00", "00", "1000000");
        assertThat(paymentService.processVnpayIpn(wrongAmount).rspCode()).isEqualTo("04");

        // 4. Unknown reference rejected with RspCode 01
        Map<String, String> unknownRef = new LinkedHashMap<>(returnParams);
        unknownRef.put("vnp_TxnRef", "PAY-DOES-NOT-EXIST");
        unknownRef.remove("vnp_SecureHash");
        unknownRef.put("vnp_SecureHash", vnpayClient.signParameters(unknownRef));
        assertThat(paymentService.processVnpayIpn(unknownRef).rspCode()).isEqualTo("01");

        // 5. Valid server-side IPN transitions PENDING -> PAID and stages PaymentConfirmedEvent
        VnpayIpnResponse ok = paymentService.processVnpayIpn(returnParams);
        assertThat(ok.rspCode()).isEqualTo("00");
        Payment paid = paymentRepository.findById(pending.getId()).orElseThrow();
        assertThat(paid.getStatus()).isEqualTo(PaymentStatus.PAID);
        assertThat(paid.getPaidAt()).isNotNull();
        assertThat(outboxEventRepository.findAll())
                .hasSize(1)
                .allMatch(e -> PaymentConfirmedEvent.EVENT_TYPE.equals(e.getEventType()));

        // 6. Duplicate valid IPN returns 02 idempotently without duplicating outbox event
        assertThat(paymentService.processVnpayIpn(returnParams).rspCode()).isEqualTo("02");
        assertThat(outboxEventRepository.findAll()).hasSize(1);

        // 7. Stale failure IPN MUST NOT downgrade PAID
        Map<String, String> staleFail = signedIpnParams(pending, "24", "02", "39000000");
        assertThat(paymentService.processVnpayIpn(staleFail).rspCode()).isEqualTo("02");
        assertThat(paymentRepository.findById(pending.getId()).orElseThrow().getStatus())
                .isEqualTo(PaymentStatus.PAID);

        // 8. Paid order and its linked reservation CANNOT be cancelled without refund workflow
        assertThatThrownBy(() -> foodOrderService.cancelOrderByCustomer(foodOrder.getId(), customer.getId()))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> foodOrderService.updateStatusByAdmin(foodOrder.getId(), FoodOrderStatus.CANCELLED))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> reservationService.cancelReservationByCustomer(reservation.getId(), customer.getId(), "test"))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> reservationService.cancelReservationByAdmin(reservation.getId(), "test"))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void paymentConfirmedEventConsumerIsIdempotentAndOwnershipEnforced() {
        Payment payment = paymentService.initiatePayAtRestaurant(customer.getId(), foodOrder.getId());

        // Another customer cannot view or pay for someone else's order/payment
        assertThatThrownBy(() -> paymentService.getPaymentDetailForUser(payment.getId(), otherCustomer.getId(), false))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> paymentService.initiatePayAtRestaurant(otherCustomer.getId(), foodOrder.getId()))
                .isInstanceOf(AccessDeniedException.class);

        PaymentConfirmedEvent event = new PaymentConfirmedEvent(
                "evt-pay-dup-1", 1, payment.getId(), payment.getTransactionReference(),
                foodOrder.getId(), foodOrder.getOrderCode(), reservation.getId(), reservation.getReservationCode(),
                customer.getId(), payment.getAmount(), "VND", PaymentMethod.VNPAY_SANDBOX.name(),
                LocalDateTime.now(clock));

        assertThat(notificationService.createFromPaymentConfirmedEvent(event)).isTrue();
        assertThat(notificationService.createFromPaymentConfirmedEvent(event)).isFalse();
        assertThat(notificationRepository.findByUserIdOrderByCreatedAtDesc(customer.getId())).hasSize(1);
    }

    @Test
    void i18nLocaleSwitchOpenRedirectGuardAndPaymentEndpointsWork() throws Exception {
        // 1. Safe locale switching preserves local path + query & sets cookie
        mockMvc.perform(get("/locale").param("lang", "en").param("returnUrl", "/menu?q=beef"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", "/menu?q=beef"))
                .andExpect(cookie().value("RBS_LANG", "en"));

        // 2. Open redirect attempts are neutralized to "/"
        mockMvc.perform(get("/locale").param("lang", "en").param("returnUrl", "https://evil.example/phish"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", "/"));
        mockMvc.perform(get("/locale").param("lang", "en").param("returnUrl", "//evil.example/phish"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", "/"));

        // 3. English cookie translates menu page, dish names, and VND formatting
        mockMvc.perform(get("/menu").cookie(new Cookie("RBS_LANG", "en")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Explore the Dining Menu")))
                .andExpect(content().string(containsString("Grilled Beef with Black Pepper Sauce")))
                .andExpect(content().string(containsString("195,000 VND")));

        // 4. English validation error messages on registration form
        mockMvc.perform(post("/register")
                        .cookie(new Cookie("RBS_LANG", "en"))
                        .with(csrf())
                        .param("fullName", "")
                        .param("email", "not-an-email")
                        .param("phone", "123")
                        .param("password", "123")
                        .param("confirmPassword", ""))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Please enter a valid email address.")));

        // 5. VNPay IPN HTTP endpoint rejects invalid signature with RspCode=97
        mockMvc.perform(get("/payments/vnpay/ipn")
                        .param("vnp_TmnCode", TEST_TMN_CODE)
                        .param("vnp_TxnRef", "PAY-FAKE")
                        .param("vnp_Amount", "39000000")
                        .param("vnp_ResponseCode", "00")
                        .param("vnp_SecureHash", "invalid"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.RspCode").value("97"));

        // 6. RBAC: Customer cannot access /admin/payments (403); Admin can (200)
        mockMvc.perform(get("/admin/payments").with(user(customer.getEmail()).roles("CUSTOMER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/payments").with(user(admin.getEmail()).roles("ADMIN")))
                .andExpect(status().isOk());
    }

    @Test
    void vnpayIpnRejectsPaidTransitionForCancelledOrderAndSanitizesMalformedIp() {
        VnpayCheckoutResult checkout = paymentService.initiateVnpaySandbox(
                customer.getId(), foodOrder.getId(), "evil;header, 1.2.3.4", Locale.forLanguageTag("vi"));
        assertThat(checkout.redirectUrl()).contains("vnp_IpAddr=127.0.0.1");

        // Customer cancels the order before a late IPN arrives
        foodOrderService.cancelOrderByCustomer(foodOrder.getId(), customer.getId());
        outboxEventRepository.deleteAll();

        Map<String, String> lateSuccessIpn = signedIpnParams(checkout.payment(), "00", "00", "39000000");
        VnpayIpnResponse resp = paymentService.processVnpayIpn(lateSuccessIpn);
        assertThat(resp.rspCode()).isEqualTo("02");

        Payment reloaded = paymentRepository.findById(checkout.payment().getId()).orElseThrow();
        assertThat(reloaded.getStatus()).isEqualTo(PaymentStatus.FAILED);
        assertThat(reloaded.getResponseCode()).isEqualTo("ORDER_CANCELLED");
        assertThat(outboxEventRepository.findAll()).isEmpty();
    }

    private Map<String, String> signedIpnParams(Payment payment, String responseCode, String txnStatus, String vnpAmount) {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("vnp_TmnCode", TEST_TMN_CODE);
        params.put("vnp_Amount", vnpAmount);
        params.put("vnp_BankCode", "NCB");
        params.put("vnp_CurrCode", "VND");
        params.put("vnp_OrderInfo", "Payment for order " + payment.getFoodOrder().getOrderCode());
        params.put("vnp_PayDate", "20261229183000");
        params.put("vnp_ResponseCode", responseCode);
        params.put("vnp_TransactionNo", "14567890");
        params.put("vnp_TransactionStatus", txnStatus);
        params.put("vnp_TxnRef", payment.getTransactionReference());
        params.put("vnp_SecureHash", vnpayClient.signParameters(params));
        return params;
    }
}
