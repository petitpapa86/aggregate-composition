package com.servicecomposer.bounded_contexts.sales.domain.services;

import com.servicecomposer.bounded_contexts.sales.domain.models.ProductId;
import com.servicecomposer.shared.kernel.Money;
import com.servicecomposer.shared.kernel.Result;

import java.util.Optional;
import java.util.function.Function;

/**
 * Pure business functions for product price operations.
 * All functions are pure and take dependencies as parameters for testability.
 */
public class ProductPriceBusinessFunctions {

    /**
     * Gets the active price for a product - pure business function.
     */
    public static Result<Optional<Money>, String> getActivePrice(
            ProductId productId,
            Function<ProductId, Result<Optional<Money>, String>> findActivePriceFunc) {

        return findActivePriceFunc.apply(productId);
    }

    /**
     * Checks if a product has an active price - pure business function.
     */
    public static Result<Boolean, String> hasActivePrice(
            ProductId productId,
            Function<ProductId, Result<Optional<Money>, String>> findActivePriceFunc) {

        Result<Optional<Money>, String> priceResult = findActivePriceFunc.apply(productId);
        if (priceResult.isFailure()) {
            return Result.failure(priceResult.getError());
        }

        return Result.success(priceResult.getValue().isPresent());
    }

    /**
     * Validates that a price is reasonable - pure business function.
     */
    public static boolean isValidPrice(Money price) {
        return price != null &&
               price.getAmount().compareTo(java.math.BigDecimal.ZERO) > 0;
    }
}