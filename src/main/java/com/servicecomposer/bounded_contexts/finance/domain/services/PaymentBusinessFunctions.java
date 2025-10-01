package com.servicecomposer.bounded_contexts.finance.domain.services;

import com.servicecomposer.bounded_contexts.finance.domain.models.Payment;
import com.servicecomposer.bounded_contexts.finance.domain.models.PaymentId;
import com.servicecomposer.bounded_contexts.finance.domain.models.PaymentRequest;
import com.servicecomposer.shared.kernel.Money;

import java.util.Optional;
import java.util.function.Function;

/**
 * Pure Business Functions for payment processing.
 * All business logic is implemented as pure functions with dependencies injected as parameters.
 */
public class PaymentBusinessFunctions {

    /**
     * Result type for payment operations.
     */
    public static class PaymentResult {
        private final boolean success;
        private final Payment payment;
        private final String errorMessage;

        private PaymentResult(boolean success, Payment payment, String errorMessage) {
            this.success = success;
            this.payment = payment;
            this.errorMessage = errorMessage;
        }

        public static PaymentResult success(Payment payment) {
            return new PaymentResult(true, payment, null);
        }

        public static PaymentResult failure(String errorMessage) {
            return new PaymentResult(false, null, errorMessage);
        }

        public boolean isSuccess() { return success; }
        public Payment getPayment() { return payment; }
        public String getErrorMessage() { return errorMessage; }
    }

    /**
     * Pure function to process a payment request.
     * All dependencies are injected as functions for testability.
     */
    public static PaymentResult processPayment(
            PaymentRequest request,
            Function<String, Optional<Payment>> findByOrderId,
            Function<String, Boolean> checkOrderExists,
            Function<PaymentRequest.CardDetails, Boolean> validateCard,
            Function<String, Boolean> checkCardBlocked,
            Function<java.math.BigDecimal, Boolean> validateAmount,
            Function<Payment, Payment> savePayment) {

        // Step 1: Validate request
        if (!request.isValid()) {
            return PaymentResult.failure("Invalid payment request");
        }

        // Step 2: Check if payment already exists for this order
        if (checkOrderExists.apply(request.getOrderId())) {
            return PaymentResult.failure("Payment already exists for order: " + request.getOrderId());
        }

        // Step 3: Validate amount
        if (!validateAmount.apply(request.getAmount().getAmount())) {
            return PaymentResult.failure("Invalid payment amount: " + request.getAmount());
        }

        // Step 4: Validate card details if present
        if (request.getCardDetails() != null) {
            if (!validateCard.apply(request.getCardDetails())) {
                return PaymentResult.failure("Invalid card details");
            }

            if (checkCardBlocked.apply(request.getCardDetails().getLastFourDigits())) {
                return PaymentResult.failure("Card is blocked or reported stolen");
            }
        }

        // Step 5: Create and save payment
        try {
            Payment payment = Payment.create(request.getOrderId(), request.getAmount(), request.getPaymentMethod());
            Payment savedPayment = savePayment.apply(payment);
            return PaymentResult.success(savedPayment);
        } catch (Exception e) {
            return PaymentResult.failure("Failed to create payment: " + e.getMessage());
        }
    }

    /**
     * Pure function to process a refund.
     */
    public static PaymentResult processRefund(
            String orderId,
            Function<String, Optional<Payment>> findByOrderId,
            Function<Payment, Payment> savePayment) {

        // Step 1: Find the payment
        Optional<Payment> paymentOpt = findByOrderId.apply(orderId);
        if (paymentOpt.isEmpty()) {
            return PaymentResult.failure("Payment not found for order: " + orderId);
        }

        Payment payment = paymentOpt.get();

        // Step 2: Validate refund is possible
        if (!payment.canBeRefunded()) {
            return PaymentResult.failure("Payment cannot be refunded. Status: " + payment.getStatus());
        }

        // Step 3: Process refund
        try {
            Payment refundedPayment = payment.markAsRefunded("REFUND_" + System.currentTimeMillis());
            Payment savedPayment = savePayment.apply(refundedPayment);
            return PaymentResult.success(savedPayment);
        } catch (Exception e) {
            return PaymentResult.failure("Failed to process refund: " + e.getMessage());
        }
    }

    /**
     * Pure function to validate payment for checkout.
     */
    public static boolean validatePaymentForCheckout(
            String orderId,
            Money totalAmount,
            Function<String, Optional<Payment>> findByOrderId) {

        Optional<Payment> paymentOpt = findByOrderId.apply(orderId);

        if (paymentOpt.isEmpty()) {
            return false; // No payment found
        }

        Payment payment = paymentOpt.get();

        // Check if payment is completed and amounts match
        return payment.isCompleted() &&
               payment.getAmount().equals(totalAmount);
    }
}