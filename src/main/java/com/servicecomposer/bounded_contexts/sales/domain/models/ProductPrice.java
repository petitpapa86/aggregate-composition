package com.servicecomposer.bounded_contexts.sales.domain.models;

import com.servicecomposer.shared.kernel.Money;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * Product price entity for the sales bounded context.
 * Manages pricing information for products.
 */
@Data
public class ProductPrice {
    private final Long id;
    private final ProductId productId;
    private final Money price;
    private final boolean isActive;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;

    public ProductPrice(Long id, ProductId productId, Money price, boolean isActive,
                       LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.productId = productId;
        this.price = price;
        this.isActive = isActive;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static ProductPrice create(ProductId productId, Money price) {
        LocalDateTime now = LocalDateTime.now();
        return new ProductPrice(null, productId, price, true, now, now);
    }

    public ProductPrice deactivate() {
        return new ProductPrice(id, productId, price, false, createdAt, LocalDateTime.now());
    }

    public ProductPrice updatePrice(Money newPrice) {
        return new ProductPrice(id, productId, newPrice, isActive, createdAt, LocalDateTime.now());
    }
}