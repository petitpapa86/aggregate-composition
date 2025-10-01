package com.servicecomposer.shared.domain.events;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Domain Event: Fired when a product validation is requested in the Sales context
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProductValidationRequestedEvent {
    private String correlationId;
    private String salesProductId;
    private String marketingProductId;
    private String inventoryProductId;
    private String shippingProductId;
    private int quantity;
}