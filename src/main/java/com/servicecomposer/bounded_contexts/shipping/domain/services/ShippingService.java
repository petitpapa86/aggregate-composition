package com.servicecomposer.bounded_contexts.shipping.domain.services;

import com.servicecomposer.bounded_contexts.sales.domain.models.CartId;
import com.servicecomposer.bounded_contexts.sales.domain.models.ProductId;
import com.servicecomposer.bounded_contexts.shipping.domain.models.ShippingOption;
import com.servicecomposer.bounded_contexts.shipping.domain.models.ShippingProductId;
import com.servicecomposer.bounded_contexts.shipping.infrastructure.repositories.ShippingRepositoryFunctions;
import com.servicecomposer.shared.kernel.Money;
import com.servicecomposer.shared.kernel.Result;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * Domain service for managing shipping operations using closure-based architecture.
 * Uses functional dependency injection for enhanced testability.
 */
@Service
public class ShippingService {

    // Function dependencies injected as closures
    private final Function<ProductId, Result<Boolean, String>> existsByProductId;
    private final Function<ShippingRepositoryFunctions.ShippingCalculationParams, Result<Void, String>> saveShippingCalculation;
    private final Function<ShippingRepositoryFunctions.ShippingLookupParams, Result<Optional<ShippingCalculation>, String>> findShippingCalculation;

    // Constructor with closure-based dependency injection
    public ShippingService(ShippingRepositoryFunctions repoFunctions) {
        this.existsByProductId = repoFunctions.createExistsByProductIdFunc();
        this.saveShippingCalculation = repoFunctions.createSaveShippingCalculationFunc();
        this.findShippingCalculation = repoFunctions.createFindShippingCalculationFunc();
    }

    /**
     * Gets shipping options for a product.
     */
    public List<ShippingOption> getAvailableShippingOptions(ProductId productId) {
        Result<List<ShippingOption>, String> result = ShippingBusinessFunctions.getAvailableShippingOptions(productId, existsByProductId);
        return result.getValue(); // In real implementation, handle errors properly
    }

    /**
     * Calculates shipping estimate for a cart item.
     */
    public ShippingEstimate getCartItemShipping(CartId cartId, ProductId productId, String requestId) {
        Result<ShippingEstimate, String> result = ShippingBusinessFunctions.getCartItemShipping(cartId, productId, requestId, existsByProductId);
        return result.getValue(); // In real implementation, handle errors properly
    }

    /**
     * Calculates and stores shipping for a cart item.
     */
    public ShippingCalculation calculateShipping(CartId cartId, ProductId productId, String requestId) {
        Result<ShippingCalculation, String> result = ShippingBusinessFunctions.calculateShipping(
                cartId, productId, requestId, existsByProductId, saveShippingCalculation);
        return result.getValue(); // In real implementation, handle errors properly
    }

    /**
     * Gets stored shipping calculation for a cart item.
     */
    public Optional<ShippingCalculation> getStoredShippingCalculation(CartId cartId, ProductId productId) {
        ShippingRepositoryFunctions.ShippingLookupParams params = new ShippingRepositoryFunctions.ShippingLookupParams(cartId, productId);
        Result<Optional<ShippingCalculation>, String> result = findShippingCalculation.apply(params);
        return result.getValue(); // In real implementation, handle errors properly
    }

    /**
     * Checks if a product is shippable.
     */
    public boolean isProductShippable(ProductId productId) {
        Result<Boolean, String> result = ShippingBusinessFunctions.isProductShippable(productId, existsByProductId);
        return result.getValue(); // In real implementation, handle errors properly
    }

    /**
     * Calculates shipping cost for a product using ShippingProductId
     */
    public Result<BigDecimal, String> calculateShippingCost(ShippingProductId productId, int quantity) {
        // Convert ShippingProductId to the internal format
        // For now, extract the numeric ID from the shipping product ID
        String idValue = productId.getValue();
        if (idValue.startsWith("SHIP-")) {
            try {
                Long numericId = Long.parseLong(idValue.substring(5));
                ProductId legacyProductId = ProductId.of(numericId);
                Result<List<ShippingOption>, String> optionsResult = ShippingBusinessFunctions.getAvailableShippingOptions(legacyProductId, existsByProductId);
                if (optionsResult.isSuccess() && !optionsResult.getValue().isEmpty()) {
                    // Return the cost of the first (standard) option, multiplied by quantity
                    BigDecimal cost = optionsResult.getValue().get(0).getCost().getAmount().multiply(BigDecimal.valueOf(quantity));
                    return Result.success(cost);
                } else if (optionsResult.isFailure()) {
                    return Result.failure(optionsResult.getError());
                }
            } catch (NumberFormatException e) {
                return Result.failure("Invalid shipping product ID format: " + idValue);
            }
        }
        return Result.failure("Unsupported shipping product ID format: " + idValue);
    }

    /**
     * Gets estimated delivery days for a product using ShippingProductId
     */
    public Result<Integer, String> getEstimatedDeliveryDays(ShippingProductId productId) {
        // Convert ShippingProductId to the internal format
        // For now, extract the numeric ID from the shipping product ID
        String idValue = productId.getValue();
        if (idValue.startsWith("SHIP-")) {
            try {
                Long numericId = Long.parseLong(idValue.substring(5));
                ProductId legacyProductId = ProductId.of(numericId);
                Result<List<ShippingOption>, String> optionsResult = ShippingBusinessFunctions.getAvailableShippingOptions(legacyProductId, existsByProductId);
                if (optionsResult.isSuccess() && !optionsResult.getValue().isEmpty()) {
                    return Result.success(optionsResult.getValue().get(0).getEstimatedDays());
                } else if (optionsResult.isFailure()) {
                    return Result.failure(optionsResult.getError());
                }
            } catch (NumberFormatException e) {
                return Result.failure("Invalid shipping product ID format: " + idValue);
            }
        }
        return Result.failure("Unsupported shipping product ID format: " + idValue);
    }

    /**
     * Shipping estimate value object.
     */
    public static class ShippingEstimate {
        public final ShippingOption option;
        public final LocalDateTime estimatedDelivery;

        public ShippingEstimate(ShippingOption option, LocalDateTime estimatedDelivery) {
            this.option = option;
            this.estimatedDelivery = estimatedDelivery;
        }
    }

    /**
     * Shipping calculation result.
     */
    public static class ShippingCalculation {
        public final ShippingOption option;
        public final LocalDateTime estimatedDelivery;
        public final Money cost;

        public ShippingCalculation(ShippingOption option, LocalDateTime estimatedDelivery, Money cost) {
            this.option = option;
            this.estimatedDelivery = estimatedDelivery;
            this.cost = cost;
        }
    }
}