package com.restaurant.booking.messaging.internal;

import com.restaurant.booking.messaging.OutboxEvent;
import com.restaurant.booking.messaging.OutboxStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM OutboxEvent o WHERE o.id = :id")
    Optional<OutboxEvent> findByIdForUpdate(@Param("id") Long id);

    @Query("SELECT o.id FROM OutboxEvent o WHERE o.status = :status ORDER BY o.createdAt ASC, o.id ASC")
    List<Long> findIdsByStatusOrderByCreatedAtAsc(@Param("status") OutboxStatus status, Pageable pageable);

    long countByStatus(OutboxStatus status);
}
