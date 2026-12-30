package com.restaurant.booking.reservation;

import com.restaurant.booking.auth.AuthService;
import com.restaurant.booking.auth.User;
import com.restaurant.booking.diningtable.DiningTable;
import com.restaurant.booking.diningtable.DiningTableService;
import com.restaurant.booking.messaging.OutboxService;
import com.restaurant.booking.reservation.internal.ReservationRepository;
import com.restaurant.booking.restaurant.Restaurant;
import com.restaurant.booking.restaurant.RestaurantService;
import com.restaurant.booking.shared.exception.BusinessRuleException;
import com.restaurant.booking.shared.exception.ReservationConflictException;
import com.restaurant.booking.shared.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Authoritative backend service for restaurant table reservations.
 *
 * Confirmation policy:
 * - Standard online customer reservations for available tables are automatically CONFIRMED inside
 *   a pessimistically locked transaction and stage a ReservationConfirmedEvent for RabbitMQ.
 * - PENDING status is reserved for manual/seeded hold requests; Admin approval (PENDING -> CONFIRMED)
 *   re-validates overlap under lock and emits the exact same ReservationConfirmedEvent.
 *
 * Cancellation policy with linked orders & payments:
 * - Acquires PESSIMISTIC_WRITE lock on Reservation to serialize against concurrent order submission.
 * - Invokes registered ReservationCancellationHook beans (payment & order modules) inside the same
 *   transaction so paid orders or preparing/served orders block cancellation cleanly.
 */
@Service
public class ReservationService {

    private static final Logger log = LoggerFactory.getLogger(ReservationService.class);
    private static final DateTimeFormatter CODE_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private final ReservationRepository reservationRepository;
    private final DiningTableService diningTableService;
    private final AuthService authService;
    private final RestaurantService restaurantService;
    private final OutboxService outboxService;
    private final List<ReservationCancellationHook> cancellationHooks;
    private final JdbcTemplate jdbcTemplate;
    private final Clock clock;

