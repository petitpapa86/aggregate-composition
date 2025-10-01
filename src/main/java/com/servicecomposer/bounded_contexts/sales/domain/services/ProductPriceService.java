package com.servicecomposer.bounded_contexts.sales.domain.services;

import com.servicecomposer.bounded_contexts.sales.domain.models.ProductId;
import com.servicecomposer.bounded_contexts.sales.infrastructure.repositories.ProductPriceRepositoryFunctions;
import com.servicecomposer.shared.kernel.Money;
import com.servicecomposer.shared.kernel.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.function.Function;

/**
 * Domain service for managing product prices.
 * Handles price retrieval and business rules using closure-based architecture.
 */
@Service
@RequiredArgsConstructor
public class ProductPriceService {

    private final ProductPriceRepositoryFunctions repositoryFunctions;

    /**
     * Gets the active price for a product.
     */
    public Optional<Money> getActivePrice(ProductId productId) {
        Function<ProductId, Result<Optional<Money>, String>> findActivePriceFunc = repositoryFunctions.createFindActivePriceFunc();
        Result<Optional<Money>, String> result = ProductPriceBusinessFunctions.getActivePrice(productId, findActivePriceFunc);

        if (result.isFailure()) {
            throw new RuntimeException("Failed to get active price: " + result.getError());
        }

        return result.getValue();
    }

    /**
     * Checks if a product has an active price.
     */
    public boolean hasActivePrice(ProductId productId) {
        Function<ProductId, Result<Optional<Money>, String>> findActivePriceFunc = repositoryFunctions.createFindActivePriceFunc();
        Result<Boolean, String> result = ProductPriceBusinessFunctions.hasActivePrice(productId, findActivePriceFunc);

        if (result.isFailure()) {
            throw new RuntimeException("Failed to check active price: " + result.getError());
        }

        return result.getValue();
    }

    /**
     * Validates that a price is reasonable (not negative, not zero).
     */
    public boolean isValidPrice(Money price) {
        return ProductPriceBusinessFunctions.isValidPrice(price);
    }
}