package com.servicecomposer.bounded_contexts.sales.domain.models;

import com.servicecomposer.shared.kernel.EntityId;

public class CartId extends EntityId<String> {
    private CartId(String value) {
        super(value);
    }

    public static CartId of(String value) {
        return new CartId(value);
    }
}