package com.restaurant.booking.order.internal;

import com.restaurant.booking.messaging.OutboxEventSpec;
import com.restaurant.booking.order.FoodOrderPlacedEvent;
import com.restaurant.booking.order.FoodOrderStatusChangedEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OrderMessagingConfig {

    @Bean
    public OutboxEventSpec foodOrderPlacedOutboxSpec(
            @Value("${app.rabbitmq.order-placed-routing-key:order.placed}") String routingKey) {
        return new OutboxEventSpec(
                FoodOrderPlacedEvent.EVENT_TYPE,
                routingKey,
                FoodOrderPlacedEvent.class
        );
    }

    @Bean
    public OutboxEventSpec foodOrderStatusChangedOutboxSpec(
            @Value("${app.rabbitmq.order-status-routing-key:order.status.changed}") String routingKey) {
        return new OutboxEventSpec(
                FoodOrderStatusChangedEvent.EVENT_TYPE,
                routingKey,
                FoodOrderStatusChangedEvent.class
        );
    }
}
