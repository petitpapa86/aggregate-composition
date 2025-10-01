package com.servicecomposer.bounded_contexts.inventory.domain.services;

import com.servicecomposer.bounded_contexts.inventory.domain.models.InventoryProductId;
import com.servicecomposer.bounded_contexts.inventory.domain.models.StockItem;
import com.servicecomposer.bounded_contexts.inventory.infrastructure.repositories.InventoryRepositoryFunctions;
import com.servicecomposer.bounded_contexts.sales.domain.models.ProductId;
import com.servicecomposer.shared.kernel.Result;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * Domain service for managing inventory using closure-based architecture.
 * Uses functional dependency injection for enhanced testability.
 */
@Service
public class InventoryService {

    // Function dependencies injected as closures
    private final Function<ProductId, Result<Optional<StockItem>, String>> findByProductId;
    private final Function<List<ProductId>, Result<List<StockItem>, String>> findByProductIds;
    private final Function<Void, Result<List<StockItem>, String>> findLowStockItems;
    private final Function<Void, Result<List<StockItem>, String>> findItemsNeedingRestock;
    private final Function<StockItem, Result<StockItem, String>> saveStockItem;

    // Constructor with closure-based dependency injection
    public InventoryService(InventoryRepositoryFunctions repoFunctions) {
        this.findByProductId = repoFunctions.createFindByProductIdFunc();
        this.findByProductIds = repoFunctions.createFindByProductIdsFunc();
        this.findLowStockItems = repoFunctions.createFindLowStockItemsFunc();
        this.findItemsNeedingRestock = repoFunctions.createFindItemsNeedingRestockFunc();
        this.saveStockItem = repoFunctions.createSaveStockItemFunc();
    }

    /**
     * Gets stock item by product ID.
     */
    public Optional<StockItem> getStockItem(ProductId productId) {
        Result<Optional<StockItem>, String> result = InventoryBusinessFunctions.getStockItem(productId, findByProductId);
        return result.getValue(); // In real implementation, handle errors properly
    }

    /**
     * Gets multiple stock items by product IDs.
     */
    public List<StockItem> getStockItems(List<ProductId> productIds) {
        Result<List<StockItem>, String> result = InventoryBusinessFunctions.getStockItems(productIds, findByProductIds);
        return result.getValue(); // In real implementation, handle errors properly
    }

    /**
     * Checks if a product is in stock.
     */
    public boolean isInStock(ProductId productId) {
        Result<Boolean, String> result = InventoryBusinessFunctions.isInStock(productId, findByProductId);
        return result.getValue(); // In real implementation, handle errors properly
    }

    /**
     * Checks if a product has sufficient stock for the requested quantity.
     */
    public boolean hasSufficientStock(ProductId productId, int quantity) {
        Result<Boolean, String> result = InventoryBusinessFunctions.hasSufficientStock(productId, quantity, findByProductId);
        return result.getValue(); // In real implementation, handle errors properly
    }

    /**
     * Reserves inventory for a cart/order.
     */
    public StockItem reserveInventory(ProductId productId, int quantity, String requestId) {
        Result<StockItem, String> result = InventoryBusinessFunctions.reserveInventory(
                productId, quantity, requestId, findByProductId, saveStockItem);
        return result.getValue(); // In real implementation, handle errors properly
    }

    /**
     * Releases a reservation.
     */
    public StockItem releaseReservation(ProductId productId, int quantity) {
        Result<StockItem, String> result = InventoryBusinessFunctions.releaseReservation(
                productId, quantity, findByProductId, saveStockItem);
        return result.getValue(); // In real implementation, handle errors properly
    }

    /**
     * Confirms a reservation (reduces actual inventory).
     */
    public StockItem confirmReservation(ProductId productId, int quantity) {
        Result<StockItem, String> result = InventoryBusinessFunctions.confirmReservation(
                productId, quantity, findByProductId, saveStockItem);
        return result.getValue(); // In real implementation, handle errors properly
    }

    /**
     * Adds inventory (restocking).
     */
    public StockItem addInventory(ProductId productId, int quantity) {
        Result<StockItem, String> result = InventoryBusinessFunctions.addInventory(
                productId, quantity, findByProductId, saveStockItem);
        return result.getValue(); // In real implementation, handle errors properly
    }

    /**
     * Gets low stock items that need attention.
     */
    public List<StockItem> getLowStockItems() {
        Result<List<StockItem>, String> result = InventoryBusinessFunctions.getLowStockItems(findLowStockItems);
        return result.getValue(); // In real implementation, handle errors properly
    }

    /**
     * Gets items that need restocking.
     */
    public List<StockItem> getItemsNeedingRestock() {
        Result<List<StockItem>, String> result = InventoryBusinessFunctions.getItemsNeedingRestock(findItemsNeedingRestock);
        return result.getValue(); // In real implementation, handle errors properly
    }

    /**
     * Gets inventory status for a product.
     */
    public InventoryStatus getInventoryStatus(ProductId productId) {
        Result<InventoryStatus, String> result = InventoryBusinessFunctions.getInventoryStatus(productId, findByProductId);
        return result.getValue(); // In real implementation, handle errors properly
    }

    /**
     * Gets the available quantity for a product in inventory using InventoryProductId
     */
    public Result<Integer, String> getAvailableQuantity(InventoryProductId productId) {
        // Convert InventoryProductId to the internal format
        // For now, extract the numeric ID from the inventory product ID
        String idValue = productId.getValue();
        if (idValue.startsWith("INV-")) {
            try {
                Long numericId = Long.parseLong(idValue.substring(4));
                ProductId legacyProductId = ProductId.of(numericId);
                Result<Optional<StockItem>, String> result = InventoryBusinessFunctions.getStockItem(legacyProductId, findByProductId);
                if (result.isFailure()) {
                    return Result.failure(result.getError());
                }
                return Result.success(result.getValue()
                    .map(StockItem::getAvailableInventory)
                    .orElse(0));
            } catch (NumberFormatException e) {
                return Result.failure("Invalid inventory product ID format: " + idValue);
            }
        }
        return Result.failure("Unsupported inventory product ID format: " + idValue);
    }

    /**
     * Inventory status summary.
     */
    public static class InventoryStatus {
        public final boolean inStock;
        public final boolean lowStock;
        public final boolean needsRestock;
        public final int availableQuantity;

        public InventoryStatus(boolean inStock, boolean lowStock, boolean needsRestock, int availableQuantity) {
            this.inStock = inStock;
            this.lowStock = lowStock;
            this.needsRestock = needsRestock;
            this.availableQuantity = availableQuantity;
        }
    }
}