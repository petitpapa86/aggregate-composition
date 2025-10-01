package com.servicecomposer.bounded_contexts.shipping.domain.models;

import com.servicecomposer.shared.kernel.EntityId;

/**
 * Shipping-specific Product Identity
 * Format: SHIP-{number} (e.g., "SHIP-101")
 */
public class ShippingProductId extends EntityId<String> {
    private ShippingProductId(String value) {
        super(value);
    }

    public static ShippingProductId of(String value) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException("ShippingProductId cannot be null or empty");
        }
        if (!value.startsWith("SHIP-")) {
            throw new IllegalArgumentException("ShippingProductId must start with 'SHIP-': " + value);
        }
        return new ShippingProductId(value);
    }

    public static ShippingProductId of(Long numericId) {
        return new ShippingProductId("SHIP-" + numericId);
    }

    public Long getNumericId() {
        return Long.parseLong(getValue().substring(5)); // Remove "SHIP-" prefix
    }
}