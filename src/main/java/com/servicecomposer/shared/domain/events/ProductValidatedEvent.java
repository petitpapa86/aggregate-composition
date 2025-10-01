package com.servicecomposer.shared.domain.events;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Domain Event: Fired when a product has been validated in the Marketing context
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProductValidatedEvent {
    private String correlationId;
    private String salesProductId;
    private String marketingProductId;
    private String inventoryProductId;
    private String shippingProductId;
    private boolean isValid;
    private String validationMessage;
}