package com.servicecomposer.bounded_contexts.sales.domain.services;

import com.servicecomposer.bounded_contexts.sales.domain.models.*;
import com.servicecomposer.bounded_contexts.sales.infrastructure.repositories.SalesRepositoryFunctions;
import com.servicecomposer.shared.kernel.Result;
import com.servicecomposer.shared.kernel.Money;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.function.Function;

/**
 * Domain service for managing shopping carts.
 * Handles cart operations and business rules using closure-based architecture.
 */
@Service
@RequiredArgsConstructor
public class CartService {

    private final SalesRepositoryFunctions repositoryFunctions;
    private final ProductPriceService productPriceService;

    /**
     * Gets a cart by ID.
     */
    public Optional<Cart> getCart(CartId cartId) {
        Function<CartId, Result<Optional<Cart>, String>> findCartFunc = repositoryFunctions.createFindCartByIdFunc();
        Result<Optional<Cart>, String> result = CartBusinessFunctions.getCart(cartId, findCartFunc);

        if (result.isFailure()) {
            throw new RuntimeException("Failed to get cart: " + result.getError());
        }

        return result.getValue();
    }

    /**
     * Creates a new empty cart.
     */
    public Cart createCart(CartId cartId) {
        Function<Cart, Result<Cart, String>> saveCartFunc = repositoryFunctions.createSaveCartFunc();
        Result<Cart, String> result = CartBusinessFunctions.createCart(cartId, saveCartFunc);

        if (result.isFailure()) {
            throw new RuntimeException("Failed to create cart: " + result.getError());
        }

        return result.getValue();
    }

    /**
     * Adds an item to the cart.
     */
    public Cart addItemToCart(CartId cartId, ProductId productId, int quantity) {
        Function<CartId, Result<Optional<Cart>, String>> findCartFunc = repositoryFunctions.createFindCartByIdFunc();
        Function<Cart, Result<Cart, String>> saveCartFunc = repositoryFunctions.createSaveCartFunc();
        Function<ProductId, Result<Money, String>> getPriceFunc = this::getProductPrice;

        Result<Cart, String> result = CartBusinessFunctions.addItemToCart(
            cartId, productId, quantity, findCartFunc, getPriceFunc, saveCartFunc);

        if (result.isFailure()) {
            throw new RuntimeException("Failed to add item to cart: " + result.getError());
        }

        return result.getValue();
    }

    /**
     * Updates the quantity of an item in the cart.
     */
    public Cart updateItemQuantity(CartId cartId, CartItemId itemId, int newQuantity) {
        Function<CartId, Result<Optional<Cart>, String>> findCartFunc = repositoryFunctions.createFindCartByIdFunc();
        Function<Cart, Result<Cart, String>> saveCartFunc = repositoryFunctions.createSaveCartFunc();

        Result<Cart, String> result = CartBusinessFunctions.updateItemQuantity(
            cartId, itemId, newQuantity, findCartFunc, saveCartFunc);

        if (result.isFailure()) {
            throw new RuntimeException("Failed to update item quantity: " + result.getError());
        }

        return result.getValue();
    }

    /**
     * Removes an item from the cart.
     */
    public Cart removeItemFromCart(CartId cartId, CartItemId itemId) {
        Function<CartId, Result<Optional<Cart>, String>> findCartFunc = repositoryFunctions.createFindCartByIdFunc();
        Function<Cart, Result<Cart, String>> saveCartFunc = repositoryFunctions.createSaveCartFunc();

        Result<Cart, String> result = CartBusinessFunctions.removeItemFromCart(
            cartId, itemId, findCartFunc, saveCartFunc);

        if (result.isFailure()) {
            throw new RuntimeException("Failed to remove item from cart: " + result.getError());
        }

        return result.getValue();
    }

    /**
     * Clears all items from the cart.
     */
    public Cart clearCart(CartId cartId) {
        Function<CartId, Result<Optional<Cart>, String>> findCartFunc = repositoryFunctions.createFindCartByIdFunc();
        Function<Cart, Result<Cart, String>> saveCartFunc = repositoryFunctions.createSaveCartFunc();

        Result<Cart, String> result = CartBusinessFunctions.clearCart(
            cartId, findCartFunc, saveCartFunc);

        if (result.isFailure()) {
            throw new RuntimeException("Failed to clear cart: " + result.getError());
        }

        return result.getValue();
    }

    /**
     * Calculates the total amount of the cart.
     */
    public Money calculateTotal(CartId cartId) {
        Function<CartId, Result<Optional<Cart>, String>> findCartFunc = repositoryFunctions.createFindCartByIdFunc();

        Result<Money, String> result = CartBusinessFunctions.calculateTotal(cartId, findCartFunc);

        if (result.isFailure()) {
            throw new RuntimeException("Failed to calculate total: " + result.getError());
        }

        return result.getValue();
    }

    /**
     * Helper method to get product price using ProductPriceService.
     */
    private Result<Money, String> getProductPrice(ProductId productId) {
        Optional<Money> price = productPriceService.getActivePrice(productId);
        if (price.isEmpty()) {
            return Result.failure("Product has no active price: " + productId);
        }
        return Result.success(price.get());
    }
}