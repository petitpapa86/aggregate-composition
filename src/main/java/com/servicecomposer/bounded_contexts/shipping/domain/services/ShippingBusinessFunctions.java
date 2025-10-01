package com.servicecomposer.bounded_contexts.shipping.domain.services;

import com.servicecomposer.bounded_contexts.sales.domain.models.CartId;
import com.servicecomposer.bounded_contexts.sales.domain.models.ProductId;
import com.servicecomposer.bounded_contexts.shipping.domain.models.ShippingOption;
import com.servicecomposer.bounded_contexts.shipping.infrastructure.repositories.ShippingRepositoryFunctions;
import com.servicecomposer.shared.kernel.Money;
import com.servicecomposer.shared.kernel.Result;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * Pure business functions for shipping operations.
 * All functions are pure and take dependencies as parameters for testability.
 */
public class ShippingBusinessFunctions {

    /**
     * Gets available shipping options for a product - pure business function.
     */
    public static Result<List<ShippingOption>, String> getAvailableShippingOptions(
            ProductId productId,
            Function<ProductId, Result<Boolean, String>> existsByProductId) {

        Result<Boolean, String> existsResult = existsByProductId.apply(productId);
        if (existsResult.isFailure()) {
            return Result.failure(existsResult.getError());
        }

        boolean exists = existsResult.getValue();
        List<ShippingOption> options = exists ?
            List.of(ShippingOption.standard(), ShippingOption.express(), ShippingOption.overnight()) :
            List.of(ShippingOption.standard());

        return Result.success(options);
    }

    /**
     * Calculates shipping estimate for a cart item - pure business function.
     */
    public static Result<ShippingService.ShippingEstimate, String> getCartItemShipping(
            CartId cartId,
            ProductId productId,
            String requestId,
            Function<ProductId, Result<Boolean, String>> existsByProductId) {

        Result<List<ShippingOption>, String> optionsResult = getAvailableShippingOptions(productId, existsByProductId);
        if (optionsResult.isFailure()) {
            return Result.failure(optionsResult.getError());
        }

        List<ShippingOption> options = optionsResult.getValue();
        ShippingOption selectedOption = options.get(0); // Standard option
        LocalDateTime estimatedDelivery = LocalDateTime.now().plusDays(selectedOption.getEstimatedDays());

        ShippingService.ShippingEstimate estimate = new ShippingService.ShippingEstimate(selectedOption, estimatedDelivery);
        return Result.success(estimate);
    }

    /**
     * Calculates and stores shipping for a cart item - pure business function.
     */
    public static Result<ShippingService.ShippingCalculation, String> calculateShipping(
            CartId cartId,
            ProductId productId,
            String requestId,
            Function<ProductId, Result<Boolean, String>> existsByProductId,
            Function<ShippingRepositoryFunctions.ShippingCalculationParams, Result<Void, String>> saveShippingCalculation) {

        Result<ShippingService.ShippingEstimate, String> estimateResult =
            getCartItemShipping(cartId, productId, requestId, existsByProductId);
        if (estimateResult.isFailure()) {
            return Result.failure(estimateResult.getError());
        }

        ShippingService.ShippingEstimate estimate = estimateResult.getValue();

        // Save the calculation
        ShippingRepositoryFunctions.ShippingCalculationParams params =
            new ShippingRepositoryFunctions.ShippingCalculationParams(cartId, productId, estimate, requestId);

        Result<Void, String> saveResult = saveShippingCalculation.apply(params);
        if (saveResult.isFailure()) {
            return Result.failure(saveResult.getError());
        }

        ShippingService.ShippingCalculation calculation = new ShippingService.ShippingCalculation(
            estimate.option, estimate.estimatedDelivery, estimate.option.getCost());

        return Result.success(calculation);
    }

    /**
     * Gets stored shipping calculation for a cart item - pure business function.
     */
    public static Result<Optional<ShippingService.ShippingCalculation>, String> getStoredShippingCalculation(
            CartId cartId,
            ProductId productId,
            Function<ShippingRepositoryFunctions.ShippingLookupParams, Result<Optional<ShippingService.ShippingCalculation>, String>> findShippingCalculation) {

        ShippingRepositoryFunctions.ShippingLookupParams params =
            new ShippingRepositoryFunctions.ShippingLookupParams(cartId, productId);

        return findShippingCalculation.apply(params);
    }

    /**
     * Checks if a product is shippable - pure business function.
     */
    public static Result<Boolean, String> isProductShippable(
            ProductId productId,
            Function<ProductId, Result<Boolean, String>> existsByProductId) {

        return existsByProductId.apply(productId);
    }
}