package com.restaurant.booking.order.internal;

import com.restaurant.booking.order.FoodOrder;
import com.restaurant.booking.order.FoodOrderStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface FoodOrderRepository extends JpaRepository<FoodOrder, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT DISTINCT o FROM FoodOrder o
            JOIN FETCH o.reservation r
            JOIN FETCH r.diningTable t
            JOIN FETCH r.user u
            LEFT JOIN FETCH o.items i
            WHERE o.id = :id
            """)
    Optional<FoodOrder> findByIdForUpdate(@Param("id") Long id);

    Optional<FoodOrder> findByIdempotencyKey(String idempotencyKey);

    List<FoodOrder> findByReservationIdOrderByCreatedAtDesc(Long reservationId);

    @Query("""
            SELECT DISTINCT o FROM FoodOrder o
            JOIN FETCH o.reservation r
            JOIN FETCH r.diningTable t
            JOIN FETCH r.user u
            LEFT JOIN FETCH o.items i
            WHERE o.id = :id
            """)
    Optional<FoodOrder> findDetailById(@Param("id") Long id);

    @Query("""
            SELECT DISTINCT o FROM FoodOrder o
            JOIN FETCH o.reservation r
            JOIN FETCH r.diningTable t
            LEFT JOIN FETCH o.items i
            WHERE r.user.id = :userId
            ORDER BY o.createdAt DESC
            """)
    List<FoodOrder> findByCustomerIdWithDetails(@Param("userId") Long userId);

    @Query("""
            SELECT DISTINCT o FROM FoodOrder o
            JOIN FETCH o.reservation r
            JOIN FETCH r.diningTable t
            JOIN FETCH r.user u
            LEFT JOIN FETCH o.items i
            WHERE (:status IS NULL OR o.status = :status)
              AND (:orderCode IS NULL OR LOWER(o.orderCode) LIKE LOWER(CONCAT('%', :orderCode, '%')))
            ORDER BY o.createdAt DESC
            """)
    List<FoodOrder> findAllForAdmin(
            @Param("status") FoodOrderStatus status,
            @Param("orderCode") String orderCode);

    long countByStatus(FoodOrderStatus status);

    @Query("SELECT o.status, COUNT(o) FROM FoodOrder o GROUP BY o.status")
    List<Object[]> countGroupedByStatus();

    @Query("SELECT o.id FROM FoodOrder o ORDER BY o.createdAt DESC, o.id DESC")
    List<Long> findRecentOrderIds(Pageable pageable);

    @Query("""
            SELECT DISTINCT o FROM FoodOrder o
            JOIN FETCH o.reservation r
            JOIN FETCH r.diningTable t
            JOIN FETCH r.user u
            LEFT JOIN FETCH o.items i
            WHERE o.id IN :ids
            ORDER BY o.createdAt DESC, o.id DESC
            """)
    List<FoodOrder> findDetailsByIdIn(@Param("ids") Collection<Long> ids);
}
