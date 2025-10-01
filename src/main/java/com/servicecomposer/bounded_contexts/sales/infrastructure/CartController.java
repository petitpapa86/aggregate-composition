package com.servicecomposer.bounded_contexts.sales.infrastructure;

import com.servicecomposer.bounded_contexts.sales.domain.models.Cart;
import com.servicecomposer.bounded_contexts.sales.domain.models.CartId;
import com.servicecomposer.bounded_contexts.sales.domain.models.CartItemId;
import com.servicecomposer.bounded_contexts.sales.domain.models.ProductId;
import com.servicecomposer.bounded_contexts.sales.domain.services.CartService;
import com.servicecomposer.shared.kernel.Money;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * Cart Controller - Handles shopping cart operations.
 * Provides endpoints for adding, updating, and removing cart items.
 */
@RestController
@RequestMapping("/api/sales/cart")
@RequiredArgsConstructor
@Slf4j
public class CartController {

    private final CartService cartService;

    /**
     * Adds a product to the shopping cart.
     */
    @PostMapping("/{cartId}/items")
    public ResponseEntity<Map<String, Object>> addItemToCart(
            @PathVariable String cartId,
            @RequestParam Long productId,
            @RequestParam int quantity) {

        log.info("Adding product {} to cart {} with quantity {}", productId, cartId, quantity);

        Map<String, Object> response = new HashMap<>();
        response.put("cartId", cartId);

        try {
            Cart updatedCart = cartService.addItemToCart(
                CartId.of(cartId),
                ProductId.of(productId),
                quantity
            );

            response.put("status", "ITEM_ADDED");
            response.put("itemCount", updatedCart.getItems().size());
            response.put("totalAmount", updatedCart.getTotalAmount().getAmount().doubleValue());
            response.put("currency", updatedCart.getTotalAmount().getCurrencyCode());

            log.info("Product {} added to cart {}. New item count: {}",
                    productId, cartId, updatedCart.getItems().size());

            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            log.warn("Failed to add product {} to cart {}: {}", productId, cartId, e.getMessage());
            response.put("status", "FAILED");
            response.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        } catch (Exception e) {
            log.error("Error adding product {} to cart {}: {}", productId, cartId, e.getMessage());
            response.put("status", "FAILED");
            response.put("error", "Failed to add item to cart: " + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * Updates the quantity of an item in the cart.
     */
    @PutMapping("/{cartId}/items/{itemId}")
    public ResponseEntity<Map<String, Object>> updateItemQuantity(
            @PathVariable String cartId,
            @PathVariable Long itemId,
            @RequestParam int quantity) {

        log.info("Updating item {} in cart {} to quantity {}", itemId, cartId, quantity);

        Map<String, Object> response = new HashMap<>();
        response.put("cartId", cartId);
        response.put("itemId", itemId);

        try {
            Cart updatedCart = cartService.updateItemQuantity(
                CartId.of(cartId),
                CartItemId.of(itemId),
                quantity
            );

            response.put("status", "QUANTITY_UPDATED");
            response.put("newQuantity", quantity);
            response.put("itemCount", updatedCart.getItems().size());
            response.put("totalAmount", updatedCart.getTotalAmount().getAmount().doubleValue());
            response.put("currency", updatedCart.getTotalAmount().getCurrencyCode());

            log.info("Item {} quantity updated to {} in cart {}", itemId, quantity, cartId);

            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            log.warn("Failed to update item {} in cart {}: {}", itemId, cartId, e.getMessage());
            response.put("status", "FAILED");
            response.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        } catch (Exception e) {
            log.error("Error updating item {} in cart {}: {}", itemId, cartId, e.getMessage());
            response.put("status", "FAILED");
            response.put("error", "Failed to update item quantity: " + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * Removes an item from the cart.
     */
    @DeleteMapping("/{cartId}/items/{itemId}")
    public ResponseEntity<Map<String, Object>> removeItemFromCart(
            @PathVariable String cartId,
            @PathVariable Long itemId) {

        log.info("Removing item {} from cart {}", itemId, cartId);

        Map<String, Object> response = new HashMap<>();
        response.put("cartId", cartId);
        response.put("itemId", itemId);

        try {
            Cart updatedCart = cartService.removeItemFromCart(
                CartId.of(cartId),
                CartItemId.of(itemId)
            );

            response.put("status", "ITEM_REMOVED");
            response.put("itemCount", updatedCart.getItems().size());
            response.put("totalAmount", updatedCart.getTotalAmount().getAmount().doubleValue());
            response.put("currency", updatedCart.getTotalAmount().getCurrencyCode());

            log.info("Item {} removed from cart {}. Remaining items: {}",
                    itemId, cartId, updatedCart.getItems().size());

            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            log.warn("Failed to remove item {} from cart {}: {}", itemId, cartId, e.getMessage());
            response.put("status", "FAILED");
            response.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        } catch (Exception e) {
            log.error("Error removing item {} from cart {}: {}", itemId, cartId, e.getMessage());
            response.put("status", "FAILED");
            response.put("error", "Failed to remove item from cart: " + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * Clears all items from the cart.
     */
    @DeleteMapping("/{cartId}/items")
    public ResponseEntity<Map<String, Object>> clearCart(@PathVariable String cartId) {

        log.info("Clearing all items from cart {}", cartId);

        Map<String, Object> response = new HashMap<>();
        response.put("cartId", cartId);

        try {
            Cart clearedCart = cartService.clearCart(CartId.of(cartId));

            response.put("status", "CART_CLEARED");
            response.put("itemCount", clearedCart.getItems().size());
            response.put("totalAmount", clearedCart.getTotalAmount().getAmount().doubleValue());
            response.put("currency", clearedCart.getTotalAmount().getCurrencyCode());

            log.info("Cart {} cleared successfully", cartId);

            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            log.warn("Failed to clear cart {}: {}", cartId, e.getMessage());
            response.put("status", "FAILED");
            response.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        } catch (Exception e) {
            log.error("Error clearing cart {}: {}", cartId, e.getMessage());
            response.put("status", "FAILED");
            response.put("error", "Failed to clear cart: " + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * Gets the cart total amount.
     */
    @GetMapping("/{cartId}/total")
    public ResponseEntity<Map<String, Object>> getCartTotal(@PathVariable String cartId) {

        log.debug("Getting total for cart {}", cartId);

        Map<String, Object> response = new HashMap<>();
        response.put("cartId", cartId);

        try {
            Money total = cartService.calculateTotal(CartId.of(cartId));

            response.put("totalAmount", total.getAmount().doubleValue());
            response.put("currency", total.getCurrencyCode());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Error getting total for cart {}: {}", cartId, e.getMessage());
            response.put("status", "FAILED");
            response.put("error", "Failed to calculate cart total: " + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }
}