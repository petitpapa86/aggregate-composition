package com.servicecomposer.bounded_contexts.sales.infrastructure.repositories;

import com.servicecomposer.bounded_contexts.sales.domain.models.*;
import com.servicecomposer.shared.kernel.Result;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.function.Function;

/**
 * Repository function factories for sales operations.
 * Provides functional interfaces for cart operations.
 */
@Component
public class SalesRepositoryFunctions {

    private final JpaCartRepository repository;

    public SalesRepositoryFunctions(JpaCartRepository repository) {
        this.repository = repository;
    }

    /**
     * Creates a function to find a cart by ID.
     */
    public Function<CartId, Result<Optional<Cart>, String>> createFindCartByIdFunc() {
        return cartId -> {
            try {
                Optional<CartEntity> entity = repository.findByCartIdWithItems(cartId.getValue());
                Optional<Cart> cart = entity.map(CartEntity::toDomain);
                return Result.success(cart);
            } catch (Exception e) {
                return Result.failure("Failed to find cart: " + e.getMessage());
            }
        };
    }

    /**
     * Creates a function to save a cart.
     */
    public Function<Cart, Result<Cart, String>> createSaveCartFunc() {
        return cart -> {
            try {
                CartEntity entity = CartEntity.fromDomain(cart);
                CartEntity savedEntity = repository.save(entity);
                Cart savedCart = savedEntity.toDomain();
                return Result.success(savedCart);
            } catch (Exception e) {
                return Result.failure("Failed to save cart: " + e.getMessage());
            }
        };
    }
}