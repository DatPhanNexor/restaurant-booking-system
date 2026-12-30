package com.restaurant.booking.payment.internal;

import com.restaurant.booking.payment.Payment;
import com.restaurant.booking.payment.PaymentMethod;
import com.restaurant.booking.payment.PaymentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    @Query("""
            SELECT p FROM Payment p
            JOIN FETCH p.foodOrder o
            JOIN FETCH o.reservation r
            JOIN FETCH r.diningTable t
            JOIN FETCH r.user u
            WHERE p.transactionReference = :ref
            """)
    Optional<Payment> findByTransactionReferenceWithDetails(@Param("ref") String transactionReference);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT p FROM Payment p
            JOIN FETCH p.foodOrder o
            JOIN FETCH o.reservation r
            JOIN FETCH r.diningTable t
            JOIN FETCH r.user u
            WHERE p.transactionReference = :ref
            """)
    Optional<Payment> findByTransactionReferenceForUpdate(@Param("ref") String transactionReference);

    @Query("""
            SELECT p FROM Payment p
            JOIN FETCH p.foodOrder o
            JOIN FETCH o.reservation r
            JOIN FETCH r.diningTable t
            JOIN FETCH r.user u
            WHERE p.id = :id
            """)
    Optional<Payment> findDetailById(@Param("id") Long id);

    List<Payment> findByFoodOrderIdOrderByCreatedAtDesc(Long foodOrderId);

    boolean existsByFoodOrderIdAndStatus(Long foodOrderId, PaymentStatus status);

    @Query("""
            SELECT COUNT(p) > 0 FROM Payment p
            WHERE p.foodOrder.reservation.id = :reservationId
              AND p.status = :status
            """)
    boolean existsByReservationIdAndStatus(
            @Param("reservationId") Long reservationId,
            @Param("status") PaymentStatus status);

    @Query("""
            SELECT p FROM Payment p
            JOIN FETCH p.foodOrder o
            JOIN FETCH o.reservation r
            JOIN FETCH r.diningTable t
            WHERE r.user.id = :userId
            ORDER BY p.createdAt DESC
            """)
    List<Payment> findByCustomerIdWithDetails(@Param("userId") Long userId);

    @Query("""
            SELECT p FROM Payment p
            JOIN FETCH p.foodOrder o
            JOIN FETCH o.reservation r
            JOIN FETCH r.diningTable t
            JOIN FETCH r.user u
            WHERE (:status IS NULL OR p.status = :status)
              AND (:method IS NULL OR p.paymentMethod = :method)
              AND (:keyword IS NULL
                   OR LOWER(p.transactionReference) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(o.orderCode) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(u.email) LIKE LOWER(CONCAT('%', :keyword, '%')))
            ORDER BY p.createdAt DESC
            """)
    List<Payment> findAllForAdmin(
            @Param("status") PaymentStatus status,
            @Param("method") PaymentMethod method,
            @Param("keyword") String keyword);

    @Query("SELECT p.foodOrder.id FROM Payment p WHERE p.transactionReference = :ref")
    Optional<Long> findFoodOrderIdByTransactionReference(@Param("ref") String transactionReference);

    @Query("SELECT p.status, COUNT(p) FROM Payment p GROUP BY p.status")
    List<Object[]> countGroupedByStatus();

    long countByStatus(PaymentStatus status);
}
