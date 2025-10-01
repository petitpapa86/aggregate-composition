package com.servicecomposer.bounded_contexts.inventory.domain.models;

import com.servicecomposer.bounded_contexts.sales.domain.models.ProductId;
import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Stock item JPA entity for the inventory bounded context.
 * Manages inventory levels, reservations, and stock tracking.
 */
@Entity
@Table(name = "stock_items")
@Data
@NoArgsConstructor
public class StockItem {
    @Id
    @Column(name = "product_id")
    private String productId;

    @Column(name = "inventory", nullable = false)
    private int inventory; // Total available inventory

    @Column(name = "reserved_quantity", nullable = false)
    private int reservedQuantity; // Currently reserved

    @Column(name = "minimum_stock_level", nullable = false)
    private int minimumStockLevel; // Alert threshold

    @Column(name = "restock_threshold", nullable = false)
    private int restockThreshold; // When to reorder

    @Column(name = "last_updated", nullable = false)
    private LocalDateTime lastUpdated;

    public StockItem(String productId, int inventory, int reservedQuantity,
                    int minimumStockLevel, int restockThreshold, LocalDateTime lastUpdated) {
        this.productId = productId;
        this.inventory = inventory;
        this.reservedQuantity = reservedQuantity;
        this.minimumStockLevel = minimumStockLevel;
        this.restockThreshold = restockThreshold;
        this.lastUpdated = lastUpdated;
    }

    public static StockItem create(ProductId productId, int initialInventory) {
        return new StockItem(productId.getValue().toString(), initialInventory, 0, 5, 10, LocalDateTime.now());
    }

    /**
     * Gets the available inventory (total - reserved).
     */
    public int getAvailableInventory() {
        return inventory - reservedQuantity;
    }

    /**
     * Checks if the item is in stock.
     */
    public boolean isInStock() {
        return getAvailableInventory() > 0;
    }

    /**
     * Checks if stock is low (below minimum level).
     */
    public boolean isLowStock() {
        return getAvailableInventory() <= minimumStockLevel;
    }

    /**
     * Checks if item needs restocking.
     */
    public boolean needsRestocking() {
        return getAvailableInventory() <= restockThreshold;
    }

    /**
     * Reserves quantity for a cart/order.
     */
    public void reserve(int quantity) {
        if (quantity > getAvailableInventory()) {
            throw new IllegalArgumentException("Insufficient inventory for reservation");
        }
        this.reservedQuantity += quantity;
        this.lastUpdated = LocalDateTime.now();
    }

    /**
     * Releases a reservation.
     */
    public void releaseReservation(int quantity) {
        if (quantity > reservedQuantity) {
            throw new IllegalArgumentException("Cannot release more than reserved quantity");
        }
        this.reservedQuantity -= quantity;
        this.lastUpdated = LocalDateTime.now();
    }

    /**
     * Confirms a reservation (reduces actual inventory).
     */
    public void confirmReservation(int quantity) {
        if (quantity > reservedQuantity) {
            throw new IllegalArgumentException("Cannot confirm more than reserved quantity");
        }
        this.inventory -= quantity;
        this.reservedQuantity -= quantity;
        this.lastUpdated = LocalDateTime.now();
    }

    /**
     * Adds inventory (restocking).
     */
    public void addInventory(int quantity) {
        this.inventory += quantity;
        this.lastUpdated = LocalDateTime.now();
    }

    /**
     * Updates stock levels.
     */
    public void updateStockLevels(int minimumStockLevel, int restockThreshold) {
        this.minimumStockLevel = minimumStockLevel;
        this.restockThreshold = restockThreshold;
        this.lastUpdated = LocalDateTime.now();
    }
}