package com.restaurant.booking.reservation;

import com.restaurant.booking.auth.User;
import com.restaurant.booking.auth.UserRole;
import com.restaurant.booking.auth.internal.UserRepository;
import com.restaurant.booking.diningtable.DiningTable;
import com.restaurant.booking.diningtable.SeatingZone;
import com.restaurant.booking.diningtable.internal.DiningTableRepository;
import com.restaurant.booking.messaging.OutboxStatus;
import com.restaurant.booking.messaging.internal.OutboxEventRepository;
import com.restaurant.booking.notification.internal.NotificationRepository;
import com.restaurant.booking.order.internal.FoodOrderRepository;
import com.restaurant.booking.payment.internal.PaymentRepository;
import com.restaurant.booking.reservation.internal.ReservationRepository;
import com.restaurant.booking.restaurant.Restaurant;
import com.restaurant.booking.restaurant.RestaurantService;
import com.restaurant.booking.restaurant.internal.RestaurantRepository;
import com.restaurant.booking.shared.exception.BusinessRuleException;
import com.restaurant.booking.shared.exception.ReservationConflictException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class ReservationServiceTest {

    @Autowired
    private ReservationService reservationService;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private DiningTableRepository diningTableRepository;

    @Autowired
    private RestaurantRepository restaurantRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private FoodOrderRepository foodOrderRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private Clock clock;

    private Restaurant restaurant;
    private DiningTable activeTable;
    private DiningTable inactiveTable;
    private User customerA;
    private User customerB;
    private LocalDate tomorrow;

    @BeforeEach
    void setUp() {
        paymentRepository.deleteAll();
        foodOrderRepository.deleteAll();
        notificationRepository.deleteAll();
        outboxEventRepository.deleteAll();
        reservationRepository.deleteAll();
        diningTableRepository.deleteAll();
        userRepository.deleteAll();
        restaurantRepository.deleteAll();

        restaurant = restaurantRepository.save(RestaurantService.createDefaultProfile());
        activeTable = diningTableRepository.save(new DiningTable(
                "T01", "Bàn Test 01", SeatingZone.WINDOW_VIEW, 4,
                "Bàn cửa sổ thử nghiệm", SeatingZone.WINDOW_VIEW.getDefaultImageUrl(), restaurant));
        DiningTable disabled = new DiningTable(
                "T02", "Bàn Tạm Ngưng", SeatingZone.MAIN_HALL, 4,
                "Bàn không hoạt động", SeatingZone.MAIN_HALL.getDefaultImageUrl(), restaurant);
        disabled.setActive(false);
        inactiveTable = diningTableRepository.save(disabled);

        customerA = userRepository.save(new User(
                "Khách Hàng A", "a@example.com", passwordEncoder.encode("Secret@123"), "0000000011", UserRole.CUSTOMER));
        customerB = userRepository.save(new User(
                "Khách Hàng B", "b@example.com", passwordEncoder.encode("Secret@123"), "0000000012", UserRole.CUSTOMER));

        tomorrow = LocalDate.now(clock).plusDays(1);
    }

    @Test
    void createReservation_validRequest_confirmsWithRsvPrefixAndStagesOutboxEvent() {
        CreateReservationRequest req = buildRequest(activeTable.getId(), tomorrow, LocalTime.of(18, 0), 3);

        Reservation created = reservationService.createReservation(customerA.getId(), req);

        assertThat(created.getId()).isNotNull();
        assertThat(created.getReservationCode()).startsWith("RSV-");
        assertThat(created.getStatus()).isEqualTo(ReservationStatus.CONFIRMED);
        assertThat(created.getStartTime()).isEqualTo(LocalTime.of(18, 0));
        assertThat(created.getEndTime()).isEqualTo(LocalTime.of(19, 30));
        assertThat(created.getUser().getId()).isEqualTo(customerA.getId());
        assertThat(outboxEventRepository.countByStatus(OutboxStatus.PENDING)).isEqualTo(1);
    }

    @Test
    void createReservation_rejectsPastTime() {
        LocalDate yesterday = LocalDate.now(clock).minusDays(1);
        CreateReservationRequest req = buildRequest(activeTable.getId(), yesterday, LocalTime.of(18, 0), 2);

        assertThatThrownBy(() -> reservationService.createReservation(customerA.getId(), req))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("quá khứ");
    }

    @Test
    void createReservation_rejectsOutsideBusinessHours() {
        CreateReservationRequest tooEarly = buildRequest(activeTable.getId(), tomorrow, LocalTime.of(9, 0), 2);
        CreateReservationRequest tooLate = buildRequest(activeTable.getId(), tomorrow, LocalTime.of(21, 0), 2);

        assertThatThrownBy(() -> reservationService.createReservation(customerA.getId(), tooEarly))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("khung phục vụ");

        assertThatThrownBy(() -> reservationService.createReservation(customerA.getId(), tooLate))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("khung phục vụ");
    }

    @Test
    void createReservation_rejectsInvalidGuestCountsAndDisabledTable() {
        CreateReservationRequest zeroGuests = buildRequest(activeTable.getId(), tomorrow, LocalTime.of(18, 0), 0);
        CreateReservationRequest overCapacity = buildRequest(activeTable.getId(), tomorrow, LocalTime.of(18, 0), 5);
        CreateReservationRequest disabledTableReq = buildRequest(inactiveTable.getId(), tomorrow, LocalTime.of(18, 0), 2);

        assertThatThrownBy(() -> reservationService.createReservation(customerA.getId(), zeroGuests))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> reservationService.createReservation(customerA.getId(), overCapacity))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("tối đa 4 khách");
        assertThatThrownBy(() -> reservationService.createReservation(customerA.getId(), disabledTableReq))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("tạm ngưng");
    }

    @Test
    void createReservation_rejectsOverlappingSlot_allowsAdjacentSlot() {
        reservationService.createReservation(
                customerA.getId(), buildRequest(activeTable.getId(), tomorrow, LocalTime.of(18, 0), 2));

        CreateReservationRequest overlapping = buildRequest(activeTable.getId(), tomorrow, LocalTime.of(18, 30), 2);
        assertThatThrownBy(() -> reservationService.createReservation(customerB.getId(), overlapping))
                .isInstanceOf(ReservationConflictException.class);

        CreateReservationRequest adjacent = buildRequest(activeTable.getId(), tomorrow, LocalTime.of(19, 30), 2);
        Reservation second = reservationService.createReservation(customerB.getId(), adjacent);
        assertThat(second.getStatus()).isEqualTo(ReservationStatus.CONFIRMED);
    }

    @Test
    void cancelReservation_enforcesOwnershipAndReleasesSlot() {
        Reservation created = reservationService.createReservation(
                customerA.getId(), buildRequest(activeTable.getId(), tomorrow, LocalTime.of(18, 0), 2));

        assertThatThrownBy(() -> reservationService.cancelReservationByCustomer(
                created.getId(), customerB.getId(), "Hủy hộ"))
                .isInstanceOf(AccessDeniedException.class);

        Reservation cancelled = reservationService.cancelReservationByCustomer(
                created.getId(), customerA.getId(), "Đổi kế hoạch");
        assertThat(cancelled.getStatus()).isEqualTo(ReservationStatus.CANCELLED);

        Reservation rebooked = reservationService.createReservation(
                customerB.getId(), buildRequest(activeTable.getId(), tomorrow, LocalTime.of(18, 0), 2));
        assertThat(rebooked.getStatus()).isEqualTo(ReservationStatus.CONFIRMED);
    }

    @Test
    void adminTransitions_enforceValidStateMachineAndEmitOutboxOnConfirm() {
        Reservation pending = reservationRepository.save(new Reservation(
                "RSV-PEND-TEST", customerA, activeTable, tomorrow,
                LocalTime.of(12, 0), LocalTime.of(13, 30), 2, ReservationStatus.PENDING, null));

        Reservation confirmed = reservationService.confirmReservationByAdmin(pending.getId());
        assertThat(confirmed.getStatus()).isEqualTo(ReservationStatus.CONFIRMED);
        assertThat(outboxEventRepository.countByStatus(OutboxStatus.PENDING)).isEqualTo(1);

        Reservation completed = reservationService.completeReservationByAdmin(confirmed.getId());
        assertThat(completed.getStatus()).isEqualTo(ReservationStatus.COMPLETED);

        assertThatThrownBy(() -> reservationService.cancelReservationByAdmin(completed.getId(), "Muộn"))
                .isInstanceOf(BusinessRuleException.class);
    }

    private CreateReservationRequest buildRequest(Long tableId, LocalDate date, LocalTime startTime, int guests) {
        CreateReservationRequest req = new CreateReservationRequest();
        req.setDiningTableId(tableId);
        req.setReservationDate(date);
        req.setStartTime(startTime);
        req.setGuestCount(guests);
        return req;
    }
}
