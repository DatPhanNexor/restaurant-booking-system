package com.restaurant.booking.order;

import org.springframework.ui.Model;

/**
 * Extension point allowing downstream modules (payment) to enrich the food order detail page
 * (payments list and paid status) without creating a cycle from order to payment.
 */
public interface OrderDetailContributor {

    /**
     * Contributes payment/downstream attributes to the order detail model.
     *
     * @return true if the order already has a confirmed payment blocking customer cancellation.
     */
    boolean contributeOrderDetail(Long orderId, Model model);
}
