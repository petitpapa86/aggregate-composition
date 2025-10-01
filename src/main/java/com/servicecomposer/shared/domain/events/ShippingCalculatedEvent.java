package com.servicecomposer.shared.domain.events;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Domain Event: Fired when shipping cost has been calculated in the Shipping context
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ShippingCalculatedEvent {
    private String correlationId;
    private String salesProductId;
    private String shippingProductId;
    private BigDecimal shippingCost;
    private String currency;
    private int estimatedDays;
}