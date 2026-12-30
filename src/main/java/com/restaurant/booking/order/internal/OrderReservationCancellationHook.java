package com.restaurant.booking.order.internal;

import com.restaurant.booking.messaging.OutboxService;
import com.restaurant.booking.order.FoodOrder;
import com.restaurant.booking.order.FoodOrderStatus;
import com.restaurant.booking.order.FoodOrderStatusChangedEvent;
import com.restaurant.booking.reservation.ReservationCancellationHook;
import com.restaurant.booking.shared.exception.BusinessRuleException;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Component
@Order(20)
public class OrderReservationCancellationHook implements ReservationCancellationHook {

    private final FoodOrderRepository foodOrderRepository;
    private final OutboxService outboxService;
    private final Clock clock;

    public OrderReservationCancellationHook(
            FoodOrderRepository foodOrderRepository,
            OutboxService outboxService,
            Clock clock) {
        this.foodOrderRepository = foodOrderRepository;
        this.outboxService = outboxService;
        this.clock = clock;
    }

    @Override
    public void validateCancellation(Long reservationId, boolean byAdmin) {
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

    @Override
    public void onCancellationApproved(Long reservationId, boolean byAdmin) {
        List<FoodOrder> linkedOrders = foodOrderRepository.findByReservationIdOrderByCreatedAtDesc(reservationId);
        for (FoodOrder order : linkedOrders) {
            boolean shouldCancel = FoodOrderStatus.CANCELLABLE_WITH_RESERVATION.contains(order.getStatus())
                    || (byAdmin && order.getStatus() == FoodOrderStatus.PREPARING);
            if (shouldCancel) {
                FoodOrderStatus prev = order.getStatus();
                order.setStatus(FoodOrderStatus.CANCELLED);
                foodOrderRepository.save(order);
                String eventId = UUID.randomUUID().toString();
                FoodOrderStatusChangedEvent event = new FoodOrderStatusChangedEvent(
                        eventId,
                        FoodOrderStatusChangedEvent.CURRENT_VERSION,
                        order.getId(),
                        order.getOrderCode(),
                        order.getReservation().getId(),
                        order.getReservation().getReservationCode(),
                        order.getReservation().getUser().getId(),
                        prev.name(),
                        order.getStatus().name(),
                        order.getStatus().getDisplayName(),
                        LocalDateTime.now(clock)
                );
                outboxService.stage(eventId, FoodOrderStatusChangedEvent.EVENT_TYPE, order.getId(), event);
            }
        }
    }
}
