package com.servicecomposer.bounded_contexts.sales.domain.models;

import com.servicecomposer.shared.kernel.EntityId;

public class ProductId extends EntityId<Long> {
    private ProductId(Long value) {
        super(value);
    }

    public static ProductId of(Long value) {
        return new ProductId(value);
    }

    public static ProductId of(String value) {
        return new ProductId(Long.parseLong(value));
    }
}