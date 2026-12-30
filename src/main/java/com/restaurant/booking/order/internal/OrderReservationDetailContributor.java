package com.restaurant.booking.order.internal;

import com.restaurant.booking.order.FoodOrderService;
import com.restaurant.booking.reservation.ReservationDetailContributor;
import org.springframework.stereotype.Component;
import org.springframework.ui.Model;

@Component
public class OrderReservationDetailContributor implements ReservationDetailContributor {

    private final FoodOrderService foodOrderService;

    public OrderReservationDetailContributor(FoodOrderService foodOrderService) {
        this.foodOrderService = foodOrderService;
    }

    @Override
    public void contributeReservationDetail(Long reservationId, Model model) {
        model.addAttribute("linkedOrders", foodOrderService.getOrdersForReservation(reservationId));
    }
}
