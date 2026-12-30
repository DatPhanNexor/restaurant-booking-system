package com.restaurant.booking.diningtable;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

/**
 * Dependency-inversion port queried by DiningTableService to check slot occupancy and
 * upcoming active bookings without creating a circular dependency on the reservation module.
 */
public interface TableReservationLookup {

    Set<Long> findBookedTableIdsForSlot(LocalDate date, LocalTime startTime, LocalTime endTime);

    boolean existsUpcomingActiveForTable(Long tableId, LocalDate fromDate);

    Integer findMaxActiveGuestCountForTable(Long tableId, LocalDate fromDate);
}
