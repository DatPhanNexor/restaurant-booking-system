package com.restaurant.booking.payment;

import com.restaurant.booking.order.FoodOrder;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Entity
@Table(name = "payments", indexes = {
        @Index(name = "idx_payments_order_status", columnList = "food_order_id, status"),
        @Index(name = "idx_payments_created_at", columnList = "created_at")
})
public class Payment {

    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "food_order_id", nullable = false)
    private FoodOrder foodOrder;

    @Column(name = "transaction_reference", nullable = false, unique = true, length = 64)
    private String transactionReference;

    @Column(name = "amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(name = "currency", nullable = false, length = 10)
    private String currency = "VND";

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false, length = 30)
    private PaymentMethod paymentMethod;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private PaymentStatus status = PaymentStatus.PENDING;

    @Column(name = "gateway_transaction_number", length = 64)
    private String gatewayTransactionNumber;

    @Column(name = "response_code", length = 16)
    private String responseCode;

    @Column(name = "bank_code", length = 32)
    private String bankCode;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "paid_at")
    private LocalDateTime paidAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected Payment() {
    }

    public Payment(
            FoodOrder foodOrder,
            String transactionReference,
            BigDecimal amount,
            String currency,
            PaymentMethod paymentMethod) {
        this.foodOrder = foodOrder;
        this.transactionReference = transactionReference;
        this.amount = amount;
        this.currency = currency != null ? currency : "VND";
        this.paymentMethod = paymentMethod;
        this.status = PaymentStatus.PENDING;
    }

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now(VN_ZONE);
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = LocalDateTime.now(VN_ZONE);
    }

    public void markPaid(String gatewayTransactionNumber, String responseCode, String bankCode, LocalDateTime paidAt) {
        if (!this.status.canTransitionTo(PaymentStatus.PAID)) {
            throw new IllegalStateException("Cannot transition payment from " + this.status + " to PAID");
        }
        this.status = PaymentStatus.PAID;
        this.gatewayTransactionNumber = gatewayTransactionNumber;
        this.responseCode = responseCode;
        this.bankCode = bankCode;
        this.paidAt = paidAt;
    }

    public void markFailed(String gatewayTransactionNumber, String responseCode, String bankCode) {
        if (!this.status.canTransitionTo(PaymentStatus.FAILED)) {
            throw new IllegalStateException("Cannot transition payment from " + this.status + " to FAILED");
        }
        this.status = PaymentStatus.FAILED;
        this.gatewayTransactionNumber = gatewayTransactionNumber;
        this.responseCode = responseCode;
        this.bankCode = bankCode;
    }

    public void markCancelled(String responseCode) {
        if (!this.status.canTransitionTo(PaymentStatus.CANCELLED)) {
            throw new IllegalStateException("Cannot transition payment from " + this.status + " to CANCELLED");
        }
        this.status = PaymentStatus.CANCELLED;
        this.responseCode = responseCode;
    }

    public void markExpired() {
        if (!this.status.canTransitionTo(PaymentStatus.EXPIRED)) {
            throw new IllegalStateException("Cannot transition payment from " + this.status + " to EXPIRED");
        }
        this.status = PaymentStatus.EXPIRED;
    }

    public Long getId() {
        return id;
    }

    public FoodOrder getFoodOrder() {
        return foodOrder;
    }

    public String getTransactionReference() {
        return transactionReference;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public String getGatewayTransactionNumber() {
        return gatewayTransactionNumber;
    }

    public String getResponseCode() {
        return responseCode;
    }

    public String getBankCode() {
        return bankCode;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
