package com.servicecomposer.bounded_contexts.sales.domain.services;

import com.servicecomposer.bounded_contexts.sales.domain.models.*;
import com.servicecomposer.shared.kernel.Result;
import com.servicecomposer.shared.kernel.Money;

import java.util.Optional;
import java.util.function.Function;

/**
 * Pure business functions for cart operations.
 * All functions are pure and take dependencies as parameters for testability.
 */
public class CartBusinessFunctions {

    /**
     * Gets a cart by ID - pure business function.
     */
    public static Result<Optional<Cart>, String> getCart(
            CartId cartId,
            Function<CartId, Result<Optional<Cart>, String>> findCartFunc) {

        return findCartFunc.apply(cartId);
    }

    /**
     * Creates a new empty cart - pure business function.
     */
    public static Result<Cart, String> createCart(
            CartId cartId,
            Function<Cart, Result<Cart, String>> saveCartFunc) {

        Cart cart = Cart.create(cartId);
        return saveCartFunc.apply(cart);
    }

    /**
     * Adds an item to the cart - pure business function.
     */
    public static Result<Cart, String> addItemToCart(
            CartId cartId,
            ProductId productId,
            int quantity,
            Function<CartId, Result<Optional<Cart>, String>> findCartFunc,
            Function<ProductId, Result<Money, String>> getPriceFunc,
            Function<Cart, Result<Cart, String>> saveCartFunc) {

        // Get the cart
        Result<Optional<Cart>, String> cartResult = findCartFunc.apply(cartId);
        if (cartResult.isFailure()) {
            return Result.failure(cartResult.getError());
        }

        Optional<Cart> cartOptional = cartResult.getValue();
        Cart cart = cartOptional.orElseGet(() -> Cart.create(cartId));

        // Get the price
        Result<Money, String> priceResult = getPriceFunc.apply(productId);
        if (priceResult.isFailure()) {
            return Result.failure(priceResult.getError());
        }

        Money price = priceResult.getValue();

        // Create cart item and add to cart
        CartItem cartItem = CartItem.create(productId, quantity, price);
        Cart updatedCart = cart.addItem(cartItem);

        // Save the cart
        return saveCartFunc.apply(updatedCart);
    }

    /**
     * Updates the quantity of an item in the cart - pure business function.
     */
    public static Result<Cart, String> updateItemQuantity(
            CartId cartId,
            CartItemId itemId,
            int newQuantity,
            Function<CartId, Result<Optional<Cart>, String>> findCartFunc,
            Function<Cart, Result<Cart, String>> saveCartFunc) {

        // Get the cart
        Result<Optional<Cart>, String> cartResult = findCartFunc.apply(cartId);
        if (cartResult.isFailure()) {
            return Result.failure(cartResult.getError());
        }

        Optional<Cart> cartOptional = cartResult.getValue();
        if (cartOptional.isEmpty()) {
            return Result.failure("Cart not found: " + cartId);
        }

        Cart cart = cartOptional.get();

        // Find the existing item
        CartItem existingItem = cart.getItems().stream()
                .filter(item -> itemId.equals(item.getId()))
                .findFirst()
                .orElse(null);

        if (existingItem == null) {
            return Result.failure("Cart item not found: " + itemId);
        }

        // Update the item
        CartItem updatedItem = existingItem.updateQuantity(newQuantity);
        Cart updatedCart = cart.updateItem(updatedItem);

        // Save the cart
        return saveCartFunc.apply(updatedCart);
    }

    /**
     * Removes an item from the cart - pure business function.
     */
    public static Result<Cart, String> removeItemFromCart(
            CartId cartId,
            CartItemId itemId,
            Function<CartId, Result<Optional<Cart>, String>> findCartFunc,
            Function<Cart, Result<Cart, String>> saveCartFunc) {

        // Get the cart
        Result<Optional<Cart>, String> cartResult = findCartFunc.apply(cartId);
        if (cartResult.isFailure()) {
            return Result.failure(cartResult.getError());
        }

        Optional<Cart> cartOptional = cartResult.getValue();
        if (cartOptional.isEmpty()) {
            return Result.failure("Cart not found: " + cartId);
        }

        Cart cart = cartOptional.get();

        // Remove the item
        Cart updatedCart = cart.removeItem(itemId);

        // Save the cart
        return saveCartFunc.apply(updatedCart);
    }

    /**
     * Clears all items from the cart - pure business function.
     */
    public static Result<Cart, String> clearCart(
            CartId cartId,
            Function<CartId, Result<Optional<Cart>, String>> findCartFunc,
            Function<Cart, Result<Cart, String>> saveCartFunc) {

        // Get the cart
        Result<Optional<Cart>, String> cartResult = findCartFunc.apply(cartId);
        if (cartResult.isFailure()) {
            return Result.failure(cartResult.getError());
        }

        Optional<Cart> cartOptional = cartResult.getValue();
        if (cartOptional.isEmpty()) {
            return Result.failure("Cart not found: " + cartId);
        }

        Cart cart = cartOptional.get();

        // Create empty cart
        Cart emptyCart = new Cart(cart.getId(), java.util.Collections.emptyList(),
                                cart.getCreatedAt(), java.time.LocalDateTime.now());

        // Save the cart
        return saveCartFunc.apply(emptyCart);
    }

    /**
     * Calculates the total amount of the cart - pure business function.
     */
    public static Result<Money, String> calculateTotal(
            CartId cartId,
            Function<CartId, Result<Optional<Cart>, String>> findCartFunc) {

        // Get the cart
        Result<Optional<Cart>, String> cartResult = findCartFunc.apply(cartId);
        if (cartResult.isFailure()) {
            return Result.failure(cartResult.getError());
        }

        Optional<Cart> cartOptional = cartResult.getValue();
        Money total = cartOptional.map(Cart::getTotalAmount)
                                  .orElse(Money.zero("USD"));

        return Result.success(total);
    }
}