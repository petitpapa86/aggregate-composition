package com.servicecomposer.bounded_contexts.sales.domain.models;

import com.servicecomposer.shared.kernel.Money;
import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * JPA entity for storing product prices.
 */
@Entity
@Table(name = "product_prices")
@Data
@NoArgsConstructor
public class ProductPriceEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Embedded
    @AttributeOverrides({
        @AttributeOverride(name = "amount", column = @Column(name = "price_amount")),
        @AttributeOverride(name = "currency", column = @Column(name = "price_currency"))
    })
    private Money price;

    @Column(name = "is_active", nullable = false)
    private boolean isActive;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public ProductPriceEntity(Long id, Long productId, Money price, boolean isActive,
                             LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.productId = productId;
        this.price = price;
        this.isActive = isActive;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static ProductPriceEntity create(ProductId productId, Money price) {
        LocalDateTime now = LocalDateTime.now();
        return new ProductPriceEntity(null, productId.getValue(), price, true, now, now);
    }

    public ProductPrice toDomain() {
        return new ProductPrice(id, ProductId.of(productId), price, isActive, createdAt, updatedAt);
    }

    public static ProductPriceEntity fromDomain(ProductPrice productPrice) {
        return new ProductPriceEntity(
            productPrice.getId(),
            productPrice.getProductId().getValue(),
            productPrice.getPrice(),
            productPrice.isActive(),
            productPrice.getCreatedAt(),
            productPrice.getUpdatedAt()
        );
    }
}