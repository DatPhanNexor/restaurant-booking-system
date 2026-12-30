package com.restaurant.booking.messaging.internal;

import com.restaurant.booking.messaging.OutboxEvent;
import com.restaurant.booking.messaging.OutboxEventSpec;
import com.restaurant.booking.messaging.OutboxStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Relays persisted OutboxEvent records to RabbitMQ strictly after DB commit and on scheduled retries.
 * Isolates each individual outbox event into its own short REQUIRES_NEW transaction with PESSIMISTIC_WRITE
 * locking so RabbitMQ network waits never hold a DB connection or row locks across an entire batch.
 */
@Service
public class OutboxRelayService {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelayService.class);
    private static final int MAX_OUTBOX_RETRIES = 20;
    private static final int RELAY_BATCH_SIZE = 20;
    private static final long CONFIRM_TIMEOUT_SECONDS = 5L;

    private final OutboxEventRepository outboxEventRepository;
    private final RabbitTemplate rabbitTemplate;
    private final JsonMapper jsonMapper;
    private final Clock clock;
    private final TransactionTemplate requiresNewTx;
    private final String exchangeName;
    private final Map<String, OutboxEventSpec> specsByType;
    private final boolean relayEnabled;

    public OutboxRelayService(
            OutboxEventRepository outboxEventRepository,
            RabbitTemplate rabbitTemplate,
            JsonMapper jsonMapper,
            Clock clock,
            PlatformTransactionManager transactionManager,
            List<OutboxEventSpec> eventSpecs,
            @Value("${app.rabbitmq.exchange}") String exchangeName,
            @Value("${app.rabbitmq.outbox-relay-enabled:true}") boolean relayEnabled) {
        this.outboxEventRepository = outboxEventRepository;
        this.rabbitTemplate = rabbitTemplate;
        this.jsonMapper = jsonMapper;
        this.clock = clock;
        this.requiresNewTx = new TransactionTemplate(transactionManager);
        this.requiresNewTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.specsByType = eventSpecs.stream()
                .collect(Collectors.toUnmodifiableMap(OutboxEventSpec::eventType, Function.identity()));
        this.exchangeName = exchangeName;
        this.relayEnabled = relayEnabled;
    }

    public void publishOutboxEventSafely(Long outboxEventId) {
        if (!relayEnabled) {
            log.debug("Outbox relay disabled; keeping event id={} in PENDING state.", outboxEventId);
            return;
        }
        requiresNewTx.executeWithoutResult(status ->
                outboxEventRepository.findByIdForUpdate(outboxEventId).ifPresent(this::publishSingleEvent));
    }

    @Scheduled(fixedDelayString = "${app.rabbitmq.outbox-relay-delay-ms:10000}")
    public void relayPendingEvents() {
        if (!relayEnabled) {
            return;
        }
        List<Long> pendingIds = outboxEventRepository.findIdsByStatusOrderByCreatedAtAsc(
                OutboxStatus.PENDING, PageRequest.of(0, RELAY_BATCH_SIZE));
        for (Long eventId : pendingIds) {
            publishOutboxEventSafely(eventId);
        }
    }

    private void publishSingleEvent(OutboxEvent outboxEvent) {
        if (outboxEvent.getStatus() != OutboxStatus.PENDING) {
            return;
        }
        try {
            OutboxEventSpec spec = specsByType.get(outboxEvent.getEventType());
            if (spec == null) {
                throw new IllegalArgumentException("Unsupported outbox eventType=" + outboxEvent.getEventType());
            }

            Object payload = jsonMapper.readValue(outboxEvent.getPayload(), spec.payloadType());
            CorrelationData correlation = new CorrelationData(outboxEvent.getEventId());

            rabbitTemplate.convertAndSend(exchangeName, spec.routingKey(), payload, correlation);

            CorrelationData.Confirm confirm = correlation.getFuture().get(CONFIRM_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            if (confirm != null && !confirm.ack()) {
                throw new AmqpException("Broker NACKed eventId=" + outboxEvent.getEventId()
                        + " reason=" + confirm.reason());
            }
            if (correlation.getReturned() != null) {
                throw new AmqpException("Broker returned unroutable message eventId=" + outboxEvent.getEventId()
                        + " reply=" + correlation.getReturned().getReplyText());
            }

            outboxEvent.markPublished(LocalDateTime.now(clock));
            outboxEventRepository.save(outboxEvent);
            log.info("Published RabbitMQ event type={} eventId={} aggregateId={} routingKey={}",
                    outboxEvent.getEventType(), outboxEvent.getEventId(), outboxEvent.getAggregateId(), spec.routingKey());
        } catch (AmqpException ex) {
            recordFailure(outboxEvent, ex.getMessage());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            recordFailure(outboxEvent, "Interrupted waiting for broker confirm");
        } catch (Exception ex) {
            recordFailure(outboxEvent, ex.getMessage());
        }
    }

    private void recordFailure(OutboxEvent outboxEvent, String message) {
        outboxEvent.recordFailure(message, MAX_OUTBOX_RETRIES);
        outboxEventRepository.save(outboxEvent);
        log.warn("RabbitMQ publish deferred for type={} eventId={} aggregateId={} (attempt={}): {}",
                outboxEvent.getEventType(), outboxEvent.getEventId(), outboxEvent.getAggregateId(),
                outboxEvent.getRetryCount(), message);
    }
}
