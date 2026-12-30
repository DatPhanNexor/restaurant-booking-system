package com.restaurant.booking.messaging.internal;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

@Configuration
public class RabbitMqConfig {

    public static final String DLQ_ROUTING_KEY = "reservation.confirmed.dlq";

    @Value("${app.rabbitmq.exchange}")
    private String reservationExchangeName;

    @Value("${app.rabbitmq.notification-queue}")
    private String notificationQueueName;

    @Value("${app.rabbitmq.routing-key}")
    private String reservationConfirmedRoutingKey;

    @Value("${app.rabbitmq.order-placed-routing-key:order.placed}")
    private String orderPlacedRoutingKey;

    @Value("${app.rabbitmq.order-status-routing-key:order.status.changed}")
    private String orderStatusRoutingKey;

    @Value("${app.rabbitmq.payment-confirmed-routing-key:payment.confirmed}")
    private String paymentConfirmedRoutingKey;

    @Value("${app.rabbitmq.dlx}")
    private String deadLetterExchangeName;

    @Value("${app.rabbitmq.dlq}")
    private String deadLetterQueueName;

    @Bean
    public DirectExchange reservationExchange() {
        return new DirectExchange(reservationExchangeName, true, false);
    }

    @Bean
    public DirectExchange reservationDeadLetterExchange() {
        return new DirectExchange(deadLetterExchangeName, true, false);
    }

    @Bean
    public Queue reservationNotificationQueue() {
        return QueueBuilder.durable(notificationQueueName)
                .withArgument("x-dead-letter-exchange", deadLetterExchangeName)
                .withArgument("x-dead-letter-routing-key", DLQ_ROUTING_KEY)
                .build();
    }

    @Bean
    public Queue reservationDeadLetterQueue() {
        return QueueBuilder.durable(deadLetterQueueName).build();
    }

    @Bean
    public Binding reservationNotificationBinding(
            Queue reservationNotificationQueue,
            DirectExchange reservationExchange) {
        return BindingBuilder.bind(reservationNotificationQueue)
                .to(reservationExchange)
                .with(reservationConfirmedRoutingKey);
    }

    @Bean
    public Binding orderPlacedNotificationBinding(
            Queue reservationNotificationQueue,
            DirectExchange reservationExchange) {
        return BindingBuilder.bind(reservationNotificationQueue)
                .to(reservationExchange)
                .with(orderPlacedRoutingKey);
    }

    @Bean
    public Binding orderStatusNotificationBinding(
            Queue reservationNotificationQueue,
            DirectExchange reservationExchange) {
        return BindingBuilder.bind(reservationNotificationQueue)
                .to(reservationExchange)
                .with(orderStatusRoutingKey);
    }

    @Bean
    public Binding paymentConfirmedNotificationBinding(
            Queue reservationNotificationQueue,
            DirectExchange reservationExchange) {
        return BindingBuilder.bind(reservationNotificationQueue)
                .to(reservationExchange)
                .with(paymentConfirmedRoutingKey);
    }

    @Bean
    public Binding reservationDeadLetterBinding(
            Queue reservationDeadLetterQueue,
            DirectExchange reservationDeadLetterExchange) {
        return BindingBuilder.bind(reservationDeadLetterQueue)
                .to(reservationDeadLetterExchange)
                .with(DLQ_ROUTING_KEY);
    }

    @Bean
    public MessageConverter rabbitMessageConverter(JsonMapper jsonMapper) {
        return new JacksonJsonMessageConverter(jsonMapper);
    }
}
