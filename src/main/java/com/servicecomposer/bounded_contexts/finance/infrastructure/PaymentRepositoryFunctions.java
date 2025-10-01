package com.servicecomposer.bounded_contexts.finance.infrastructure;

import com.servicecomposer.bounded_contexts.finance.domain.models.Payment;
import com.servicecomposer.bounded_contexts.finance.domain.models.PaymentId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.function.Function;

/**
 * Repository Function Factories for Payment operations.
 * Provides functional interfaces for payment repository operations.
 */
@Component
@RequiredArgsConstructor
public class PaymentRepositoryFunctions {

    private final PaymentRepository paymentRepository;

    /**
     * Creates a function to find payment by ID.
     */
    public Function<PaymentId, Optional<Payment>> createFindByIdFunc() {
        return paymentId -> {
            try {
                return paymentRepository.findById(paymentId.getValue());
            } catch (Exception e) {
                // In a real implementation, this would return a Result type
                // For now, we'll return empty optional on error
                return Optional.empty();
            }
        };
    }

    /**
     * Creates a function to find payment by order ID.
     */
    public Function<String, Optional<Payment>> createFindByOrderIdFunc() {
        return orderId -> {
            try {
                return paymentRepository.findByOrderId(orderId);
            } catch (Exception e) {
                return Optional.empty();
            }
        };
    }

    /**
     * Creates a function to save a payment.
     */
    public Function<Payment, Payment> createSaveFunc() {
        return payment -> {
            try {
                return paymentRepository.save(payment);
            } catch (Exception e) {
                throw new RuntimeException("Failed to save payment: " + e.getMessage(), e);
            }
        };
    }

    /**
     * Creates a function to check if payment exists for order ID.
     */
    public Function<String, Boolean> createExistsByOrderIdFunc() {
        return orderId -> {
            try {
                return paymentRepository.existsByOrderId(orderId);
            } catch (Exception e) {
                return false;
            }
        };
    }
}