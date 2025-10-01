package com.servicecomposer.bounded_contexts.shipping.domain.models;

import com.servicecomposer.bounded_contexts.sales.domain.models.CartId;
import com.servicecomposer.bounded_contexts.sales.domain.models.ProductId;
import com.servicecomposer.shared.kernel.Money;
import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * JPA entity for storing shipping calculations.
 */
@Entity
@Table(name = "shipping_calculations")
@Data
@NoArgsConstructor
public class ShippingCalculationEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private String id;

    @Column(name = "cart_id", nullable = false)
    private String cartId;

    @Column(name = "product_id", nullable = false)
    private String productId;

    @Column(name = "request_id", nullable = false)
    private String requestId;

    @Column(name = "shipping_option", nullable = false)
    private String shippingOption;

    @Column(name = "estimated_delivery", nullable = false)
    private LocalDateTime estimatedDelivery;

    @Embedded
    private Money cost;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public ShippingCalculationEntity(String cartId, String productId, String requestId,
                                   String shippingOption, LocalDateTime estimatedDelivery, Money cost) {
        this.cartId = cartId;
        this.productId = productId;
        this.requestId = requestId;
        this.shippingOption = shippingOption;
        this.estimatedDelivery = estimatedDelivery;
        this.cost = cost;
        this.createdAt = LocalDateTime.now();
    }

    public static ShippingCalculationEntity create(CartId cartId, ProductId productId, String requestId,
                                                 String shippingOption, LocalDateTime estimatedDelivery, Money cost) {
        return new ShippingCalculationEntity(
            cartId.getValue(),
            productId.getValue().toString(),
            requestId,
            shippingOption,
            estimatedDelivery,
            cost
        );
    }
}