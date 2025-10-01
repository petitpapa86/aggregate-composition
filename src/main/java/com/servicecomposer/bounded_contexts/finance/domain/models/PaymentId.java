package com.servicecomposer.bounded_contexts.finance.domain.models;

import com.servicecomposer.shared.kernel.EntityId;

public class PaymentId extends EntityId<String> {
    private PaymentId(String value) {
        super(value);
    }

    public static PaymentId of(String value) {
        return new PaymentId(value);
    }

    public static PaymentId generate() {
        return new PaymentId(java.util.UUID.randomUUID().toString());
    }
}