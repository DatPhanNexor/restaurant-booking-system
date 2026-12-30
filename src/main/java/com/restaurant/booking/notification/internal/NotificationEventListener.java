package com.restaurant.booking.notification.internal;

import com.restaurant.booking.notification.NotificationService;
import com.restaurant.booking.order.FoodOrderPlacedEvent;
import com.restaurant.booking.order.FoodOrderStatusChangedEvent;
import com.restaurant.booking.payment.PaymentConfirmedEvent;
import com.restaurant.booking.reservation.ReservationConfirmedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitHandler;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Consumes reservation, food-order, and payment notification events from RabbitMQ
 * and delegates idempotent persistence to NotificationService.
 */
@Component
@RabbitListener(
        queues = "${app.rabbitmq.notification-queue}",
        autoStartup = "${spring.rabbitmq.listener.simple.auto-startup:true}"
)
public class NotificationEventListener {

    private static final Logger log = LoggerFactory.getLogger(NotificationEventListener.class);

    private final NotificationService notificationService;

    public NotificationEventListener(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @RabbitHandler
    public void handleReservationConfirmed(ReservationConfirmedEvent event) {
        log.info("Received RabbitMQ ReservationConfirmedEvent eventId={} reservationId={} code={}",
                event.eventId(), event.reservationId(), event.reservationCode());
        notificationService.createFromReservationConfirmedEvent(event);
    }

    @RabbitHandler
    public void handleFoodOrderPlaced(FoodOrderPlacedEvent event) {
        log.info("Received RabbitMQ FoodOrderPlacedEvent eventId={} orderId={} code={}",
                event.eventId(), event.orderId(), event.orderCode());
        notificationService.createFromFoodOrderPlacedEvent(event);
    }

    @RabbitHandler
    public void handleFoodOrderStatusChanged(FoodOrderStatusChangedEvent event) {
        log.info("Received RabbitMQ FoodOrderStatusChangedEvent eventId={} orderId={} newStatus={}",
                event.eventId(), event.orderId(), event.newStatus());
        notificationService.createFromFoodOrderStatusChangedEvent(event);
    }

    @RabbitHandler
    public void handlePaymentConfirmed(PaymentConfirmedEvent event) {
        log.info("Received RabbitMQ PaymentConfirmedEvent eventId={} paymentId={} ref={}",
                event.eventId(), event.paymentId(), event.transactionReference());
        notificationService.createFromPaymentConfirmedEvent(event);
    }
}
