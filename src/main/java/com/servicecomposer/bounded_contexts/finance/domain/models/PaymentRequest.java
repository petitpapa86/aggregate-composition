package com.servicecomposer.bounded_contexts.finance.domain.models;

import com.servicecomposer.shared.kernel.Money;
import lombok.Data;

/**
 * Payment request value object.
 * Contains all information needed to process a payment.
 */
@Data
public class PaymentRequest {
    private final String orderId;
    private final Money amount;
    private final Payment.PaymentMethod paymentMethod;
    private final CardDetails cardDetails; // For card payments
    private final String idempotencyKey; // For safe retries

    public PaymentRequest(String orderId, Money amount, Payment.PaymentMethod paymentMethod,
                         CardDetails cardDetails, String idempotencyKey) {
        this.orderId = orderId;
        this.amount = amount;
        this.paymentMethod = paymentMethod;
        this.cardDetails = cardDetails;
        this.idempotencyKey = idempotencyKey;
    }

    public boolean isValid() {
        return orderId != null && !orderId.trim().isEmpty() &&
               amount != null && amount.getAmount().compareTo(java.math.BigDecimal.ZERO) > 0 &&
               paymentMethod != null &&
               (paymentMethod != Payment.PaymentMethod.CREDIT_CARD ||
                (cardDetails != null && cardDetails.isValid()));
    }

    /**
     * Card details for credit/debit card payments.
     */
    @Data
    public static class CardDetails {
        private final String cardNumber;
        private final String expiryMonth;
        private final String expiryYear;
        private final String cvv;
        private final String cardholderName;

        public CardDetails(String cardNumber, String expiryMonth, String expiryYear,
                          String cvv, String cardholderName) {
            this.cardNumber = cardNumber;
            this.expiryMonth = expiryMonth;
            this.expiryYear = expiryYear;
            this.cvv = cvv;
            this.cardholderName = cardholderName;
        }

        public boolean isValid() {
            return cardNumber != null && cardNumber.length() >= 13 &&
                   expiryMonth != null && expiryYear != null &&
                   cvv != null && cvv.length() >= 3 &&
                   cardholderName != null && !cardholderName.trim().isEmpty();
        }

        public String getLastFourDigits() {
            if (cardNumber == null || cardNumber.length() < 4) {
                return null;
            }
            return cardNumber.substring(cardNumber.length() - 4);
        }
    }
}