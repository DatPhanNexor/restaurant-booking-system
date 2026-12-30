package com.restaurant.booking.messaging;

import com.restaurant.booking.messaging.internal.OutboxEventRepository;
import com.restaurant.booking.messaging.internal.OutboxRelayService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.databind.json.JsonMapper;

/**
 * Public Transactional Outbox facade allowing business modules to stage domain events
 * atomically inside their MySQL transactions and trigger RabbitMQ relay strictly after commit.
 */
@Service
public class OutboxService {

    private final OutboxEventRepository outboxEventRepository;
    private final OutboxRelayService outboxRelayService;
    private final JsonMapper jsonMapper;

    public OutboxService(
            OutboxEventRepository outboxEventRepository,
            OutboxRelayService outboxRelayService,
            JsonMapper jsonMapper) {
        this.outboxEventRepository = outboxEventRepository;
        this.outboxRelayService = outboxRelayService;
        this.jsonMapper = jsonMapper;
    }

    public OutboxEvent stage(String eventId, String eventType, Long aggregateId, Object eventPayload) {
        String payloadJson = jsonMapper.writeValueAsString(eventPayload);
        OutboxEvent outboxEvent = outboxEventRepository.save(new OutboxEvent(
                eventId, eventType, aggregateId, payloadJson
        ));

        Long outboxId = outboxEvent.getId();
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    outboxRelayService.publishOutboxEventSafely(outboxId);
                }
            });
        } else {
            outboxRelayService.publishOutboxEventSafely(outboxId);
        }
        return outboxEvent;
    }

    @Transactional(readOnly = true)
    public long countPending() {
        return outboxEventRepository.countByStatus(OutboxStatus.PENDING);
    }
}
