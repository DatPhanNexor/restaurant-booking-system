package com.restaurant.booking.reservation.internal;

import com.restaurant.booking.auth.ProfileStatsContributor;
import com.restaurant.booking.reservation.ReservationService;
import org.springframework.stereotype.Component;
import org.springframework.ui.Model;

@Component
public class ReservationProfileStatsContributor implements ProfileStatsContributor {

    private final ReservationService reservationService;

    public ReservationProfileStatsContributor(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @Override
    public void contributeProfileStats(Long userId, Model model) {
        model.addAttribute("reservationCount", reservationService.getCustomerReservations(userId).size());
    }
}
