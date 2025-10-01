package com.servicecomposer.bounded_contexts.inventory.domain.models;

import com.servicecomposer.shared.kernel.EntityId;

/**
 * Inventory-specific Product Identity
 * Format: INV-{number} (e.g., "INV-789")
 */
public class InventoryProductId extends EntityId<String> {
    private InventoryProductId(String value) {
        super(value);
    }

    public static InventoryProductId of(String value) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException("InventoryProductId cannot be null or empty");
        }
        if (!value.startsWith("INV-")) {
            throw new IllegalArgumentException("InventoryProductId must start with 'INV-': " + value);
        }
        return new InventoryProductId(value);
    }

    public static InventoryProductId of(Long numericId) {
        return new InventoryProductId("INV-" + numericId);
    }

    public Long getNumericId() {
        return Long.parseLong(getValue().substring(4)); // Remove "INV-" prefix
    }
}