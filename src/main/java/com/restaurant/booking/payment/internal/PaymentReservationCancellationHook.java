package com.restaurant.booking.payment.internal;

import com.restaurant.booking.payment.PaymentStatus;
import com.restaurant.booking.reservation.ReservationCancellationHook;
import com.restaurant.booking.shared.exception.BusinessRuleException;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(10)
public class PaymentReservationCancellationHook implements ReservationCancellationHook {

    private final PaymentRepository paymentRepository;

    public PaymentReservationCancellationHook(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    @Override
    public void validateCancellation(Long reservationId, boolean byAdmin) {
        if (paymentRepository.existsByReservationIdAndStatus(reservationId, PaymentStatus.PAID)) {
            throw new BusinessRuleException(
                    "Không thể hủy đơn đặt bàn vì đã có đơn đặt món được thanh toán thành công (hệ thống demo chưa tích hợp hoàn tiền tự động).");
        }
    }
}
