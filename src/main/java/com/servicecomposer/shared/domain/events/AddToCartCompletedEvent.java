package com.servicecomposer.shared.domain.events;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Domain Event: Fired when the add to cart process has been completed successfully
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AddToCartCompletedEvent {
    private String correlationId;
    private String salesProductId;
    private int quantity;
    private BigDecimal totalPrice;
    private BigDecimal shippingCost;
    private String currency;
    private boolean success;
    private String message;
}