package com.restaurant.booking.payment;

import com.restaurant.booking.messaging.OutboxService;
import com.restaurant.booking.order.FoodOrder;
import com.restaurant.booking.order.FoodOrderItem;
import com.restaurant.booking.order.FoodOrderService;
import com.restaurant.booking.order.FoodOrderStatus;
import com.restaurant.booking.payment.dto.VnpayCheckoutResult;
import com.restaurant.booking.payment.dto.VnpayIpnResponse;
import com.restaurant.booking.payment.dto.VnpayReturnView;
import com.restaurant.booking.payment.internal.PaymentRepository;
import com.restaurant.booking.shared.exception.BusinessRuleException;
import com.restaurant.booking.shared.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Authoritative payment service for food orders (Pay at Restaurant and VNPay Sandbox).
 */
@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);
    private static final DateTimeFormatter REF_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final PaymentRepository paymentRepository;
    private final FoodOrderService foodOrderService;
    private final VnpayProperties vnpayProperties;
    private final VnpayClient vnpayClient;
    private final OutboxService outboxService;
    private final Clock clock;

    public PaymentService(
            PaymentRepository paymentRepository,
            FoodOrderService foodOrderService,
            VnpayProperties vnpayProperties,
            VnpayClient vnpayClient,
            OutboxService outboxService,
            Clock clock) {
        this.paymentRepository = paymentRepository;
        this.foodOrderService = foodOrderService;
        this.vnpayProperties = vnpayProperties;
        this.vnpayClient = vnpayClient;
        this.outboxService = outboxService;
        this.clock = clock;
    }

    public boolean isVnpaySandboxConfigured() {
        return vnpayProperties.isConfigured();
    }

    public int getVnpayExpireMinutes() {
        return vnpayProperties.getExpireMinutes();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Payment initiatePayAtRestaurant(Long authenticatedUserId, Long foodOrderId) {
        FoodOrder order = loadEligibleOrderForPayment(authenticatedUserId, foodOrderId);
        BigDecimal authoritativeAmount = verifyServerSideOrderAmount(order);

        List<Payment> existing = paymentRepository.findByFoodOrderIdOrderByCreatedAtDesc(order.getId());
        for (Payment p : existing) {
            if (p.getPaymentMethod() == PaymentMethod.PAY_AT_RESTAURANT && p.getStatus() == PaymentStatus.PENDING) {
                return p;
            }
        }

        String ref = generateTransactionReference(LocalDateTime.now(clock));
        Payment payment = new Payment(order, ref, authoritativeAmount, "VND", PaymentMethod.PAY_AT_RESTAURANT);
        Payment saved = paymentRepository.saveAndFlush(payment);
        log.info("Created PAY_AT_RESTAURANT payment id={} ref={} orderCode={} amount={}",
                saved.getId(), saved.getTransactionReference(), order.getOrderCode(), saved.getAmount());
        return saved;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public VnpayCheckoutResult initiateVnpaySandbox(
            Long authenticatedUserId,
            Long foodOrderId,
            String clientIp,
            Locale locale) {
        if (!vnpayProperties.isConfigured()) {
            throw new BusinessRuleException(
                    "Cổng thanh toán VNPay Sandbox hiện chưa được cấu hình thông tin merchant cục bộ. "
                            + "Vui lòng chọn 'Thanh toán tại nhà hàng' hoặc cấu hình biến môi trường VNPAY_* trong tệp .env cục bộ.");
        }

        FoodOrder order = loadEligibleOrderForPayment(authenticatedUserId, foodOrderId);
        BigDecimal authoritativeAmount = verifyServerSideOrderAmount(order);

        List<Payment> existing = paymentRepository.findByFoodOrderIdOrderByCreatedAtDesc(order.getId());
        for (Payment p : existing) {
            if (p.getPaymentMethod() == PaymentMethod.VNPAY_SANDBOX && p.getStatus() == PaymentStatus.PENDING) {
                p.markCancelled("SUPERSEDED");
                paymentRepository.save(p);
            }
        }

        LocalDateTime now = LocalDateTime.now(clock);
        String ref = generateTransactionReference(now);
        Payment payment = new Payment(order, ref, authoritativeAmount, "VND", PaymentMethod.VNPAY_SANDBOX);
        Payment saved = paymentRepository.saveAndFlush(payment);

        String redirectUrl = vnpayClient.buildPaymentUrl(saved, clientIp, locale, now);
        log.info("Initiated VNPay sandbox payment id={} ref={} orderCode={} amount={}",
                saved.getId(), saved.getTransactionReference(), order.getOrderCode(), saved.getAmount());
        return new VnpayCheckoutResult(saved, redirectUrl);
    }

    @Transactional(readOnly = true)
    public VnpayReturnView handleVnpayReturn(Map<String, String> queryParams) {
        boolean signatureValid = vnpayClient.verifySignature(queryParams);
        String txnRef = queryParams != null ? queryParams.get("vnp_TxnRef") : null;
        String responseCode = queryParams != null ? queryParams.get("vnp_ResponseCode") : null;
        String tmnCode = queryParams != null ? queryParams.get("vnp_TmnCode") : null;

        if (!signatureValid || !StringUtils.hasText(txnRef)) {
            return new VnpayReturnView(false, null, responseCode, "payment.return.invalid_signature");
        }
        if (StringUtils.hasText(vnpayProperties.getTmnCode())
                && !vnpayProperties.getTmnCode().equals(tmnCode)) {
            return new VnpayReturnView(false, null, responseCode, "payment.return.invalid_signature");
        }

        Payment payment = paymentRepository.findByTransactionReferenceWithDetails(txnRef).orElse(null);
        if (payment == null) {
            return new VnpayReturnView(false, null, responseCode, "payment.return.not_found");
        }

        Long vnpAmount = vnpayClient.parseVnpayAmount(queryParams.get("vnp_Amount"));
        long expectedVnpAmount = vnpayClient.toVnpayAmount(payment.getAmount());
        if (vnpAmount == null || vnpAmount != expectedVnpAmount) {
            return new VnpayReturnView(false, payment, responseCode, "payment.return.invalid_amount");
        }

        String hintKey;
        if (payment.getStatus() == PaymentStatus.PAID) {
            hintKey = "payment.return.confirmed_paid";
        } else if ("00".equals(responseCode)) {
            hintKey = "payment.return.awaiting_ipn";
        } else if ("24".equals(responseCode)) {
            hintKey = "payment.return.cancelled";
        } else {
            hintKey = "payment.return.failed";
        }
        return new VnpayReturnView(true, payment, responseCode, hintKey);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public VnpayIpnResponse processVnpayIpn(Map<String, String> queryParams) {
        if (!vnpayClient.verifySignature(queryParams)) {
            log.warn("Rejected VNPay IPN with invalid HMAC-SHA512 signature.");
            return VnpayIpnResponse.invalidSignature();
        }

        String tmnCode = queryParams.get("vnp_TmnCode");
        if (!StringUtils.hasText(tmnCode) || !tmnCode.equals(vnpayProperties.getTmnCode())) {
            log.warn("Rejected VNPay IPN with mismatched vnp_TmnCode.");
            return VnpayIpnResponse.invalidSignature();
        }

        String txnRef = queryParams.get("vnp_TxnRef");
        if (!StringUtils.hasText(txnRef)) {
            return VnpayIpnResponse.orderNotFound();
        }

        // Enforce strict deadlock-free lock order (FoodOrder -> Payment) across all payment & cancellation flows
        Long foodOrderId = paymentRepository.findFoodOrderIdByTransactionReference(txnRef).orElse(null);
        if (foodOrderId == null) {
            log.warn("VNPay IPN transaction reference not found: ref={}", txnRef);
            return VnpayIpnResponse.orderNotFound();
        }
        FoodOrder lockedOrder = foodOrderService.lockOrderById(foodOrderId);

        Payment payment = paymentRepository.findByTransactionReferenceForUpdate(txnRef).orElse(null);
        if (payment == null) {
            log.warn("VNPay IPN transaction reference not found under lock: ref={}", txnRef);
            return VnpayIpnResponse.orderNotFound();
        }

        String currCode = queryParams.get("vnp_CurrCode");
        if (StringUtils.hasText(currCode) && !"VND".equalsIgnoreCase(currCode.trim())) {
            log.warn("VNPay IPN rejected due to unsupported currency={} ref={}", currCode, txnRef);
            return VnpayIpnResponse.invalidAmount();
        }

        Long vnpAmount = vnpayClient.parseVnpayAmount(queryParams.get("vnp_Amount"));
        long expectedVnpAmount = vnpayClient.toVnpayAmount(payment.getAmount());
        if (vnpAmount == null || vnpAmount != expectedVnpAmount) {
            log.warn("VNPay IPN amount mismatch ref={} expected={} received={}", txnRef, expectedVnpAmount, vnpAmount);
            return VnpayIpnResponse.invalidAmount();
        }

        if (payment.getStatus() != PaymentStatus.PENDING) {
            log.info("Idempotent VNPay IPN ignored for already-finalized payment ref={} status={}",
                    txnRef, payment.getStatus());
            return VnpayIpnResponse.alreadyConfirmed();
        }

        String responseCode = queryParams.get("vnp_ResponseCode");
        String transactionStatus = queryParams.get("vnp_TransactionStatus");
        String txnNo = queryParams.get("vnp_TransactionNo");
        String bankCode = queryParams.get("vnp_BankCode");

        boolean gatewaySuccess = "00".equals(responseCode)
                && (!StringUtils.hasText(transactionStatus) || "00".equals(transactionStatus));

        if (gatewaySuccess) {
            if (lockedOrder.getStatus() == FoodOrderStatus.CANCELLED) {
                log.warn("Rejecting VNPay IPN PAID transition for already-CANCELLED order id={} ref={}",
                        lockedOrder.getId(), txnRef);
                payment.markFailed(txnNo, "ORDER_CANCELLED", bankCode);
                paymentRepository.saveAndFlush(payment);
                return VnpayIpnResponse.alreadyConfirmed();
            }
            if (paymentRepository.existsByFoodOrderIdAndStatus(lockedOrder.getId(), PaymentStatus.PAID)) {
                log.warn("Order id={} already has another PAID payment; rejecting duplicate PAID on ref={}",
                        lockedOrder.getId(), txnRef);
                return VnpayIpnResponse.alreadyConfirmed();
            }

            LocalDateTime paidAt = LocalDateTime.now(clock);
            payment.markPaid(txnNo, responseCode, bankCode, paidAt);
            Payment saved = paymentRepository.saveAndFlush(payment);
            stagePaymentConfirmed(saved);
            log.info("Confirmed VNPay IPN payment PAID id={} ref={} orderCode={} txnNo={}",
                    saved.getId(), saved.getTransactionReference(), lockedOrder.getOrderCode(), txnNo);
            return VnpayIpnResponse.confirmSuccess();
        }

        if ("24".equals(responseCode)) {
            payment.markCancelled(responseCode);
            paymentRepository.saveAndFlush(payment);
            log.info("Recorded VNPay IPN payment CANCELLED ref={} responseCode={}", txnRef, responseCode);
            return VnpayIpnResponse.confirmSuccess();
        }

        payment.markFailed(txnNo, responseCode, bankCode);
        paymentRepository.saveAndFlush(payment);
        log.info("Recorded VNPay IPN payment FAILED ref={} responseCode={}", txnRef, responseCode);
        return VnpayIpnResponse.confirmSuccess();
    }

    @Transactional(readOnly = true)
    public List<Payment> getCustomerPayments(Long userId) {
        return paymentRepository.findByCustomerIdWithDetails(userId);
    }

    @Transactional(readOnly = true)
    public List<Payment> getPaymentsForOrder(Long foodOrderId) {
        return paymentRepository.findByFoodOrderIdOrderByCreatedAtDesc(foodOrderId);
    }

    @Transactional(readOnly = true)
    public boolean hasPaidPaymentForOrder(Long foodOrderId) {
        return paymentRepository.existsByFoodOrderIdAndStatus(foodOrderId, PaymentStatus.PAID);
    }

    @Transactional(readOnly = true)
    public boolean hasPaidPaymentForReservation(Long reservationId) {
        return paymentRepository.existsByReservationIdAndStatus(reservationId, PaymentStatus.PAID);
    }

    @Transactional(readOnly = true)
    public Payment getPaymentDetailForUser(Long paymentId, Long authenticatedUserId, boolean isAdmin) {
        Payment payment = paymentRepository.findDetailById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy giao dịch thanh toán."));
        if (!isAdmin && !payment.getFoodOrder().getReservation().getUser().getId().equals(authenticatedUserId)) {
            throw new AccessDeniedException("Bạn không có quyền truy cập giao dịch thanh toán này.");
        }
        return payment;
    }

    @Transactional(readOnly = true)
    public List<Payment> getAllPaymentsForAdmin(PaymentStatus status, PaymentMethod method, String keyword) {
        String cleanKeyword = StringUtils.hasText(keyword) ? keyword.trim() : null;
        return paymentRepository.findAllForAdmin(status, method, cleanKeyword);
    }

    @Transactional(readOnly = true)
    public long countByStatus(PaymentStatus status) {
        return paymentRepository.countByStatus(status);
    }

    @Transactional(readOnly = true)
    public Map<PaymentStatus, Long> countAllByStatus() {
        Map<PaymentStatus, Long> counts = new EnumMap<>(PaymentStatus.class);
        for (Object[] row : paymentRepository.countGroupedByStatus()) {
            counts.put((PaymentStatus) row[0], ((Number) row[1]).longValue());
        }
        return counts;
    }

    private void stagePaymentConfirmed(Payment payment) {
        String eventId = UUID.randomUUID().toString();
        FoodOrder order = payment.getFoodOrder();
        PaymentConfirmedEvent event = new PaymentConfirmedEvent(
                eventId,
                PaymentConfirmedEvent.CURRENT_VERSION,
                payment.getId(),
                payment.getTransactionReference(),
                order.getId(),
                order.getOrderCode(),
                order.getReservation().getId(),
                order.getReservation().getReservationCode(),
                order.getReservation().getUser().getId(),
                payment.getAmount(),
                payment.getCurrency(),
                payment.getPaymentMethod().name(),
                payment.getPaidAt() != null ? payment.getPaidAt() : LocalDateTime.now(clock)
        );
        outboxService.stage(eventId, PaymentConfirmedEvent.EVENT_TYPE, payment.getId(), event);
    }

    private FoodOrder loadEligibleOrderForPayment(Long authenticatedUserId, Long foodOrderId) {
        if (authenticatedUserId == null) {
            throw new AccessDeniedException("Vui lòng đăng nhập để thanh toán đơn đặt món.");
        }
        FoodOrder order = foodOrderService.lockOrderById(foodOrderId);

        if (!order.getReservation().getUser().getId().equals(authenticatedUserId)) {
            throw new AccessDeniedException("Bạn chỉ có thể thanh toán cho đơn đặt món của chính mình.");
        }
        if (order.getStatus() == FoodOrderStatus.CANCELLED) {
            throw new BusinessRuleException("Không thể thanh toán cho đơn đặt món đã bị hủy.");
        }
        if (paymentRepository.existsByFoodOrderIdAndStatus(order.getId(), PaymentStatus.PAID)) {
            throw new BusinessRuleException("Đơn đặt món #" + order.getOrderCode() + " đã được thanh toán thành công.");
        }
        return order;
    }

    private BigDecimal verifyServerSideOrderAmount(FoodOrder order) {
        BigDecimal computed = order.getItems().stream()
                .map(FoodOrderItem::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        if (computed.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException("Giá trị đơn hàng không hợp lệ để thanh toán.");
        }
        foodOrderService.syncAuthoritativeTotal(order, computed);
        return computed;
    }

    private String generateTransactionReference(LocalDateTime now) {
        String randomSuffix = UUID.randomUUID().toString().replace("-", "")
                .substring(0, 6).toUpperCase(Locale.ROOT);
        return "PAY" + now.format(REF_DATE_FMT) + randomSuffix;
    }
}
