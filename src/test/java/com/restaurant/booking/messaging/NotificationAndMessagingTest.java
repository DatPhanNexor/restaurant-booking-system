package com.restaurant.booking.messaging;

import com.restaurant.booking.auth.User;
import com.restaurant.booking.auth.UserRole;
import com.restaurant.booking.auth.internal.UserRepository;
import com.restaurant.booking.messaging.internal.OutboxEventRepository;
import com.restaurant.booking.messaging.internal.OutboxRelayService;
import com.restaurant.booking.notification.Notification;
import com.restaurant.booking.notification.NotificationService;
import com.restaurant.booking.notification.NotificationStatus;
import com.restaurant.booking.notification.internal.NotificationRepository;
import com.restaurant.booking.order.FoodOrderPlacedEvent;
import com.restaurant.booking.order.FoodOrderStatusChangedEvent;
import com.restaurant.booking.payment.PaymentConfirmedEvent;
import com.restaurant.booking.reservation.ReservationConfirmedEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.net.ConnectException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:restaurant_messaging_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE")
@ActiveProfiles("test")
class NotificationAndMessagingTest {

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JsonMapper jsonMapper;

    @Autowired
    private Clock clock;

    @Autowired
    private TransactionTemplate transactionTemplate;

    private User customer;

    @BeforeEach
    void setUp() {
        notificationRepository.deleteAll();
        outboxEventRepository.deleteAll();
        userRepository.deleteAll();

        customer = userRepository.save(new User(
                "Khách Thông Báo", "noti@example.com", passwordEncoder.encode("Secret@123"), "0000000011", UserRole.CUSTOMER));
    }

    @Test
    void consumerProcessing_isIdempotentOnDuplicateEventRedelivery() {
        ReservationConfirmedEvent event = new ReservationConfirmedEvent(
                "evt-idempotent-001",
                ReservationConfirmedEvent.CURRENT_VERSION,
                101L,
                "RSV-20261230-ABC123",
                customer.getId(),
                "W01",
                "Bàn Cửa Sổ 01",
                "Cạnh cửa sổ",
                LocalDate.now(clock).plusDays(1),
                LocalTime.of(18, 0),
                LocalTime.of(19, 30),
                2,
                LocalDateTime.now(clock)
        );

        boolean firstDelivery = notificationService.createFromReservationConfirmedEvent(event);
        boolean duplicateDelivery = notificationService.createFromReservationConfirmedEvent(event);

        assertThat(firstDelivery).isTrue();
        assertThat(duplicateDelivery).isFalse();
        assertThat(notificationRepository.findByUserIdOrderByCreatedAtDesc(customer.getId())).hasSize(1);
        assertThat(notificationRepository.countByUserIdAndStatus(customer.getId(), NotificationStatus.UNREAD))
                .isEqualTo(1);
    }

    @Test
    void consumerProcessing_handlesFoodOrderPlacedAndStatusChangedEventsIdempotently() {
        FoodOrderPlacedEvent placed = new FoodOrderPlacedEvent(
                "evt-order-placed-1",
                FoodOrderPlacedEvent.CURRENT_VERSION,
                201L,
                "ORD-20261230-111111",
                101L,
                "RSV-20261230-ABC123",
                customer.getId(),
                3,
                new BigDecimal("260000.00"),
                LocalDateTime.now(clock)
        );
        FoodOrderStatusChangedEvent changed = new FoodOrderStatusChangedEvent(
                "evt-order-status-1",
                FoodOrderStatusChangedEvent.CURRENT_VERSION,
                201L,
                "ORD-20261230-111111",
                101L,
                "RSV-20261230-ABC123",
                customer.getId(),
                "PENDING",
                "CONFIRMED",
                "Đã xác nhận",
                LocalDateTime.now(clock)
        );

        assertThat(notificationService.createFromFoodOrderPlacedEvent(placed)).isTrue();
        assertThat(notificationService.createFromFoodOrderPlacedEvent(placed)).isFalse();
        assertThat(notificationService.createFromFoodOrderStatusChangedEvent(changed)).isTrue();
        assertThat(notificationService.createFromFoodOrderStatusChangedEvent(changed)).isFalse();

        List<Notification> list = notificationRepository.findByUserIdOrderByCreatedAtDesc(customer.getId());
        assertThat(list).hasSize(2);
        assertThat(list).allMatch(n -> Long.valueOf(201L).equals(n.getOrderId()));
    }

    @Test
    void consumerProcessing_missingUserThrowsToTriggerRetryAndDlq() {
        ReservationConfirmedEvent poisonEvent = new ReservationConfirmedEvent(
                "evt-missing-user-999",
                ReservationConfirmedEvent.CURRENT_VERSION,
                999L,
                "RSV-POISON-001",
                999999L,
                "W01",
                "Bàn Cửa Sổ 01",
                "Cạnh cửa sổ",
                LocalDate.now(clock).plusDays(1),
                LocalTime.of(18, 0),
                LocalTime.of(19, 30),
                2,
                LocalDateTime.now(clock)
        );

        assertThatThrownBy(() -> notificationService.createFromReservationConfirmedEvent(poisonEvent))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("userId=999999");
    }

