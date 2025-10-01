package com.servicecomposer.bounded_contexts.finance.domain.services;

import com.servicecomposer.bounded_contexts.finance.domain.models.Payment;
import com.servicecomposer.bounded_contexts.finance.domain.models.PaymentId;
import com.servicecomposer.bounded_contexts.finance.domain.models.PaymentRequest;
import com.servicecomposer.bounded_contexts.finance.infrastructure.PaymentRepositoryFunctions;
import com.servicecomposer.bounded_contexts.finance.infrastructure.PaymentValidationFunctions;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * Payment service using closure-based dependency injection.
 * Dependencies are injected as functions for enhanced testability.
 */
@Service
@Slf4j
public class PaymentService {

    // Function dependencies injected via closure pattern
    private final Function<PaymentId, Optional<Payment>> findById;
    private final Function<String, Optional<Payment>> findByOrderId;
    private final Function<String, Boolean> existsByOrderId;
    private final Function<Payment, Payment> savePayment;
    private final Function<PaymentRequest.CardDetails, Boolean> validateCard;
    private final Function<String, Boolean> checkCardBlocked;
    private final Function<java.math.BigDecimal, Boolean> validateAmount;

    /**
     * Constructor using closure-based dependency injection.
     * Functions are created by factory components.
     */
    public PaymentService(
            PaymentRepositoryFunctions repoFuncs,
            PaymentValidationFunctions validationFuncs) {

        // Inject repository functions
        this.findById = repoFuncs.createFindByIdFunc();
        this.findByOrderId = repoFuncs.createFindByOrderIdFunc();
        this.existsByOrderId = repoFuncs.createExistsByOrderIdFunc();
        this.savePayment = repoFuncs.createSaveFunc();

        // Inject validation functions
        this.validateCard = validationFuncs.createValidateCardFunc();
        this.checkCardBlocked = validationFuncs.createCheckCardBlockedFunc();
        this.validateAmount = validationFuncs.createValidateAmountFunc();
    }

    /**
     * Process a payment request using pure business functions.
     */
    public Payment processPayment(PaymentRequest request) {
        log.info("Processing payment for order: {}", request.getOrderId());

        PaymentBusinessFunctions.PaymentResult result = PaymentBusinessFunctions.processPayment(
            request,
            findByOrderId,
            existsByOrderId,
            validateCard,
            checkCardBlocked,
            validateAmount,
            savePayment
        );

        if (result.isSuccess()) {
            log.info("Payment processed successfully for order: {}", request.getOrderId());
            return result.getPayment();
        } else {
            log.error("Payment processing failed: {}", result.getErrorMessage());
            throw new PaymentProcessingException("Payment processing failed: " + result.getErrorMessage());
        }
    }

    /**
     * Process a refund using pure business functions.
     */
    public Payment processRefund(String orderId) {
        log.info("Processing refund for order: {}", orderId);

        PaymentBusinessFunctions.PaymentResult result = PaymentBusinessFunctions.processRefund(
            orderId,
            findByOrderId,
            savePayment
        );

        if (result.isSuccess()) {
            log.info("Refund processed successfully for order: {}", orderId);
            return result.getPayment();
        } else {
            log.error("Refund processing failed: {}", result.getErrorMessage());
            throw new PaymentProcessingException("Refund processing failed: " + result.getErrorMessage());
        }
    }

    /**
     * Find payment by order ID.
     */
    public Optional<Payment> findPaymentByOrderId(String orderId) {
        return findByOrderId.apply(orderId);
    }

    /**
     * Find payment by payment ID.
     */
    public Optional<Payment> findPaymentById(PaymentId paymentId) {
        return findById.apply(paymentId);
    }

    /**
     * Validate payment for checkout using pure business function.
     */
    public boolean validatePaymentForCheckout(String orderId, com.servicecomposer.shared.kernel.Money totalAmount) {
        return PaymentBusinessFunctions.validatePaymentForCheckout(
            orderId,
            totalAmount,
            findByOrderId
        );
    }

    /**
     * Get all payments (for admin/debugging purposes).
     * Note: In production, this would be paginated and secured.
     */
    public List<Payment> getAllPayments() {
        // This is a simplified implementation for demo purposes
        // In a real system, we'd need a function to get all payments
        log.warn("getAllPayments() is not implemented with closure pattern - using legacy approach");
        return List.of(); // Placeholder
    }

    // Custom exceptions
    public static class PaymentProcessingException extends RuntimeException {
        public PaymentProcessingException(String message) {
            super(message);
        }
    }

    public static class PaymentNotFoundException extends RuntimeException {
        public PaymentNotFoundException(String message) {
            super(message);
        }
    }
}