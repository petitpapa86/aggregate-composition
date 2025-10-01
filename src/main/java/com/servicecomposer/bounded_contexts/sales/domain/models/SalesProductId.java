package com.servicecomposer.bounded_contexts.sales.domain.models;

import com.servicecomposer.shared.kernel.EntityId;

/**
 * Sales-specific Product Identity
 * Format: SALES-{number} (e.g., "SALES-123")
 */
public class SalesProductId extends EntityId<String> {
    private SalesProductId(String value) {
        super(value);
    }

    public static SalesProductId of(String value) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException("SalesProductId cannot be null or empty");
        }
        if (!value.startsWith("SALES-")) {
            throw new IllegalArgumentException("SalesProductId must start with 'SALES-': " + value);
        }
        return new SalesProductId(value);
    }

    public static SalesProductId of(Long numericId) {
        return new SalesProductId("SALES-" + numericId);
    }

    public Long getNumericId() {
        return Long.parseLong(getValue().substring(6)); // Remove "SALES-" prefix
    }
}