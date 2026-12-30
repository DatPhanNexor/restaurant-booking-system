package com.restaurant.booking.diningtable.internal;

import com.restaurant.booking.diningtable.DiningTable;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DiningTableRepository extends JpaRepository<DiningTable, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM DiningTable t JOIN FETCH t.restaurant WHERE t.id = :id")
    Optional<DiningTable> findByIdForUpdate(@Param("id") Long id);

    List<DiningTable> findByActiveTrueOrderByZoneAscTableCodeAsc();

    List<DiningTable> findAllByOrderByZoneAscTableCodeAsc();

    long countByActiveTrue();

    boolean existsByTableCodeIgnoreCase(String tableCode);

    boolean existsByTableCodeIgnoreCaseAndIdNot(String tableCode, Long id);
}