    public ReservationService(
            ReservationRepository reservationRepository,
            DiningTableService diningTableService,
            AuthService authService,
            RestaurantService restaurantService,
            OutboxService outboxService,
            List<ReservationCancellationHook> cancellationHooks,
            JdbcTemplate jdbcTemplate,
            Clock clock) {
        this.reservationRepository = reservationRepository;
        this.diningTableService = diningTableService;
        this.authService = authService;
        this.restaurantService = restaurantService;
        this.outboxService = outboxService;
        this.cancellationHooks = cancellationHooks;
        this.jdbcTemplate = jdbcTemplate;
        this.clock = clock;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Reservation createReservation(Long authenticatedUserId, CreateReservationRequest request) {
        if (authenticatedUserId == null) {
            throw new AccessDeniedException("Vui lòng đăng nhập để đặt bàn.");
        }

        // 1. Acquire PESSIMISTIC_WRITE lock on the physical dining table row first to prevent concurrent double booking.
        DiningTable table = diningTableService.lockTableById(request.getDiningTableId());
        Restaurant restaurant = table.getRestaurant();
        User customer = authService.getUserById(authenticatedUserId);

        // 2. Enforce authoritative backend business rules.
        validateTableAndGuests(table, request.getGuestCount());
        LocalTime endTime = validateDateAndTimeWindow(restaurant, request.getReservationDate(), request.getStartTime());

        // 3. Check overlapping active reservations under the table row lock.
        List<Reservation> conflicts = reservationRepository.findOverlappingActiveReservations(
                table.getId(),
                request.getReservationDate(),
                request.getStartTime(),
                endTime,
                ReservationStatus.ACTIVE_STATUSES
        );
        if (!conflicts.isEmpty()) {
            throw new ReservationConflictException(
                    "Bàn " + table.getName() + " đã có khách đặt trong khung giờ "
                            + request.getStartTime().format(TIME_FMT) + " – " + endTime.format(TIME_FMT)
                            + ". Vui lòng chọn khung giờ hoặc bàn khác.");
        }

        // 4. Persist confirmed reservation & outbox event atomically.
        String code = generateReservationCode(request.getReservationDate());
        String cleanNote = request.getSpecialRequest() != null && !request.getSpecialRequest().isBlank()
                ? request.getSpecialRequest().trim()
                : null;

        Reservation reservation = new Reservation(
                code,
                customer,
                table,
                request.getReservationDate(),
                request.getStartTime(),
                endTime,
                request.getGuestCount(),
                ReservationStatus.CONFIRMED,
                cleanNote
        );

        Reservation saved = reservationRepository.saveAndFlush(reservation);
        stageReservationConfirmed(saved);

        log.info("Confirmed reservation id={} code={} table={} date={} slot={}-{}",
                saved.getId(), saved.getReservationCode(), table.getTableCode(),
                saved.getReservationDate(), saved.getStartTime(), saved.getEndTime());
        return saved;
    }

    @Transactional
    public Reservation lockReservationById(Long reservationId) {
        return reservationRepository.findByIdForUpdate(reservationId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn đặt bàn đã chọn."));
    }

    @Transactional(readOnly = true)
    public List<Reservation> getCustomerReservations(Long authenticatedUserId) {
        return reservationRepository.findByUserIdWithTable(authenticatedUserId);
    }

    @Transactional(readOnly = true)
    public Reservation getReservationDetailForUser(Long reservationId, Long authenticatedUserId, boolean isAdmin) {
        Reservation reservation = reservationRepository.findDetailById(reservationId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn đặt bàn."));

        if (!isAdmin && !reservation.getUser().getId().equals(authenticatedUserId)) {
            throw new AccessDeniedException("Bạn không có quyền truy cập đơn đặt bàn này.");
        }
        return reservation;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Reservation cancelReservationByCustomer(Long reservationId, Long authenticatedUserId, String reason) {
        Reservation reservation = reservationRepository.findByIdForUpdate(reservationId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn đặt bàn."));

        if (!reservation.getUser().getId().equals(authenticatedUserId)) {
            throw new AccessDeniedException("Bạn không có quyền hủy đơn đặt bàn của người khác.");
        }

        if (!reservation.getStatus().canTransitionTo(ReservationStatus.CANCELLED)) {
            throw new BusinessRuleException(
                    "Đơn đặt bàn đang ở trạng thái '" + reservation.getStatus().getDisplayName() + "' nên không thể hủy.");
        }

        Restaurant restaurant = restaurantService.getPrimaryRestaurant();
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDateTime cancelCutoff = now.plusMinutes(restaurant.getCancellationDeadlineMinutes());
        if (!reservation.getStartDateTime().isAfter(cancelCutoff)) {
            throw new BusinessRuleException(
                    "Không thể hủy bàn trong vòng " + restaurant.getCancellationDeadlineMinutes()
                            + " phút trước giờ hẹn. Vui lòng liên hệ hotline minh họa để được hỗ trợ.");
        }

        for (ReservationCancellationHook hook : cancellationHooks) {
            hook.validateCancellation(reservationId, false);
        }
        for (ReservationCancellationHook hook : cancellationHooks) {
            hook.onCancellationApproved(reservationId, false);
        }

        reservation.setStatus(ReservationStatus.CANCELLED);
        reservation.setCancellationReason(
                reason != null && !reason.isBlank() ? reason.trim() : "Khách hàng chủ động hủy đặt bàn");

        log.info("Customer cancelled reservation id={} code={}", reservation.getId(), reservation.getReservationCode());
        return reservationRepository.save(reservation);
    }

    @Transactional(readOnly = true)
    public List<Reservation> getAllReservationsForAdmin(ReservationStatus statusFilter, String keyword) {
        String cleanKeyword = (keyword != null && !keyword.isBlank()) ? keyword.trim() : null;
        return reservationRepository.findAllForAdmin(statusFilter, cleanKeyword);
    }

    @Transactional(readOnly = true)
    public List<Reservation> getRecentReservations(int limit) {
        return reservationRepository.findRecentWithDetails(PageRequest.of(0, Math.max(1, limit)));
    }

    @Transactional(readOnly = true)
    public long countAll() {
        return reservationRepository.count();
    }

    @Transactional(readOnly = true)
    public long countByDate(LocalDate date) {
        return reservationRepository.countByReservationDate(date);
    }

    @Transactional(readOnly = true)
    public long countByStatus(ReservationStatus status) {
        return reservationRepository.countByStatus(status);
    }

    @Transactional(readOnly = true)
    public Map<ReservationStatus, Long> countAllByStatus() {
        Map<ReservationStatus, Long> counts = new EnumMap<>(ReservationStatus.class);
        for (Object[] row : reservationRepository.countGroupedByStatus()) {
            counts.put((ReservationStatus) row[0], ((Number) row[1]).longValue());
        }
        return counts;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Reservation confirmReservationByAdmin(Long reservationId) {
        Reservation reservation = reservationRepository.findByIdForUpdate(reservationId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn đặt bàn."));

        if (!reservation.getStatus().canTransitionTo(ReservationStatus.CONFIRMED)) {
            throw new BusinessRuleException(
                    "Chỉ có thể xác nhận đơn ở trạng thái Chờ xác nhận (hiện tại: "
                            + reservation.getStatus().getDisplayName() + ").");
        }

        DiningTable table = diningTableService.lockTableById(reservation.getDiningTable().getId());

        if (!table.isActive()) {
            throw new BusinessRuleException("Bàn " + table.getName() + " đang tạm ngưng phục vụ, không thể xác nhận.");
        }

        List<Reservation> conflicts = reservationRepository.findOverlappingActiveReservations(
                table.getId(),
                reservation.getReservationDate(),
                reservation.getStartTime(),
                reservation.getEndTime(),
                List.of(ReservationStatus.CONFIRMED)
        );
        boolean hasOtherConfirmed = conflicts.stream().anyMatch(r -> !r.getId().equals(reservation.getId()));
        if (hasOtherConfirmed) {
            throw new ReservationConflictException("Bàn đã có đơn xác nhận khác trong cùng khung giờ.");
        }

        reservation.setStatus(ReservationStatus.CONFIRMED);
        Reservation saved = reservationRepository.saveAndFlush(reservation);
        stageReservationConfirmed(saved);

        log.info("Admin confirmed reservation id={} code={}", saved.getId(), saved.getReservationCode());
        return saved;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Reservation completeReservationByAdmin(Long reservationId) {
        Reservation reservation = reservationRepository.findByIdForUpdate(reservationId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn đặt bàn."));

        if (!reservation.getStatus().canTransitionTo(ReservationStatus.COMPLETED)) {
            throw new BusinessRuleException(
                    "Chỉ có thể đánh dấu hoàn thành đối với đơn đã xác nhận (hiện tại: "
                            + reservation.getStatus().getDisplayName() + ").");
        }

        reservation.setStatus(ReservationStatus.COMPLETED);
        log.info("Admin completed reservation id={} code={}", reservation.getId(), reservation.getReservationCode());
        return reservationRepository.save(reservation);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Reservation cancelReservationByAdmin(Long reservationId, String reason) {
        Reservation reservation = reservationRepository.findByIdForUpdate(reservationId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn đặt bàn."));

        if (!reservation.getStatus().canTransitionTo(ReservationStatus.CANCELLED)) {
            throw new BusinessRuleException(
                    "Không thể hủy đơn ở trạng thái '" + reservation.getStatus().getDisplayName() + "'.");
        }

        for (ReservationCancellationHook hook : cancellationHooks) {
            hook.validateCancellation(reservationId, true);
        }
        for (ReservationCancellationHook hook : cancellationHooks) {
            hook.onCancellationApproved(reservationId, true);
        }

        reservation.setStatus(ReservationStatus.CANCELLED);
        reservation.setCancellationReason(
                reason != null && !reason.isBlank() ? reason.trim() : "Quản trị viên hủy/từ chối đơn đặt bàn");
        log.info("Admin cancelled reservation id={} code={}", reservation.getId(), reservation.getReservationCode());
        return reservationRepository.save(reservation);
    }

    public boolean canCustomerCancel(Reservation reservation, Restaurant restaurant) {
        if (!reservation.getStatus().canTransitionTo(ReservationStatus.CANCELLED)) {
            return false;
        }
        LocalDateTime now = LocalDateTime.now(clock);
        return reservation.getStartDateTime().isAfter(now.plusMinutes(restaurant.getCancellationDeadlineMinutes()));
    }

    @Transactional
    public void migrateLegacyReservationCodesIfNeeded() {
        try {
            jdbcTemplate.update(
                    "UPDATE reservations SET reservation_code = CONCAT('RSV-', SUBSTRING(reservation_code, 4)) "
                            + "WHERE reservation_code LIKE 'LT-%'");
        } catch (RuntimeException ex) {
            log.debug("Skipped optional legacy reservation code migration: {}", ex.getMessage());
        }
    }

    @Transactional
    public Optional<Reservation> seedDemoReservationsIfEmpty(User customer, User secondCustomer) {
        if (reservationRepository.count() > 0) {
            return Optional.empty();
        }
        List<DiningTable> tables = diningTableService.getAllTablesForAdmin();
        if (tables.size() < 3) {
            return Optional.empty();
        }

        LocalDate today = LocalDate.now(clock);
        DiningTable windowTable = tables.stream()
                .filter(t -> "TABLE-01".equals(t.getTableCode()) || "W01".equals(t.getTableCode())).findFirst().orElse(tables.get(0));
        DiningTable mainTable = tables.stream()
                .filter(t -> "TABLE-03".equals(t.getTableCode()) || "M01".equals(t.getTableCode())).findFirst().orElse(tables.get(1));
        DiningTable vipTable = tables.stream()
                .filter(t -> "TABLE-08".equals(t.getTableCode()) || "V01".equals(t.getTableCode())).findFirst().orElse(tables.get(2));

        Reservation confirmedSample = reservationRepository.save(new Reservation(
                "RSV-DEMO-CONF01",
                customer,
                windowTable,
                today.plusDays(2),
                LocalTime.of(18, 30),
                LocalTime.of(20, 0),
                2,
                ReservationStatus.CONFIRMED,
                "Ưu tiên vị trí yên tĩnh cạnh cửa sổ (dữ liệu minh họa)."
        ));

        reservationRepository.save(new Reservation(
                "RSV-DEMO-PEND01",
                secondCustomer,
                vipTable,
                today.plusDays(3),
                LocalTime.of(19, 0),
                LocalTime.of(20, 30),
                8,
                ReservationStatus.PENDING,
                "Yêu cầu giữ phòng gia đình chờ quản trị viên xác nhận (dữ liệu minh họa)."
        ));

        reservationRepository.save(new Reservation(
                "RSV-DEMO-DONE01",
                customer,
                mainTable,
                today.minusDays(2),
                LocalTime.of(12, 0),
                LocalTime.of(13, 30),
                4,
                ReservationStatus.COMPLETED,
                "Bữa trưa cuối tuần (dữ liệu minh họa)."
        ));

        return Optional.of(confirmedSample);
    }

    private void stageReservationConfirmed(Reservation reservation) {
        String eventId = UUID.randomUUID().toString();
        ReservationConfirmedEvent event = new ReservationConfirmedEvent(
                eventId,
                ReservationConfirmedEvent.CURRENT_VERSION,
                reservation.getId(),
                reservation.getReservationCode(),
                reservation.getUser().getId(),
                reservation.getDiningTable().getTableCode(),
                reservation.getDiningTable().getName(),
                reservation.getDiningTable().getZone().getDisplayName(),
                reservation.getReservationDate(),
                reservation.getStartTime(),
                reservation.getEndTime(),
                reservation.getGuestCount(),
                LocalDateTime.now(clock)
        );
        outboxService.stage(eventId, ReservationConfirmedEvent.EVENT_TYPE, reservation.getId(), event);
    }

    private void validateTableAndGuests(DiningTable table, Integer guestCount) {
        if (!table.isActive()) {
            throw new BusinessRuleException("Bàn " + table.getName() + " hiện đang tạm ngưng phục vụ.");
        }
        if (guestCount == null || guestCount < 1) {
            throw new BusinessRuleException("Số lượng khách phải ít nhất là 1 người.");
        }
        if (guestCount > table.getCapacity()) {
            throw new BusinessRuleException(
                    "Bàn " + table.getName() + " chỉ phục vụ tối đa " + table.getCapacity() + " khách.");
        }
    }

    private LocalTime validateDateAndTimeWindow(Restaurant restaurant, LocalDate date, LocalTime startTime) {
        if (date == null || startTime == null) {
            throw new BusinessRuleException("Vui lòng chọn đầy đủ ngày và giờ đặt bàn.");
        }

        LocalDateTime now = LocalDateTime.now(clock);
        LocalDate today = now.toLocalDate();
        LocalDateTime requestedStart = LocalDateTime.of(date, startTime);

        if (!requestedStart.isAfter(now)) {
            throw new BusinessRuleException("Không thể đặt bàn cho thời điểm trong quá khứ.");
        }

        if (date.isAfter(today.plusDays(restaurant.getMaxAdvanceDays()))) {
            throw new BusinessRuleException(
                    "Chỉ hỗ trợ đặt bàn trước tối đa " + restaurant.getMaxAdvanceDays() + " ngày.");
        }

        if (startTime.getSecond() != 0 || startTime.getNano() != 0
                || startTime.getMinute() % RestaurantService.SLOT_STEP_MINUTES != 0) {
            throw new BusinessRuleException("Vui lòng chọn khung giờ theo bước 30 phút (ví dụ 11:00, 11:30, 18:00).");
        }

        LocalTime endTime = startTime.plusMinutes(restaurant.getReservationDurationMinutes());
        if (startTime.isBefore(restaurant.getOpeningTime())
                || !endTime.isAfter(startTime)
                || endTime.isAfter(restaurant.getClosingTime())) {
            LocalTime lastSlot = restaurant.getClosingTime().minusMinutes(restaurant.getReservationDurationMinutes());
            throw new BusinessRuleException(
                    "Giờ đặt bàn phải nằm trong khung phục vụ "
                            + restaurant.getOpeningTime().format(TIME_FMT) + " – "
                            + restaurant.getClosingTime().format(TIME_FMT)
                            + " (khung bắt đầu muộn nhất " + lastSlot.format(TIME_FMT) + ").");
        }

        return endTime;
    }

    private String generateReservationCode(LocalDate reservationDate) {
        String randomSuffix = UUID.randomUUID().toString().replace("-", "")
                .substring(0, 6).toUpperCase(Locale.ROOT);
        return "RSV-" + reservationDate.format(CODE_DATE_FMT) + "-" + randomSuffix;
    }
}
