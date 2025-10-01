package com.servicecomposer.bounded_contexts.sales.domain.models;

import com.servicecomposer.shared.kernel.Money;
import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * JPA entity for storing shopping carts.
 */
@Entity
@Table(name = "carts")
@Data
@NoArgsConstructor
public class CartEntity {
    @Id
    @Column(name = "cart_id")
    private String cartId;

    @OneToMany(mappedBy = "cart", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    private List<CartItemEntity> items;

    @Embedded
    private Money totalAmount;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public CartEntity(String cartId, List<CartItemEntity> items, Money totalAmount,
                     LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.cartId = cartId;
        this.items = items != null ? new ArrayList<>(items) : new ArrayList<>();
        this.totalAmount = totalAmount;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static CartEntity create(CartId cartId) {
        LocalDateTime now = LocalDateTime.now();
        return new CartEntity(cartId.getValue(), new ArrayList<>(), Money.zero("USD"), now, now);
    }

    public Cart toDomain() {
        List<CartItem> domainItems = items.stream()
                .map(CartItemEntity::toDomain)
                .toList();
        return new Cart(CartId.of(cartId), domainItems, createdAt, updatedAt);
    }

    public static CartEntity fromDomain(Cart cart) {
        CartEntity entity = new CartEntity(cart.getId().getValue(), new ArrayList<>(), cart.getTotalAmount(),
                                          cart.getCreatedAt(), cart.getUpdatedAt());
        List<CartItemEntity> entityItems = cart.getItems().stream()
                .map(item -> {
                    CartItemEntity itemEntity = CartItemEntity.fromDomain(item);
                    itemEntity.setCart(entity);
                    return itemEntity;
                })
                .toList();
        entity.setItems(entityItems);
        return entity;
    }
}