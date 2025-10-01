package com.servicecomposer.bounded_contexts.sales.domain.models;

import com.servicecomposer.shared.kernel.EntityId;

public class CartItemId extends EntityId<Long> {
    private CartItemId(Long value) {
        super(value);
    }

    public static CartItemId of(Long value) {
        return new CartItemId(value);
    }
}