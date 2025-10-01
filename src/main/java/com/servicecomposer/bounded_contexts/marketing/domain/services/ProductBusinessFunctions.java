package com.servicecomposer.bounded_contexts.marketing.domain.services;

import com.servicecomposer.bounded_contexts.marketing.domain.models.ProductDetails;
import com.servicecomposer.bounded_contexts.sales.domain.models.ProductId;
import com.servicecomposer.shared.kernel.Result;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * Pure business functions for product operations.
 * All functions are pure and take dependencies as parameters for testability.
 */
public class ProductBusinessFunctions {

    /**
     * Gets product details by ID - pure business function.
     */
    public static Result<Optional<ProductDetails>, String> getProductDetails(
            ProductId productId,
            Function<ProductId, Result<Optional<ProductDetails>, String>> findProductFunc) {

        return findProductFunc.apply(productId);
    }

    /**
     * Gets multiple products by IDs - pure business function.
     */
    public static Result<List<ProductDetails>, String> getProductsByIds(
            List<ProductId> productIds,
            Function<List<ProductId>, Result<List<ProductDetails>, String>> findProductsFunc) {

        return findProductsFunc.apply(productIds);
    }

    /**
     * Searches products by query string - pure business function.
     */
    public static Result<List<ProductDetails>, String> searchProducts(
            String query,
            Function<String, Result<List<ProductDetails>, String>> searchFunc) {

        return searchFunc.apply(query);
    }

    /**
     * Gets featured products - pure business function.
     */
    public static Result<List<ProductDetails>, String> getFeaturedProducts(
            Function<Void, Result<List<ProductDetails>, String>> findFeaturedFunc) {

        return findFeaturedFunc.apply(null);
    }

    /**
     * Gets products by category - pure business function.
     */
    public static Result<List<ProductDetails>, String> getProductsByCategory(
            String category,
            Function<String, Result<List<ProductDetails>, String>> findByCategoryFunc) {

        return findByCategoryFunc.apply(category);
    }

    /**
     * Increments view count for a product - pure business function.
     */
    public static Result<Void, String> incrementViewCount(
            ProductId productId,
            Function<ProductId, Result<Optional<ProductDetails>, String>> findProductFunc,
            Function<ProductDetails, Result<ProductDetails, String>> saveProductFunc) {

        // Get the product
        Result<Optional<ProductDetails>, String> productResult = findProductFunc.apply(productId);
        if (productResult.isFailure()) {
            return Result.failure(productResult.getError());
        }

        Optional<ProductDetails> productOptional = productResult.getValue();
        if (productOptional.isEmpty()) {
            return Result.failure("Product not found: " + productId);
        }

        // Increment view count
        ProductDetails product = productOptional.get();
        ProductDetails updated = product.incrementViewCount();

        // Save the updated product
        Result<ProductDetails, String> saveResult = saveProductFunc.apply(updated);
        if (saveResult.isFailure()) {
            return Result.failure(saveResult.getError());
        }

        return Result.success(null);
    }

    /**
     * Updates product rating and review count - pure business function.
     */
    public static Result<Void, String> updateRating(
            ProductId productId,
            Double rating,
            int reviewCount,
            Function<ProductId, Result<Optional<ProductDetails>, String>> findProductFunc,
            Function<ProductDetails, Result<ProductDetails, String>> saveProductFunc) {

        // Get the product
        Result<Optional<ProductDetails>, String> productResult = findProductFunc.apply(productId);
        if (productResult.isFailure()) {
            return Result.failure(productResult.getError());
        }

        Optional<ProductDetails> productOptional = productResult.getValue();
        if (productOptional.isEmpty()) {
            return Result.failure("Product not found: " + productId);
        }

        // Update rating
        ProductDetails product = productOptional.get();
        ProductDetails updated = product.updateRating(rating, reviewCount);

        // Save the updated product
        Result<ProductDetails, String> saveResult = saveProductFunc.apply(updated);
        if (saveResult.isFailure()) {
            return Result.failure(saveResult.getError());
        }

        return Result.success(null);
    }

    /**
     * Checks if a product exists and is active - pure business function.
     */
    public static Result<Boolean, String> isProductAvailable(
            ProductId productId,
            Function<ProductId, Result<Optional<ProductDetails>, String>> findProductFunc) {

        Result<Optional<ProductDetails>, String> productResult = findProductFunc.apply(productId);
        if (productResult.isFailure()) {
            return Result.failure(productResult.getError());
        }

        Optional<ProductDetails> product = productResult.getValue();
        return Result.success(product.map(ProductDetails::isAvailable).orElse(false));
    }
}