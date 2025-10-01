package com.servicecomposer.bounded_contexts.finance.domain.models;

import com.servicecomposer.shared.kernel.Money;
import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Payment entity for the finance bounded context.
 * Represents a payment transaction with full audit trail.
 */
@Entity
@Table(name = "payments")
@Data
@NoArgsConstructor
public class Payment {
    @Id
    @Column(name = "id")
    private String id;

    @Column(name = "order_id", nullable = false)
    private String orderId;

    @Embedded
    private Money amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private PaymentStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false)
    private PaymentMethod paymentMethod;

    @Column(name = "last_four_digits")
    private String lastFourDigits; // For card payments

    @Column(name = "transaction_id")
    private String transactionId; // External processor ID

    @Column(name = "failure_reason")
    private String failureReason;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "processed_at")
    private LocalDateTime processedAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public Payment(String id, String orderId, Money amount, PaymentStatus status,
                  PaymentMethod paymentMethod, String lastFourDigits, String transactionId,
                  String failureReason, LocalDateTime createdAt, LocalDateTime processedAt,
                  LocalDateTime updatedAt) {
        this.id = id;
        this.orderId = orderId;
        this.amount = amount;
        this.status = status;
        this.paymentMethod = paymentMethod;
        this.lastFourDigits = lastFourDigits;
        this.transactionId = transactionId;
        this.failureReason = failureReason;
        this.createdAt = createdAt;
        this.processedAt = processedAt;
        this.updatedAt = updatedAt;
    }

    public static Payment create(String orderId, Money amount, PaymentMethod paymentMethod) {
        LocalDateTime now = LocalDateTime.now();
        return new Payment(java.util.UUID.randomUUID().toString(), orderId, amount, PaymentStatus.PENDING,
                         paymentMethod, null, null, null, now, null, now);
    }

    public Payment markAsProcessing() {
        this.status = PaymentStatus.PROCESSING;
        this.processedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        return this;
    }

    public Payment markAsCompleted(String transactionId, String lastFourDigits) {
        this.status = PaymentStatus.COMPLETED;
        this.transactionId = transactionId;
        this.lastFourDigits = lastFourDigits;
        this.updatedAt = LocalDateTime.now();
        return this;
    }

    public Payment markAsFailed(String failureReason) {
        this.status = PaymentStatus.FAILED;
        this.failureReason = failureReason;
        this.updatedAt = LocalDateTime.now();
        return this;
    }

    public Payment markAsRefunded(String refundTransactionId) {
        this.status = PaymentStatus.REFUNDED;
        this.transactionId = refundTransactionId;
        this.updatedAt = LocalDateTime.now();
        return this;
    }

    public boolean isCompleted() {
        return status == PaymentStatus.COMPLETED;
    }

    public boolean isFailed() {
        return status == PaymentStatus.FAILED;
    }

    public boolean canBeRefunded() {
        return status == PaymentStatus.COMPLETED;
    }

    public enum PaymentStatus {
        PENDING, PROCESSING, COMPLETED, FAILED, REFUNDED
    }

    public enum PaymentMethod {
        CREDIT_CARD, DEBIT_CARD, PAYPAL, APPLE_PAY, GOOGLE_PAY
    }
}