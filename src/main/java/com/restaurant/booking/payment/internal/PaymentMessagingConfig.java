package com.restaurant.booking.payment.internal;

import com.restaurant.booking.messaging.OutboxEventSpec;
import com.restaurant.booking.payment.PaymentConfirmedEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class PaymentMessagingConfig {

    @Bean
    public OutboxEventSpec paymentConfirmedOutboxSpec(
            @Value("${app.rabbitmq.payment-confirmed-routing-key:payment.confirmed}") String routingKey) {
        return new OutboxEventSpec(
                PaymentConfirmedEvent.EVENT_TYPE,
                routingKey,
                PaymentConfirmedEvent.class
        );
    }
}
