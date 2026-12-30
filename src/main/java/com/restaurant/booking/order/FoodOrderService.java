package com.restaurant.booking.order;

import com.restaurant.booking.menu.MenuItem;
import com.restaurant.booking.menu.MenuService;
import com.restaurant.booking.messaging.OutboxService;
import com.restaurant.booking.order.internal.FoodOrderRepository;
import com.restaurant.booking.reservation.Reservation;
import com.restaurant.booking.reservation.ReservationService;
import com.restaurant.booking.reservation.ReservationStatus;
import com.restaurant.booking.shared.exception.BusinessRuleException;
import com.restaurant.booking.shared.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Authoritative backend service for food orders linked to table reservations.
 * All prices, line totals, and order totals are calculated server-side from database MenuItem prices
 * using BigDecimal, and historical values are frozen into FoodOrderItem snapshots.
 */
@Service
public class FoodOrderService {

    private static final Logger log = LoggerFactory.getLogger(FoodOrderService.class);
    private static final DateTimeFormatter CODE_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final FoodOrderRepository foodOrderRepository;
    private final ReservationService reservationService;
    private final MenuService menuService;
    private final OutboxService outboxService;
    private final List<OrderCancellationHook> cancellationHooks;
    private final Clock clock;

    public FoodOrderService(
            FoodOrderRepository foodOrderRepository,
            ReservationService reservationService,
            MenuService menuService,
            OutboxService outboxService,
            List<OrderCancellationHook> cancellationHooks,
            Clock clock) {
        this.foodOrderRepository = foodOrderRepository;
        this.reservationService = reservationService;
        this.menuService = menuService;
        this.outboxService = outboxService;
        this.cancellationHooks = cancellationHooks;
        this.clock = clock;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public FoodOrder placeOrder(
            Long authenticatedUserId,
            Long reservationId,
            Map<Long, Integer> itemQuantities,
            String note,
            String idempotencyKey) {
        if (authenticatedUserId == null) {
            throw new AccessDeniedException("Vui lòng đăng nhập để đặt món.");
        }
        if (reservationId == null) {
            throw new BusinessRuleException("Vui lòng chọn đơn đặt bàn hợp lệ để gắn đơn món.");
        }
        if (itemQuantities == null || itemQuantities.isEmpty()) {
            throw new BusinessRuleException("Giỏ hàng đang trống. Vui lòng chọn ít nhất một món ăn.");
        }

        String cleanKey = (idempotencyKey != null && !idempotencyKey.isBlank()) ? idempotencyKey.trim() : null;
        if (cleanKey != null) {
            Optional<FoodOrder> existing = foodOrderRepository.findByIdempotencyKey(cleanKey);
            if (existing.isPresent()) {
                FoodOrder found = existing.get();
                if (!found.getReservation().getUser().getId().equals(authenticatedUserId)) {
                    throw new AccessDeniedException("Bạn không có quyền truy cập đơn món này.");
                }
                log.info("Duplicate food order submission detected for idempotencyKey={}, returning existing orderId={}",
                        cleanKey, found.getId());
                return found;
            }
        }

        // Lock target Reservation row (PESSIMISTIC_WRITE) so concurrent cancellation cannot race with order creation
        Reservation reservation = reservationService.lockReservationById(reservationId);

        if (!reservation.getUser().getId().equals(authenticatedUserId)) {
            throw new AccessDeniedException("Bạn chỉ có thể đặt món cho đơn đặt bàn của chính mình.");
        }

        if (!ReservationStatus.ACTIVE_STATUSES.contains(reservation.getStatus())) {
            throw new BusinessRuleException(
                    "Đơn đặt bàn #" + reservation.getReservationCode() + " đang ở trạng thái '"
                            + reservation.getStatus().getDisplayName() + "' nên không thể đặt thêm món.");
        }

        String cleanNote = (note != null && !note.isBlank()) ? note.trim() : null;
        if (cleanNote != null && cleanNote.length() > 500) {
            throw new BusinessRuleException("Ghi chú đơn món tối đa 500 ký tự.");
        }

        String orderCode = generateOrderCode(LocalDate.now(clock));
        FoodOrder order = new FoodOrder(orderCode, reservation, BigDecimal.ZERO, cleanNote, cleanKey);

        Map<Long, MenuItem> itemsById = menuService.findItemDetailsByIds(itemQuantities.keySet());
        BigDecimal totalAmount = BigDecimal.ZERO;
        for (Map.Entry<Long, Integer> entry : itemQuantities.entrySet()) {
            Long menuItemId = entry.getKey();
            Integer qty = entry.getValue();
            if (qty == null || qty < 1 || qty > CartService.MAX_QUANTITY_PER_ITEM) {
                throw new BusinessRuleException(
                        "Số lượng mỗi món phải từ 1 đến " + CartService.MAX_QUANTITY_PER_ITEM + ".");
            }

            MenuItem menuItem = itemsById.get(menuItemId);
            if (menuItem == null) {
                throw new BusinessRuleException("Món ăn đã chọn không tồn tại trong hệ thống.");
            }
            if (!menuItem.isOrderable()) {
                throw new BusinessRuleException(
                        "Món '" + menuItem.getName() + "' hiện tạm ngưng phục vụ. Vui lòng bỏ món này khỏi giỏ hàng.");
            }

            FoodOrderItem orderItem = new FoodOrderItem(menuItem, qty);
            order.addItem(orderItem);
            totalAmount = totalAmount.add(orderItem.getLineTotal());
        }

        order.setTotalAmount(totalAmount.setScale(2, RoundingMode.HALF_UP));
        FoodOrder saved = foodOrderRepository.saveAndFlush(order);
        stageFoodOrderPlaced(saved);

        log.info("Placed food order id={} code={} reservationCode={} items={} total={}",
                saved.getId(), saved.getOrderCode(), reservation.getReservationCode(),
                saved.getTotalQuantity(), saved.getTotalAmount());
        return saved;
    }

    @Transactional
    public FoodOrder lockOrderById(Long orderId) {
        return foodOrderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn đặt món."));
    }

    @Transactional
    public void syncAuthoritativeTotal(FoodOrder order, BigDecimal authoritativeAmount) {
        if (order.getTotalAmount() == null || order.getTotalAmount().compareTo(authoritativeAmount) != 0) {
            order.setTotalAmount(authoritativeAmount);
            foodOrderRepository.save(order);
        }
    }

    @Transactional(readOnly = true)
    public List<FoodOrder> getCustomerOrders(Long authenticatedUserId) {
        return foodOrderRepository.findByCustomerIdWithDetails(authenticatedUserId);
    }

    @Transactional(readOnly = true)
    public List<FoodOrder> getOrdersForReservation(Long reservationId) {
        return foodOrderRepository.findByReservationIdOrderByCreatedAtDesc(reservationId);
    }

    @Transactional(readOnly = true)
    public long countByStatus(FoodOrderStatus status) {
        return foodOrderRepository.countByStatus(status);
    }

    @Transactional(readOnly = true)
    public Map<FoodOrderStatus, Long> countAllByStatus() {
        Map<FoodOrderStatus, Long> counts = new EnumMap<>(FoodOrderStatus.class);
        for (Object[] row : foodOrderRepository.countGroupedByStatus()) {
            counts.put((FoodOrderStatus) row[0], ((Number) row[1]).longValue());
        }
        return counts;
    }

    @Transactional(readOnly = true)
    public List<FoodOrder> getRecentOrders(int limit) {
        List<Long> ids = foodOrderRepository.findRecentOrderIds(PageRequest.of(0, Math.max(1, limit)));
        if (ids.isEmpty()) {
            return List.of();
        }
        return foodOrderRepository.findDetailsByIdIn(ids);
    }

    @Transactional(readOnly = true)
    public FoodOrder getOrderDetailForUser(Long orderId, Long authenticatedUserId, boolean isAdmin) {
        FoodOrder order = foodOrderRepository.findDetailById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn đặt món."));

        if (!isAdmin && !order.getReservation().getUser().getId().equals(authenticatedUserId)) {
            throw new AccessDeniedException("Bạn không có quyền truy cập đơn đặt món này.");
        }
        return order;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public FoodOrder cancelOrderByCustomer(Long orderId, Long authenticatedUserId) {
        FoodOrder order = foodOrderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn đặt món."));

        if (!order.getReservation().getUser().getId().equals(authenticatedUserId)) {
            throw new AccessDeniedException("Bạn không có quyền hủy đơn đặt món của người khác.");
        }

        for (OrderCancellationHook hook : cancellationHooks) {
            hook.validateOrderCancellation(order.getId(), order.getOrderCode(), false);
        }

        if (!order.getStatus().isCancellableByCustomer()) {
            throw new BusinessRuleException(
                    "Chỉ có thể tự hủy đơn món khi đang ở trạng thái Chờ xác nhận (hiện tại: "
                            + order.getStatus().getDisplayName() + ").");
        }

        FoodOrderStatus previous = order.getStatus();
        order.setStatus(FoodOrderStatus.CANCELLED);
        FoodOrder saved = foodOrderRepository.saveAndFlush(order);
        stageFoodOrderStatusChanged(saved, previous);
        log.info("Customer cancelled food order id={} code={}", saved.getId(), saved.getOrderCode());
        return saved;
    }

    @Transactional(readOnly = true)
    public List<FoodOrder> getAllOrdersForAdmin(FoodOrderStatus status, String orderCodeQuery) {
        String cleanQuery = (orderCodeQuery != null && !orderCodeQuery.isBlank()) ? orderCodeQuery.trim() : null;
        return foodOrderRepository.findAllForAdmin(status, cleanQuery);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public FoodOrder updateStatusByAdmin(Long orderId, FoodOrderStatus targetStatus) {
        FoodOrder order = foodOrderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn đặt món."));

        FoodOrderStatus previous = order.getStatus();
        if (!previous.canTransitionTo(targetStatus)) {
            throw new BusinessRuleException(
                    "Không thể chuyển trạng thái đơn món từ '" + previous.getDisplayName()
                            + "' sang '" + targetStatus.getDisplayName() + "'.");
        }

        if (targetStatus == FoodOrderStatus.CANCELLED) {
            for (OrderCancellationHook hook : cancellationHooks) {
                hook.validateOrderCancellation(order.getId(), order.getOrderCode(), true);
            }
        }

        if (targetStatus != FoodOrderStatus.CANCELLED
                && !ReservationStatus.ACTIVE_STATUSES.contains(order.getReservation().getStatus())) {
            throw new BusinessRuleException(
                    "Đơn đặt bàn liên kết đã ở trạng thái '" + order.getReservation().getStatus().getDisplayName()
                            + "', không thể tiếp tục xử lý đơn món.");
        }

        order.setStatus(targetStatus);
        FoodOrder saved = foodOrderRepository.saveAndFlush(order);
        stageFoodOrderStatusChanged(saved, previous);

        log.info("Admin updated food order id={} code={} status={} -> {}",
                saved.getId(), saved.getOrderCode(), previous, targetStatus);
        return saved;
    }

    @Transactional(readOnly = true)
    public void validateReservationCancellation(Long reservationId, boolean byAdmin) {
        List<FoodOrder> linkedOrders = foodOrderRepository.findByReservationIdOrderByCreatedAtDesc(reservationId);
        if (byAdmin) {
            boolean hasServed = linkedOrders.stream().anyMatch(o -> o.getStatus() == FoodOrderStatus.SERVED);
            if (hasServed) {
                throw new BusinessRuleException(
                        "Không thể hủy đơn đặt bàn đã có món ăn ở trạng thái Đã phục vụ.");
            }
        } else {
            boolean hasInProgressOrServed = linkedOrders.stream()
                    .anyMatch(o -> FoodOrderStatus.BLOCKS_CUSTOMER_RESERVATION_CANCEL.contains(o.getStatus()));
            if (hasInProgressOrServed) {
                throw new BusinessRuleException(
                        "Không thể tự hủy đơn đặt bàn vì đã có đơn món đang chế biến hoặc đã phục vụ. Vui lòng liên hệ quản trị viên.");
            }
        }
    }

    @Transactional
    public void cancelLinkedOrdersForReservation(Long reservationId, boolean includePreparing) {
        List<FoodOrder> linkedOrders = foodOrderRepository.findByReservationIdOrderByCreatedAtDesc(reservationId);
        for (FoodOrder order : linkedOrders) {
            boolean shouldCancel = FoodOrderStatus.CANCELLABLE_WITH_RESERVATION.contains(order.getStatus())
                    || (includePreparing && order.getStatus() == FoodOrderStatus.PREPARING);
            if (shouldCancel) {
                FoodOrderStatus prev = order.getStatus();
                order.setStatus(FoodOrderStatus.CANCELLED);
                foodOrderRepository.save(order);
                stageFoodOrderStatusChanged(order, prev);
            }
        }
    }

    private void stageFoodOrderPlaced(FoodOrder order) {
        String eventId = UUID.randomUUID().toString();
        FoodOrderPlacedEvent event = new FoodOrderPlacedEvent(
                eventId,
                FoodOrderPlacedEvent.CURRENT_VERSION,
                order.getId(),
                order.getOrderCode(),
                order.getReservation().getId(),
                order.getReservation().getReservationCode(),
                order.getReservation().getUser().getId(),
                order.getTotalQuantity(),
                order.getTotalAmount(),
                LocalDateTime.now(clock)
        );
        outboxService.stage(eventId, FoodOrderPlacedEvent.EVENT_TYPE, order.getId(), event);
    }

    private void stageFoodOrderStatusChanged(FoodOrder order, FoodOrderStatus previousStatus) {
        String eventId = UUID.randomUUID().toString();
        FoodOrderStatusChangedEvent event = new FoodOrderStatusChangedEvent(
                eventId,
                FoodOrderStatusChangedEvent.CURRENT_VERSION,
                order.getId(),
                order.getOrderCode(),
                order.getReservation().getId(),
                order.getReservation().getReservationCode(),
                order.getReservation().getUser().getId(),
                previousStatus.name(),
                order.getStatus().name(),
                order.getStatus().getDisplayName(),
                LocalDateTime.now(clock)
        );
        outboxService.stage(eventId, FoodOrderStatusChangedEvent.EVENT_TYPE, order.getId(), event);
    }

    private String generateOrderCode(LocalDate today) {
        String randomSuffix = UUID.randomUUID().toString().replace("-", "")
                .substring(0, 6).toUpperCase(Locale.ROOT);
        return "ORD-" + today.format(CODE_DATE_FMT) + "-" + randomSuffix;
    }
}
