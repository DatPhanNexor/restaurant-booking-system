package com.restaurant.booking.reservation;

import org.springframework.ui.Model;

/**
 * Extension point allowing downstream modules (e.g., order) to enrich the reservation detail view
 * (such as linked food orders) without introducing a cycle back from reservation.
 */
public interface ReservationDetailContributor {

    void contributeReservationDetail(Long reservationId, Model model);
}
