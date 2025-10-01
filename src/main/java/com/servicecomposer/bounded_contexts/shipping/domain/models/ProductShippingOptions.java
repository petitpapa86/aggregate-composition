package com.servicecomposer.bounded_contexts.shipping.domain.models;

import com.servicecomposer.bounded_contexts.sales.domain.models.ProductId;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * Product shipping options entity for the shipping bounded context.
 * Manages shipping configurations for products.
 */
@Data
public class ProductShippingOptions {
    private final Long id;
    private final ProductId productId;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;

    // Note: In a real implementation, this would contain shipping options like:
    // - Shipping methods (standard, express, overnight)
    // - Weight/dimensions for shipping calculations
    // - Restricted shipping regions
    // - Special handling requirements

    public ProductShippingOptions(Long id, ProductId productId,
                                LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.productId = productId;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static ProductShippingOptions create(ProductId productId) {
        LocalDateTime now = LocalDateTime.now();
        return new ProductShippingOptions(null, productId, now, now);
    }
}