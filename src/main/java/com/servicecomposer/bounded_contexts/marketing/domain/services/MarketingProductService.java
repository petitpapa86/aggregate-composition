package com.servicecomposer.bounded_contexts.marketing.domain.services;

import com.servicecomposer.bounded_contexts.marketing.domain.models.MarketingProductId;
import com.servicecomposer.shared.kernel.Result;
import org.springframework.stereotype.Service;

import java.util.function.Function;

/**
 * Domain Service for Marketing context product operations using closure-based architecture.
 * Uses functional dependency injection for enhanced testability.
 */
@Service
public class MarketingProductService {

    private final Function<MarketingProductId, Result<Boolean, String>> validateProductFunc;

    // Constructor with closure-based dependency injection
    public MarketingProductService() {
        // Use default validation logic - in real implementation, this could be injected
        this.validateProductFunc = MarketingBusinessFunctions.createDefaultValidationLogic();
    }

    // Constructor for testing with custom validation logic
    public MarketingProductService(Function<MarketingProductId, Result<Boolean, String>> validateProductFunc) {
        this.validateProductFunc = validateProductFunc;
    }

    /**
     * Validates if a product is available for purchase in the marketing context.
     */
    public Result<Boolean, String> validateProduct(MarketingProductId productId) {
        return MarketingBusinessFunctions.validateProduct(productId, validateProductFunc);
    }
}