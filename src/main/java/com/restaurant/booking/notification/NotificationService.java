package com.restaurant.booking.notification;

import com.restaurant.booking.auth.AuthService;
import com.restaurant.booking.auth.User;
import com.restaurant.booking.notification.internal.NotificationRepository;
import com.restaurant.booking.order.FoodOrderPlacedEvent;
import com.restaurant.booking.order.FoodOrderStatusChangedEvent;
import com.restaurant.booking.payment.PaymentConfirmedEvent;
import com.restaurant.booking.reservation.ReservationConfirmedEvent;
import com.restaurant.booking.shared.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.NumberFormat;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private final NotificationRepository notificationRepository;
    private final AuthService authService;
    private final Clock clock;

    public NotificationService(
            NotificationRepository notificationRepository,
            AuthService authService,
            Clock clock) {
        this.notificationRepository = notificationRepository;
        this.authService = authService;
        this.clock = clock;
    }

    @Transactional
    public boolean createFromReservationConfirmedEvent(ReservationConfirmedEvent event) {
        if (event == null || event.eventId() == null || event.eventId().isBlank()) {
            throw new IllegalArgumentException("ReservationConfirmedEvent thiếu eventId hợp lệ.");
        }
        String title = "Xác nhận đặt bàn #" + event.reservationCode();
        String message = String.format(
                "Đơn đặt bàn %s (%s - %s) cho %d khách vào ngày %s khung giờ %s – %s đã được xác nhận thành công.",
                event.tableName(),
                event.tableCode(),
                event.tableZone(),
                event.guestCount(),
                event.reservationDate().format(DATE_FMT),
                event.startTime().format(TIME_FMT),
                event.endTime().format(TIME_FMT)
        );
        return persistIdempotently(event.eventId(), event.userId(), event.reservationId(), null, null, title, message);
    }

    @Transactional
    public boolean createFromFoodOrderPlacedEvent(FoodOrderPlacedEvent event) {
        if (event == null || event.eventId() == null || event.eventId().isBlank()) {
            throw new IllegalArgumentException("FoodOrderPlacedEvent thiếu eventId hợp lệ.");
        }
        String formattedTotal = formatVnd(event.totalAmount());
        String title = "Đã tiếp nhận đơn đặt món #" + event.orderCode();
        String message = String.format(
                "Đơn đặt món #%s (%d món, tổng tạm tính %s) gắn với lịch đặt bàn #%s đã được ghi nhận và đang chờ xác nhận.",
                event.orderCode(),
                event.totalQuantity(),
                formattedTotal,
                event.reservationCode()
        );
        return persistIdempotently(event.eventId(), event.userId(), event.reservationId(), event.orderId(), null, title, message);
    }

    @Transactional
    public boolean createFromFoodOrderStatusChangedEvent(FoodOrderStatusChangedEvent event) {
        if (event == null || event.eventId() == null || event.eventId().isBlank()) {
            throw new IllegalArgumentException("FoodOrderStatusChangedEvent thiếu eventId hợp lệ.");
        }
        String title = "Cập nhật đơn đặt món #" + event.orderCode();
        String message = String.format(
                "Đơn đặt món #%s (lịch đặt bàn #%s) đã chuyển sang trạng thái: %s.",
                event.orderCode(),
                event.reservationCode(),
                event.newStatusDisplayName()
        );
        return persistIdempotently(event.eventId(), event.userId(), event.reservationId(), event.orderId(), null, title, message);
    }

    @Transactional
    public boolean createFromPaymentConfirmedEvent(PaymentConfirmedEvent event) {
        if (event == null || event.eventId() == null || event.eventId().isBlank()) {
            throw new IllegalArgumentException("PaymentConfirmedEvent thiếu eventId hợp lệ.");
        }
        String formattedAmount = formatVnd(event.amount());
        String title = "Xác nhận thanh toán #" + event.transactionReference();
        String message = String.format(
                "Giao dịch thanh toán %s (%s) cho đơn món #%s (lịch đặt bàn #%s) đã được xác nhận thành công.",
                formattedAmount,
                event.transactionReference(),
                event.orderCode(),
                event.reservationCode()
        );
        return persistIdempotently(
                event.eventId(), event.userId(), event.reservationId(), event.orderId(), event.paymentId(), title, message);
    }

    @Transactional(readOnly = true)
    public List<Notification> getUserNotifications(Long userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional(readOnly = true)
    public long countUnread(Long userId) {
        return notificationRepository.countByUserIdAndStatus(userId, NotificationStatus.UNREAD);
    }

    @Transactional
    public void markAsRead(Long notificationId, Long userId) {
        Notification notification = notificationRepository.findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thông báo."));
        notification.markAsRead(LocalDateTime.now(clock));
        notificationRepository.save(notification);
    }

    @Transactional
    public void markAllAsRead(Long userId) {
        notificationRepository.markAllReadForUser(
                userId, NotificationStatus.UNREAD, NotificationStatus.READ, LocalDateTime.now(clock));
    }

    @Transactional
    public void seedWelcomeNotificationIfMissing(User customer, Long reservationId, String reservationCode, String tableName) {
        String eventId = "seed-welcome-conf01";
        if (!notificationRepository.existsByEventId(eventId)) {
            notificationRepository.save(new Notification(
                    customer,
                    reservationId,
                    eventId,
                    "Xác nhận đặt bàn #" + reservationCode,
                    "Đơn đặt bàn " + tableName
                            + " cho 2 khách lúc 18:30 – 20:00 đã được xác nhận thành công."
            ));
        }
    }

    @Transactional
    public void migrateLegacyNotificationTextIfNeeded() {
        List<Notification> notifications = notificationRepository.findAll();
        boolean changed = false;
        for (Notification n : notifications) {
            String t = n.getTitle();
            String m = n.getMessage();
            if (t != null && t.contains("#LT-")) {
                n.setTitle(t.replace("#LT-", "#RSV-"));
                changed = true;
            }
            if (m != null && (m.contains("Lam Thủy") || m.contains("Lam Ngọc") || m.contains("LT-"))) {
                n.setMessage(m
                        .replace("Chào mừng bạn đến với Nhà hàng Lam Thủy! ", "")
                        .replace("Hẹn gặp bạn tại Nhà hàng Lam Thủy!", "Cảm ơn quý khách đã đặt bàn.")
                        .replace("Nhà hàng Lam Thủy", "Hệ thống đặt bàn nhà hàng")
                        .replace("Lam Ngọc ", "")
                        .replace("LT-", "RSV-"));
                changed = true;
            }
        }
        if (changed) {
            notificationRepository.saveAll(notifications);
        }
    }

    private boolean persistIdempotently(
            String eventId, Long userId, Long reservationId, Long orderId, Long paymentId, String title, String message) {
        if (notificationRepository.existsByEventId(eventId)) {
            log.info("Skipping duplicate notification delivery for eventId={}", eventId);
            return false;
        }

        User user = authService.findUserById(userId)
                .orElseThrow(() -> new IllegalStateException(
                        "Không tìm thấy người dùng userId=" + userId + " cho eventId=" + eventId));

        try {
            notificationRepository.saveAndFlush(new Notification(user, reservationId, orderId, paymentId, eventId, title, message));
            log.info("Stored in-app notification for eventId={} reservationId={} orderId={} paymentId={}",
                    eventId, reservationId, orderId, paymentId);
            return true;
        } catch (DataIntegrityViolationException duplicateEx) {
            log.info("Duplicate eventId={} detected by unique constraint; ignoring redelivery.", eventId);
            return false;
        }
    }

    private String formatVnd(java.math.BigDecimal amount) {
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));
        nf.setMaximumFractionDigits(0);
        return nf.format(amount) + " ₫";
    }
}
