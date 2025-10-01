package com.servicecomposer.shared.domain.events;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Domain Event: Fired when inventory availability has been checked in the Inventory context
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class InventoryAvailableEvent {
    private String correlationId;
    private String salesProductId;
    private String inventoryProductId;
    private String shippingProductId;
    private int requestedQuantity;
    private int availableQuantity;
    private boolean isAvailable;
}