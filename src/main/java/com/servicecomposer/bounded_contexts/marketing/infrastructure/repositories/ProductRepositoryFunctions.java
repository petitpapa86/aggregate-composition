package com.servicecomposer.bounded_contexts.marketing.infrastructure.repositories;

import com.servicecomposer.bounded_contexts.marketing.domain.models.*;
import com.servicecomposer.bounded_contexts.sales.domain.models.ProductId;
import com.servicecomposer.shared.kernel.Result;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * Repository function factories for product operations.
 * Provides functional interfaces for product operations.
 */
@Component
public class ProductRepositoryFunctions {

    private final JpaProductRepository repository;

    public ProductRepositoryFunctions(JpaProductRepository repository) {
        this.repository = repository;
    }

    /**
     * Creates a function to find product details by ID.
     */
    public Function<ProductId, Result<Optional<ProductDetails>, String>> createFindProductByIdFunc() {
        return productId -> {
            try {
                Optional<ProductDetailsEntity> entity = repository.findByProductId(productId.getValue().toString());
                Optional<ProductDetails> product = entity.map(ProductDetailsEntity::toDomain);
                return Result.success(product);
            } catch (Exception e) {
                return Result.failure("Failed to find product: " + e.getMessage());
            }
        };
    }

    /**
     * Creates a function to find multiple products by IDs.
     */
    public Function<List<ProductId>, Result<List<ProductDetails>, String>> createFindProductsByIdsFunc() {
        return productIds -> {
            try {
                List<String> ids = productIds.stream()
                        .map(id -> id.getValue().toString())
                        .toList();
                List<ProductDetailsEntity> entities = repository.findByProductIds(ids);
                List<ProductDetails> products = entities.stream()
                        .map(ProductDetailsEntity::toDomain)
                        .toList();
                return Result.success(products);
            } catch (Exception e) {
                return Result.failure("Failed to find products: " + e.getMessage());
            }
        };
    }

    /**
     * Creates a function to search products.
     */
    public Function<String, Result<List<ProductDetails>, String>> createSearchProductsFunc() {
        return query -> {
            try {
                List<ProductDetailsEntity> entities = repository.search(query);
                List<ProductDetails> products = entities.stream()
                        .map(ProductDetailsEntity::toDomain)
                        .toList();
                return Result.success(products);
            } catch (Exception e) {
                return Result.failure("Failed to search products: " + e.getMessage());
            }
        };
    }

    /**
     * Creates a function to find featured products.
     */
    public Function<Void, Result<List<ProductDetails>, String>> createFindFeaturedProductsFunc() {
        return unused -> {
            try {
                List<ProductDetailsEntity> entities = repository.findFeatured();
                List<ProductDetails> products = entities.stream()
                        .map(ProductDetailsEntity::toDomain)
                        .toList();
                return Result.success(products);
            } catch (Exception e) {
                return Result.failure("Failed to find featured products: " + e.getMessage());
            }
        };
    }

    /**
     * Creates a function to find products by category.
     */
    public Function<String, Result<List<ProductDetails>, String>> createFindProductsByCategoryFunc() {
        return category -> {
            try {
                List<ProductDetailsEntity> entities = repository.findByCategory(category);
                List<ProductDetails> products = entities.stream()
                        .map(ProductDetailsEntity::toDomain)
                        .toList();
                return Result.success(products);
            } catch (Exception e) {
                return Result.failure("Failed to find products by category: " + e.getMessage());
            }
        };
    }

    /**
     * Creates a function to save product details.
     */
    public Function<ProductDetails, Result<ProductDetails, String>> createSaveProductFunc() {
        return product -> {
            try {
                ProductDetailsEntity entity = ProductDetailsEntity.fromDomain(product);
                ProductDetailsEntity savedEntity = repository.save(entity);
                ProductDetails savedProduct = savedEntity.toDomain();
                return Result.success(savedProduct);
            } catch (Exception e) {
                return Result.failure("Failed to save product: " + e.getMessage());
            }
        };
    }
}