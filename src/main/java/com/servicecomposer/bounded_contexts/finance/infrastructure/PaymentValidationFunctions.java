package com.servicecomposer.bounded_contexts.finance.infrastructure;

import com.servicecomposer.bounded_contexts.finance.domain.models.PaymentRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.function.Function;

/**
 * External Validation Functions for payment processing.
 * Wraps external API calls in functional interfaces for easy testing.
 */
@Component
@Slf4j
public class PaymentValidationFunctions {

    /**
     * Creates a function to validate card details with external service.
     */
    public Function<PaymentRequest.CardDetails, Boolean> createValidateCardFunc() {
        return cardDetails -> {
            try {
                // Simulate external card validation API call
                log.debug("Validating card details for card ending in: {}", cardDetails.getLastFourDigits());

                // Simulate network delay
                Thread.sleep(50 + (long)(Math.random() * 100));

                // Simulate validation logic
                String cardNumber = cardDetails.getCardNumber();
                if (cardNumber == null || cardNumber.length() < 13) {
                    return false;
                }

                // Check if card number starts with test prefixes that should fail
                if (cardNumber.startsWith("4000")) {
                    log.debug("Card validation failed: declined");
                    return false;
                }

                if (cardNumber.startsWith("5000")) {
                    log.debug("Card validation failed: expired");
                    return false;
                }

                log.debug("Card validation successful");
                return true;

            } catch (Exception e) {
                log.error("Error validating card details", e);
                return false;
            }
        };
    }

    /**
     * Creates a function to check if card is blocked or reported stolen.
     */
    public Function<String, Boolean> createCheckCardBlockedFunc() {
        return lastFourDigits -> {
            try {
                // Simulate call to card blacklist service
                log.debug("Checking if card ending in {} is blocked", lastFourDigits);

                Thread.sleep(20 + (long)(Math.random() * 50));

                // Simulate some cards being blocked (e.g., 0000 endings)
                boolean isBlocked = "0000".equals(lastFourDigits);
                if (isBlocked) {
                    log.debug("Card is blocked");
                }

                return isBlocked;

            } catch (Exception e) {
                log.error("Error checking card block status", e);
                return true; // Fail safe - assume blocked on error
            }
        };
    }

    /**
     * Creates a function to validate payment amount limits.
     */
    public Function<java.math.BigDecimal, Boolean> createValidateAmountFunc() {
        return amount -> {
            try {
                // Simulate call to fraud detection service for amount validation
                log.debug("Validating payment amount: {}", amount);

                // Check amount limits
                if (amount.compareTo(java.math.BigDecimal.ZERO) <= 0) {
                    log.debug("Amount validation failed: non-positive amount");
                    return false;
                }

                if (amount.compareTo(java.math.BigDecimal.valueOf(10000)) > 0) {
                    log.debug("Amount validation failed: exceeds maximum limit");
                    return false;
                }

                log.debug("Amount validation successful");
                return true;

            } catch (Exception e) {
                log.error("Error validating payment amount", e);
                return false;
            }
        };
    }
}