    @Test
    void outboxRelay_waitsForBrokerConfirmAndRecoversAfterOutageOrNack() {
        RabbitTemplate mockTemplate = mock(RabbitTemplate.class);
        OutboxRelayService relay = new OutboxRelayService(
                outboxEventRepository,
                mockTemplate,
                jsonMapper,
                clock,
                transactionTemplate.getTransactionManager(),
                List.of(
                        new OutboxEventSpec(ReservationConfirmedEvent.EVENT_TYPE, "reservation.confirmed", ReservationConfirmedEvent.class),
                        new OutboxEventSpec(FoodOrderPlacedEvent.EVENT_TYPE, "order.placed", FoodOrderPlacedEvent.class),
                        new OutboxEventSpec(FoodOrderStatusChangedEvent.EVENT_TYPE, "order.status.changed", FoodOrderStatusChangedEvent.class),
                        new OutboxEventSpec(PaymentConfirmedEvent.EVENT_TYPE, "payment.confirmed", PaymentConfirmedEvent.class)
                ),
                "restaurant.reservation.exchange",
                true
        );

        ReservationConfirmedEvent event = new ReservationConfirmedEvent(
                "evt-outbox-retry-001",
                ReservationConfirmedEvent.CURRENT_VERSION,
                55L,
                "RSV-RETRY-001",
                customer.getId(),
                "M01",
                "Bàn Sảnh Chính 01",
                "Sảnh chính",
                LocalDate.now(clock).plusDays(1),
                LocalTime.of(19, 0),
                LocalTime.of(20, 30),
                4,
                LocalDateTime.now(clock)
        );

        OutboxEvent saved = outboxEventRepository.save(new OutboxEvent(
                event.eventId(), ReservationConfirmedEvent.EVENT_TYPE, event.reservationId(),
                jsonMapper.writeValueAsString(event)));

        // 1. Simulate RabbitMQ temporarily unavailable
        doThrow(new AmqpConnectException(new ConnectException("Connection refused")))
                .when(mockTemplate)
                .convertAndSend(eq("restaurant.reservation.exchange"), eq("reservation.confirmed"),
                        any(Object.class), any(CorrelationData.class));

        transactionTemplate.executeWithoutResult(s -> relay.publishOutboxEventSafely(saved.getId()));

        OutboxEvent afterFailure = outboxEventRepository.findById(saved.getId()).orElseThrow();
        assertThat(afterFailure.getStatus()).isEqualTo(OutboxStatus.PENDING);
        assertThat(afterFailure.getRetryCount()).isEqualTo(1);
        assertThat(afterFailure.getLastError()).contains("Connection refused");

        // 2. Simulate broker NACK -> must NOT mark PUBLISHED
        doAnswer(inv -> {
            CorrelationData cd = inv.getArgument(3, CorrelationData.class);
            cd.getFuture().complete(new CorrelationData.Confirm(false, "broker overloaded"));
            return null;
        }).when(mockTemplate).convertAndSend(eq("restaurant.reservation.exchange"), eq("reservation.confirmed"),
                any(Object.class), any(CorrelationData.class));

        transactionTemplate.executeWithoutResult(s -> relay.relayPendingEvents());
        OutboxEvent afterNack = outboxEventRepository.findById(saved.getId()).orElseThrow();
        assertThat(afterNack.getStatus()).isEqualTo(OutboxStatus.PENDING);
        assertThat(afterNack.getRetryCount()).isEqualTo(2);

        // 3. Simulate broker ACK -> marks PUBLISHED cleanly
        doAnswer(inv -> {
            CorrelationData cd = inv.getArgument(3, CorrelationData.class);
            cd.getFuture().complete(new CorrelationData.Confirm(true, null));
            return null;
        }).when(mockTemplate).convertAndSend(eq("restaurant.reservation.exchange"), eq("reservation.confirmed"),
                any(Object.class), any(CorrelationData.class));

        transactionTemplate.executeWithoutResult(s -> relay.relayPendingEvents());

        OutboxEvent afterRecovery = outboxEventRepository.findById(saved.getId()).orElseThrow();
        assertThat(afterRecovery.getStatus()).isEqualTo(OutboxStatus.PUBLISHED);
        assertThat(afterRecovery.getPublishedAt()).isNotNull();
        verify(mockTemplate, times(3))
                .convertAndSend(eq("restaurant.reservation.exchange"), eq("reservation.confirmed"),
                        any(Object.class), any(CorrelationData.class));
    }
}
