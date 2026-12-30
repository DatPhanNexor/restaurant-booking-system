package com.restaurant.booking.notification.internal;

import com.restaurant.booking.notification.Notification;
import com.restaurant.booking.notification.NotificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    boolean existsByEventId(String eventId);

    List<Notification> findByUserIdOrderByCreatedAtDesc(Long userId);

    long countByUserIdAndStatus(Long userId, NotificationStatus status);

    Optional<Notification> findByIdAndUserId(Long id, Long userId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Notification n
            SET n.status = :readStatus, n.readAt = :readAt
            WHERE n.user.id = :userId AND n.status = :unreadStatus
            """)
    int markAllReadForUser(
            @Param("userId") Long userId,
            @Param("unreadStatus") NotificationStatus unreadStatus,
            @Param("readStatus") NotificationStatus readStatus,
            @Param("readAt") LocalDateTime readAt);
}
