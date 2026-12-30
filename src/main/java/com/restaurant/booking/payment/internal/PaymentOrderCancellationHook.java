package com.restaurant.booking.payment.internal;

import com.restaurant.booking.order.OrderCancellationHook;
import com.restaurant.booking.payment.PaymentStatus;
import com.restaurant.booking.shared.exception.BusinessRuleException;
import org.springframework.stereotype.Component;

@Component
public class PaymentOrderCancellationHook implements OrderCancellationHook {

    private final PaymentRepository paymentRepository;

    public PaymentOrderCancellationHook(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    @Override
    public void validateOrderCancellation(Long orderId, String orderCode, boolean byAdmin) {
        if (paymentRepository.existsByFoodOrderIdAndStatus(orderId, PaymentStatus.PAID)) {
            if (byAdmin) {
                throw new BusinessRuleException(
                        "Không thể hủy đơn món #" + orderCode
                                + " vì giao dịch đã ở trạng thái Đã thanh toán (hệ thống demo chưa tích hợp hoàn tiền tự động).");
            }
            throw new BusinessRuleException(
                    "Đơn đặt món #" + orderCode
                            + " đã được thanh toán thành công nên không thể tự hủy trực tuyến (hệ thống demo chưa hỗ trợ hoàn tiền tự động).");
        }
    }
}
