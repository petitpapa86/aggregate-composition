package com.servicecomposer.bounded_contexts.shipping.domain.models;

import com.servicecomposer.shared.kernel.Money;
import lombok.Data;

/**
 * Shipping option value object.
 * Represents a specific shipping method with cost and delivery estimate.
 */
@Data
public class ShippingOption {
    private final String method; // "STANDARD", "EXPRESS", "OVERNIGHT"
    private final String displayName; // "Standard Shipping", "Express Delivery"
    private final Money cost;
    private final int estimatedDays;
    private final String description;

    public ShippingOption(String method, String displayName, Money cost,
                         int estimatedDays, String description) {
        this.method = method;
        this.displayName = displayName;
        this.cost = cost;
        this.estimatedDays = estimatedDays;
        this.description = description;
    }

    public static ShippingOption standard() {
        return new ShippingOption("STANDARD", "Standard Shipping",
                                Money.of(java.math.BigDecimal.valueOf(5.99), "USD"),
                                5, "5-7 business days");
    }

    public static ShippingOption express() {
        return new ShippingOption("EXPRESS", "Express Delivery",
                                Money.of(java.math.BigDecimal.valueOf(12.99), "USD"),
                                2, "2-3 business days");
    }

    public static ShippingOption overnight() {
        return new ShippingOption("OVERNIGHT", "Overnight Delivery",
                                Money.of(java.math.BigDecimal.valueOf(24.99), "USD"),
                                1, "Next business day");
    }
}