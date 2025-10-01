package com.servicecomposer.bounded_contexts.shipping.infrastructure.repositories;

import com.servicecomposer.bounded_contexts.sales.domain.models.CartId;
import com.servicecomposer.bounded_contexts.sales.domain.models.ProductId;
import com.servicecomposer.bounded_contexts.shipping.domain.models.ShippingCalculationEntity;
import com.servicecomposer.bounded_contexts.shipping.domain.services.ShippingService;
import com.servicecomposer.shared.kernel.Result;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.function.Function;

/**
 * Repository function factories for shipping operations.
 * Provides functional interfaces for dependency injection and testing.
 */
@Component
public class ShippingRepositoryFunctions {

    private final JpaShippingRepository repository;

    public ShippingRepositoryFunctions(JpaShippingRepository repository) {
        this.repository = repository;
    }

    /**
     * Creates a function to check if a product exists in shipping configuration.
     */
    public Function<ProductId, Result<Boolean, String>> createExistsByProductIdFunc() {
        return productId -> {
            try {
                boolean exists = repository.existsByProductId(productId.getValue());
                return Result.success(exists);
            } catch (Exception e) {
                return Result.failure("Failed to check product existence: " + e.getMessage());
            }
        };
    }

    /**
     * Creates a function to save shipping calculation.
     */
    public Function<ShippingCalculationParams, Result<Void, String>> createSaveShippingCalculationFunc() {
        return params -> {
            try {
                ShippingCalculationEntity entity = ShippingCalculationEntity.create(
                    params.cartId,
                    params.productId,
                    params.requestId,
                    params.estimate.option.getMethod(),
                    params.estimate.estimatedDelivery,
                    params.estimate.option.getCost()
                );
                repository.save(entity);
                return Result.success(null);
            } catch (Exception e) {
                return Result.failure("Failed to save shipping calculation: " + e.getMessage());
            }
        };
    }

    /**
     * Creates a function to find stored shipping calculation.
     */
    public Function<ShippingLookupParams, Result<Optional<ShippingService.ShippingCalculation>, String>> createFindShippingCalculationFunc() {
        return params -> {
            try {
                Optional<ShippingCalculationEntity> entity = repository.findByCartIdAndProductId(
                    params.cartId.getValue(), params.productId.getValue());
                Optional<ShippingService.ShippingCalculation> calculation = entity.map(e ->
                    new ShippingService.ShippingCalculation(
                        com.servicecomposer.bounded_contexts.shipping.domain.models.ShippingOption.standard(),
                        e.getEstimatedDelivery(),
                        e.getCost()
                    ));
                return Result.success(calculation);
            } catch (Exception e) {
                return Result.failure("Failed to find shipping calculation: " + e.getMessage());
            }
        };
    }

    /**
     * Parameter class for shipping calculation operations.
     */
    public static class ShippingCalculationParams {
        public final CartId cartId;
        public final ProductId productId;
        public final ShippingService.ShippingEstimate estimate;
        public final String requestId;

        public ShippingCalculationParams(CartId cartId, ProductId productId,
                                       ShippingService.ShippingEstimate estimate, String requestId) {
            this.cartId = cartId;
            this.productId = productId;
            this.estimate = estimate;
            this.requestId = requestId;
        }
    }

    /**
     * Parameter class for shipping lookup operations.
     */
    public static class ShippingLookupParams {
        public final CartId cartId;
        public final ProductId productId;

        public ShippingLookupParams(CartId cartId, ProductId productId) {
            this.cartId = cartId;
            this.productId = productId;
        }
    }
}