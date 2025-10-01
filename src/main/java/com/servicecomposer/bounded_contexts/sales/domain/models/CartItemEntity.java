package com.servicecomposer.bounded_contexts.sales.domain.models;

import com.servicecomposer.shared.kernel.Money;
import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * JPA entity for storing cart items.
 */
@Entity
@Table(name = "cart_items")
@Data
@NoArgsConstructor
public class CartItemEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cart_id", nullable = false)
    private CartEntity cart;

    @Column(name = "cart_item_id", nullable = false)
    private String cartItemId;

    @Column(name = "product_id", nullable = false)
    private String productId;

    @Column(name = "quantity", nullable = false)
    private int quantity;

    @Embedded
    @AttributeOverrides({
        @AttributeOverride(name = "amount", column = @Column(name = "unit_price_amount")),
        @AttributeOverride(name = "currency", column = @Column(name = "unit_price_currency"))
    })
    private Money unitPrice;

    @Embedded
    @AttributeOverrides({
        @AttributeOverride(name = "amount", column = @Column(name = "total_price_amount")),
        @AttributeOverride(name = "currency", column = @Column(name = "total_price_currency"))
    })
    private Money totalPrice;

    public CartItemEntity(Long id, String cartItemId, String productId, int quantity,
                         Money unitPrice, Money totalPrice) {
        this.id = id;
        this.cartItemId = cartItemId;
        this.productId = productId;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.totalPrice = totalPrice;
    }

    public static CartItemEntity fromDomain(CartItem cartItem) {
        Long itemId = cartItem.getId() != null ? cartItem.getId().getValue() : null;
        String cartItemId = itemId != null ? itemId.toString() : String.valueOf(System.currentTimeMillis());
        return new CartItemEntity(
            itemId,
            cartItemId,
            cartItem.getProductId().getValue().toString(),
            cartItem.getQuantity(),
            cartItem.getUnitPrice(),
            cartItem.getTotalPrice()
        );
    }

    public void setCart(CartEntity cart) {
        this.cart = cart;
    }

    public CartItem toDomain() {
        return new CartItem(
            CartItemId.of(Long.valueOf(cartItemId)),
            ProductId.of(Long.valueOf(productId)),
            quantity,
            unitPrice
        );
    }
}