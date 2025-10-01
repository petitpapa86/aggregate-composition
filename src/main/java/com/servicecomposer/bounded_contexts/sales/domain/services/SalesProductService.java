package com.servicecomposer.bounded_contexts.sales.domain.services;

import com.servicecomposer.bounded_contexts.sales.domain.models.SalesProductId;
import com.servicecomposer.shared.kernel.Result;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.function.Function;

/**
 * Domain Service for Sales context product operations using closure-based architecture.
 * Uses functional dependency injection for enhanced testability.
 */
@Service
public class SalesProductService {

    private final Function<SalesProductId, Result<BigDecimal, String>> getProductPriceFunc;
    private final Function<SalesProductId, Function<Integer, Result<Boolean, String>>> addToCartFunc;

    // Constructor with closure-based dependency injection
    public SalesProductService() {
        // Use default logic - in real implementation, these could be injected
        this.getProductPriceFunc = SalesBusinessFunctions.createDefaultPricingLogic();
        this.addToCartFunc = SalesBusinessFunctions.createDefaultCartLogic();
    }

    // Constructor for testing with custom logic
    public SalesProductService(
            Function<SalesProductId, Result<BigDecimal, String>> getProductPriceFunc,
            Function<SalesProductId, Function<Integer, Result<Boolean, String>>> addToCartFunc) {
        this.getProductPriceFunc = getProductPriceFunc;
        this.addToCartFunc = addToCartFunc;
    }

    /**
     * Gets the price of a product in the sales context
     */
    public Result<BigDecimal, String> getProductPrice(SalesProductId productId) {
        return SalesBusinessFunctions.getProductPrice(productId, getProductPriceFunc);
    }

    /**
     * Adds a product to cart in the sales context
     */
    public Result<Boolean, String> addToCart(SalesProductId productId, int quantity) {
        return SalesBusinessFunctions.addToCart(productId, quantity, addToCartFunc);
    }
}