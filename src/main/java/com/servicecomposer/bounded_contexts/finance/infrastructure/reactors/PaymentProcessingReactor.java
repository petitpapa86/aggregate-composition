package com.servicecomposer.bounded_contexts.finance.infrastructure.reactors;

import com.servicecomposer.bounded_contexts.finance.domain.models.PaymentRequest;
import com.servicecomposer.bounded_contexts.finance.domain.services.PaymentService;
import com.servicecomposer.core.annotations.CompositionHandler;
import com.servicecomposer.core.handlers.PostCompositionHandler;
import com.servicecomposer.core.context.CompositionScope;
import com.servicecomposer.core.context.TypedCompositionModel;
import com.servicecomposer.shared.kernel.Money;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Payment Processing Reactor - Processes payment after inventory commitment.
 * Handles payment authorization and capture.
 * Supports rollback through compensation if subsequent steps fail.
 */
@Component
@RequiredArgsConstructor
@Slf4j
@CompositionHandler(route = "/purchases", order = 3)
public class PaymentProcessingReactor implements PostCompositionHandler {

    private final PaymentService paymentService;

    @Override
    public void onInitialized(HttpServletRequest request, Map<String, Object> composedModel, CompositionScope scope) {
        // Payment processing happens during update phase
    }

    @Override
    public void onUpdated(HttpServletRequest request, Map<String, Object> composedModel, CompositionScope scope) {
        TypedCompositionModel model = new TypedCompositionModel(composedModel);
        String currentState = model.getRequiredString("purchaseState");

        if (!"INVENTORY_COMMITTED".equals(currentState)) {
            return; // Not our turn
        }

        String orderId = model.getRequiredString("orderId");
        log.info("Payment processing reactor processing order: {}", orderId);

        try {
            var payment = processPayment(model);

            if (payment != null && payment.isCompleted()) {
                model.put("purchaseState", "PAYMENT_PROCESSED");
                model.put("payment", payment);
                log.info("Payment processed successfully for order: {}", orderId);
            } else {
                model.put("purchaseState", "FAILED");
                model.put("error", "Payment processing failed");
                log.warn("Payment processing failed for order: {}", orderId);
            }

        } catch (Exception e) {
            log.error("Error during payment processing for order: {}", orderId, e);
            model.put("purchaseState", "FAILED");
            model.put("error", "Payment processing error: " + e.getMessage());
        }
    }

    @Override
    public void onBackgroundWork(HttpServletRequest request, Map<String, Object> composedModel, CompositionScope scope) {
        // No background work for payment processing
    }

    private com.servicecomposer.bounded_contexts.finance.domain.models.Payment processPayment(TypedCompositionModel model) {
        String orderId = model.getRequiredString("orderId");
        Double totalAmount = model.getDouble("totalAmount").orElse(0.0);
        String paymentMethod = model.getString("paymentMethod").orElse("CREDIT_CARD");
        String currency = model.getString("currency").orElse("USD");

        Money amount = Money.of(BigDecimal.valueOf(totalAmount), currency);

        // Create payment request
        PaymentRequest.CardDetails cardDetails = null;
        if ("CREDIT_CARD".equalsIgnoreCase(paymentMethod) || "DEBIT_CARD".equalsIgnoreCase(paymentMethod)) {
            // In a real implementation, card details would come from the request
            // For demo purposes, we'll create mock card details
            cardDetails = new PaymentRequest.CardDetails(
                "4111111111111111", // Test card number
                "12", "2025", "123", "John Doe"
            );
        }

        PaymentRequest paymentRequest = new PaymentRequest(
            orderId,
            amount,
            mapPaymentMethod(paymentMethod),
            cardDetails,
            orderId // Use orderId as idempotency key
        );

        // Process the payment
        return paymentService.processPayment(paymentRequest);
    }

    private com.servicecomposer.bounded_contexts.finance.domain.models.Payment.PaymentMethod mapPaymentMethod(String method) {
        if (method == null) {
            return com.servicecomposer.bounded_contexts.finance.domain.models.Payment.PaymentMethod.CREDIT_CARD;
        }

        switch (method.toUpperCase()) {
            case "CREDIT_CARD":
                return com.servicecomposer.bounded_contexts.finance.domain.models.Payment.PaymentMethod.CREDIT_CARD;
            case "DEBIT_CARD":
                return com.servicecomposer.bounded_contexts.finance.domain.models.Payment.PaymentMethod.DEBIT_CARD;
            case "PAYPAL":
                return com.servicecomposer.bounded_contexts.finance.domain.models.Payment.PaymentMethod.PAYPAL;
            case "APPLE_PAY":
                return com.servicecomposer.bounded_contexts.finance.domain.models.Payment.PaymentMethod.APPLE_PAY;
            case "GOOGLE_PAY":
                return com.servicecomposer.bounded_contexts.finance.domain.models.Payment.PaymentMethod.GOOGLE_PAY;
            default:
                return com.servicecomposer.bounded_contexts.finance.domain.models.Payment.PaymentMethod.CREDIT_CARD;
        }
    }

    /**
     * Compensation method called when subsequent steps fail.
     * Processes a refund for the completed payment.
     */
    public void compensate(TypedCompositionModel model) {
        String orderId = model.getRequiredString("orderId");
        var payment = model.get("payment", com.servicecomposer.bounded_contexts.finance.domain.models.Payment.class);

        if (payment.isPresent()) {
            log.info("Compensating payment for failed order: {}", orderId);

            try {
                var refundedPayment = paymentService.processRefund(orderId);
                model.put("refundedPayment", refundedPayment);
                log.info("Payment refund processed for order: {}", orderId);
            } catch (Exception e) {
                log.error("Failed to process refund for order: {}", orderId, e);
                model.put("refundError", "Failed to process refund: " + e.getMessage());
            }
        }
    }
}