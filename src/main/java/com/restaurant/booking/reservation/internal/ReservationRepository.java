package com.restaurant.booking.reservation.internal;

import com.restaurant.booking.reservation.Reservation;
import com.restaurant.booking.reservation.ReservationStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT r FROM Reservation r
            JOIN FETCH r.diningTable
            JOIN FETCH r.user
            WHERE r.id = :id
            """)
    Optional<Reservation> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            SELECT r FROM Reservation r
            WHERE r.diningTable.id = :tableId
              AND r.reservationDate = :date
              AND r.status IN :activeStatuses
              AND r.startTime < :endTime
              AND r.endTime > :startTime
            """)
    List<Reservation> findOverlappingActiveReservations(
            @Param("tableId") Long tableId,
            @Param("date") LocalDate date,
            @Param("startTime") LocalTime startTime,
            @Param("endTime") LocalTime endTime,
            @Param("activeStatuses") Collection<ReservationStatus> activeStatuses);

    @Query("""
            SELECT DISTINCT r.diningTable.id FROM Reservation r
            WHERE r.reservationDate = :date
              AND r.status IN :activeStatuses
              AND r.startTime < :endTime
              AND r.endTime > :startTime
            """)
    Set<Long> findBookedTableIdsForSlot(
            @Param("date") LocalDate date,
            @Param("startTime") LocalTime startTime,
            @Param("endTime") LocalTime endTime,
            @Param("activeStatuses") Collection<ReservationStatus> activeStatuses);

    @Query("""
            SELECT r FROM Reservation r
            JOIN FETCH r.diningTable
            WHERE r.user.id = :userId
            ORDER BY r.reservationDate DESC, r.startTime DESC, r.createdAt DESC
            """)
    List<Reservation> findByUserIdWithTable(@Param("userId") Long userId);

    @Query("""
            SELECT r FROM Reservation r
            JOIN FETCH r.diningTable
            JOIN FETCH r.user
            WHERE r.id = :id
            """)
    Optional<Reservation> findDetailById(@Param("id") Long id);

    @Query("""
            SELECT r FROM Reservation r
            JOIN FETCH r.diningTable
            JOIN FETCH r.user
            WHERE (:status IS NULL OR r.status = :status)
              AND (:keyword IS NULL OR LOWER(r.reservationCode) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(r.user.fullName) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(r.user.email) LIKE LOWER(CONCAT('%', :keyword, '%')))
            ORDER BY r.reservationDate DESC, r.startTime DESC, r.createdAt DESC
            """)
    List<Reservation> findAllForAdmin(
            @Param("status") ReservationStatus status,
            @Param("keyword") String keyword);

    @Query("""
            SELECT r FROM Reservation r
            JOIN FETCH r.diningTable
            JOIN FETCH r.user
            ORDER BY r.createdAt DESC, r.id DESC
            """)
    List<Reservation> findRecentWithDetails(Pageable pageable);

    @Query("""
            SELECT COUNT(r) > 0 FROM Reservation r
            WHERE r.diningTable.id = :tableId
              AND r.reservationDate >= :fromDate
              AND r.status IN :activeStatuses
            """)
    boolean existsUpcomingActiveForTable(
            @Param("tableId") Long tableId,
            @Param("fromDate") LocalDate fromDate,
            @Param("activeStatuses") Collection<ReservationStatus> activeStatuses);

    @Query("""
            SELECT MAX(r.guestCount) FROM Reservation r
            WHERE r.diningTable.id = :tableId
              AND r.reservationDate >= :fromDate
              AND r.status IN :activeStatuses
            """)
    Integer findMaxActiveGuestCountForTable(
            @Param("tableId") Long tableId,
            @Param("fromDate") LocalDate fromDate,
            @Param("activeStatuses") Collection<ReservationStatus> activeStatuses);

    long countByStatus(ReservationStatus status);

    @Query("SELECT r.status, COUNT(r) FROM Reservation r GROUP BY r.status")
    List<Object[]> countGroupedByStatus();

    long countByReservationDate(LocalDate date);
}
