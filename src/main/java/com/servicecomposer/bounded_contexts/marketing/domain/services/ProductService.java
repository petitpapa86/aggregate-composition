package com.servicecomposer.bounded_contexts.marketing.domain.services;

import com.servicecomposer.bounded_contexts.marketing.domain.models.ProductDetails;
import com.servicecomposer.bounded_contexts.marketing.infrastructure.repositories.ProductRepositoryFunctions;
import com.servicecomposer.bounded_contexts.sales.domain.models.ProductId;
import com.servicecomposer.shared.kernel.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Domain service for managing product information in the marketing context.
 * Handles product details, search, and display-related operations.
 * Uses closure-based architecture for functional dependency injection.
 */
@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepositoryFunctions productRepositoryFunctions;

    /**
     * Gets product details by ID.
     */
    public Result<Optional<ProductDetails>, String> getProductDetails(ProductId productId) {
        return ProductBusinessFunctions.getProductDetails(
                productId,
                productRepositoryFunctions.createFindProductByIdFunc()
        );
    }

    /**
     * Gets multiple products by IDs.
     */
    public Result<List<ProductDetails>, String> getProductsByIds(List<ProductId> productIds) {
        return ProductBusinessFunctions.getProductsByIds(
                productIds,
                productRepositoryFunctions.createFindProductsByIdsFunc()
        );
    }

    /**
     * Searches products by query string.
     */
    public Result<List<ProductDetails>, String> searchProducts(String query) {
        return ProductBusinessFunctions.searchProducts(
                query,
                productRepositoryFunctions.createSearchProductsFunc()
        );
    }

    /**
     * Gets featured products.
     */
    public Result<List<ProductDetails>, String> getFeaturedProducts() {
        return ProductBusinessFunctions.getFeaturedProducts(
                productRepositoryFunctions.createFindFeaturedProductsFunc()
        );
    }

    /**
     * Gets products by category.
     */
    public Result<List<ProductDetails>, String> getProductsByCategory(String category) {
        return ProductBusinessFunctions.getProductsByCategory(
                category,
                productRepositoryFunctions.createFindProductsByCategoryFunc()
        );
    }

    /**
     * Increments view count for a product.
     */
    public Result<Void, String> incrementViewCount(ProductId productId) {
        return ProductBusinessFunctions.incrementViewCount(
                productId,
                productRepositoryFunctions.createFindProductByIdFunc(),
                productRepositoryFunctions.createSaveProductFunc()
        );
    }

    /**
     * Updates product rating and review count.
     */
    public Result<Void, String> updateRating(ProductId productId, Double rating, int reviewCount) {
        return ProductBusinessFunctions.updateRating(
                productId,
                rating,
                reviewCount,
                productRepositoryFunctions.createFindProductByIdFunc(),
                productRepositoryFunctions.createSaveProductFunc()
        );
    }

    /**
     * Checks if a product exists and is active.
     */
    public Result<Boolean, String> isProductAvailable(ProductId productId) {
        return ProductBusinessFunctions.isProductAvailable(
                productId,
                productRepositoryFunctions.createFindProductByIdFunc()
        );
    }
}