package com.servicecomposer.bounded_contexts.marketing.domain.models;

import com.servicecomposer.shared.kernel.EntityId;

/**
 * Marketing-specific Product Identity
 * Format: MKT-{number} (e.g., "MKT-456")
 */
public class MarketingProductId extends EntityId<String> {
    private MarketingProductId(String value) {
        super(value);
    }

    public static MarketingProductId of(String value) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException("MarketingProductId cannot be null or empty");
        }
        if (!value.startsWith("MKT-")) {
            throw new IllegalArgumentException("MarketingProductId must start with 'MKT-': " + value);
        }
        return new MarketingProductId(value);
    }

    public static MarketingProductId of(Long numericId) {
        return new MarketingProductId("MKT-" + numericId);
    }

    public Long getNumericId() {
        return Long.parseLong(getValue().substring(4)); // Remove "MKT-" prefix
    }
}