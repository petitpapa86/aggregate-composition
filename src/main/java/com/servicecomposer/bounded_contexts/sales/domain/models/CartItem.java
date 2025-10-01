package com.servicecomposer.bounded_contexts.sales.domain.models;

import com.servicecomposer.shared.kernel.Money;
import lombok.Data;

/**
 * Cart item entity representing an item in a shopping cart.
 */
@Data
public class CartItem {
    private final CartItemId id;
    private final ProductId productId;
    private final int quantity;
    private final Money unitPrice;
    private final Money totalPrice;

    public CartItem(CartItemId id, ProductId productId, int quantity, Money unitPrice) {
        this.id = id;
        this.productId = productId;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.totalPrice = unitPrice.multiply(quantity);
    }

    public static CartItem create(ProductId productId, int quantity, Money unitPrice) {
        return new CartItem(null, productId, quantity, unitPrice);
    }

    public CartItem updateQuantity(int newQuantity) {
        return new CartItem(id, productId, newQuantity, unitPrice);
    }

    public CartItem updateUnitPrice(Money newUnitPrice) {
        return new CartItem(id, productId, quantity, newUnitPrice);
    }

    public boolean isValid() {
        return quantity > 0 && unitPrice.getAmount().compareTo(java.math.BigDecimal.ZERO) > 0;
    }
}