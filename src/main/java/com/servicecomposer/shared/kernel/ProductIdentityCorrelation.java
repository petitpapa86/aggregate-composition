package com.servicecomposer.shared.kernel;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Correlation entity that maps product identities across bounded contexts.
 * This enables translation between context-specific product IDs.
 */
@Entity
@Table(name = "product_identity_correlations")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ProductIdentityCorrelation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "correlation_id", unique = true, nullable = false)
    private String correlationId; // Shared correlation ID: "CORR-12345"

    @Column(name = "sales_product_id")
    private String salesProductId; // "SALES-123"

    @Column(name = "marketing_product_id")
    private String marketingProductId; // "MKT-456"

    @Column(name = "inventory_product_id")
    private String inventoryProductId; // "INV-789"

    @Column(name = "shipping_product_id")
    private String shippingProductId; // "SHIP-101"

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    // Factory methods
    public static ProductIdentityCorrelation create(String correlationId) {
        LocalDateTime now = LocalDateTime.now();
        return new ProductIdentityCorrelation(null, correlationId, null, null, null, null, now, now);
    }

    // Business methods
    public void setSalesProductId(String salesProductId) {
        this.salesProductId = salesProductId;
        this.updatedAt = LocalDateTime.now();
    }

    public void setMarketingProductId(String marketingProductId) {
        this.marketingProductId = marketingProductId;
        this.updatedAt = LocalDateTime.now();
    }

    public void setInventoryProductId(String inventoryProductId) {
        this.inventoryProductId = inventoryProductId;
        this.updatedAt = LocalDateTime.now();
    }

    public void setShippingProductId(String shippingProductId) {
        this.shippingProductId = shippingProductId;
        this.updatedAt = LocalDateTime.now();
    }

    // Query methods
    public boolean hasSalesId() {
        return salesProductId != null;
    }

    public boolean hasMarketingId() {
        return marketingProductId != null;
    }

    public boolean hasInventoryId() {
        return inventoryProductId != null;
    }

    public boolean hasShippingId() {
        return shippingProductId != null;
    }
}