package com.restaurant.booking.reservation.internal;

import com.restaurant.booking.messaging.OutboxEventSpec;
import com.restaurant.booking.reservation.ReservationConfirmedEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ReservationMessagingConfig {

    @Bean
    public OutboxEventSpec reservationConfirmedOutboxSpec(
            @Value("${app.rabbitmq.routing-key:reservation.confirmed}") String routingKey) {
        return new OutboxEventSpec(
                ReservationConfirmedEvent.EVENT_TYPE,
                routingKey,
                ReservationConfirmedEvent.class
        );
    }
}
