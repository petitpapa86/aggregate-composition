package com.servicecomposer.bounded_contexts.sales.infrastructure.repositories;

import com.servicecomposer.bounded_contexts.sales.domain.models.*;
import com.servicecomposer.shared.kernel.Money;
import com.servicecomposer.shared.kernel.Result;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.function.Function;

/**
 * Repository function factories for product price operations.
 * Provides functional interfaces for price operations.
 */
@Component
public class ProductPriceRepositoryFunctions {

    private final JpaProductPriceRepository repository;

    public ProductPriceRepositoryFunctions(JpaProductPriceRepository repository) {
        this.repository = repository;
    }

    /**
     * Creates a function to find active price by product ID.
     */
    public Function<ProductId, Result<Optional<Money>, String>> createFindActivePriceFunc() {
        return productId -> {
            try {
                Optional<ProductPriceEntity> entity = repository.findActiveByProductId(productId.getValue());
                Optional<Money> price = entity.map(ProductPriceEntity::getPrice);
                return Result.success(price);
            } catch (Exception e) {
                return Result.failure("Failed to find active price: " + e.getMessage());
            }
        };
    }
}