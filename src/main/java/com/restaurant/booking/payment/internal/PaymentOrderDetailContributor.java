package com.restaurant.booking.payment.internal;

import com.restaurant.booking.order.OrderDetailContributor;
import com.restaurant.booking.payment.PaymentStatus;
import org.springframework.stereotype.Component;
import org.springframework.ui.Model;

@Component
public class PaymentOrderDetailContributor implements OrderDetailContributor {

    private final PaymentRepository paymentRepository;

    public PaymentOrderDetailContributor(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    @Override
    public boolean contributeOrderDetail(Long orderId, Model model) {
        model.addAttribute("payments", paymentRepository.findByFoodOrderIdOrderByCreatedAtDesc(orderId));
        return paymentRepository.existsByFoodOrderIdAndStatus(orderId, PaymentStatus.PAID);
    }
}
