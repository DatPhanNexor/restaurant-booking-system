package com.restaurant.booking.reservation.internal;

import com.restaurant.booking.diningtable.TableReservationLookup;
import com.restaurant.booking.reservation.ReservationStatus;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

@Component
public class ReservationTableLookupAdapter implements TableReservationLookup {

    private final ReservationRepository reservationRepository;

    public ReservationTableLookupAdapter(ReservationRepository reservationRepository) {
        this.reservationRepository = reservationRepository;
    }

    @Override
    public Set<Long> findBookedTableIdsForSlot(LocalDate date, LocalTime startTime, LocalTime endTime) {
        return reservationRepository.findBookedTableIdsForSlot(
                date, startTime, endTime, ReservationStatus.ACTIVE_STATUSES);
    }

    @Override
    public boolean existsUpcomingActiveForTable(Long tableId, LocalDate fromDate) {
        return reservationRepository.existsUpcomingActiveForTable(
                tableId, fromDate, ReservationStatus.ACTIVE_STATUSES);
    }

    @Override
    public Integer findMaxActiveGuestCountForTable(Long tableId, LocalDate fromDate) {
        return reservationRepository.findMaxActiveGuestCountForTable(
                tableId, fromDate, ReservationStatus.ACTIVE_STATUSES);
    }
}
