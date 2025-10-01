package com.servicecomposer.bounded_contexts.inventory.domain.services;

import com.servicecomposer.bounded_contexts.inventory.domain.models.StockItem;
import com.servicecomposer.bounded_contexts.sales.domain.models.ProductId;
import com.servicecomposer.shared.kernel.Result;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * Pure business functions for inventory operations.
 * All functions are pure and take dependencies as parameters for testability.
 */
public class InventoryBusinessFunctions {

    /**
     * Gets stock item by product ID - pure business function.
     */
    public static Result<Optional<StockItem>, String> getStockItem(
            ProductId productId,
            Function<ProductId, Result<Optional<StockItem>, String>> findByProductId) {

        return findByProductId.apply(productId);
    }

    /**
     * Gets multiple stock items by product IDs - pure business function.
     */
    public static Result<List<StockItem>, String> getStockItems(
            List<ProductId> productIds,
            Function<List<ProductId>, Result<List<StockItem>, String>> findByProductIds) {

        return findByProductIds.apply(productIds);
    }

    /**
     * Checks if a product is in stock - pure business function.
     */
    public static Result<Boolean, String> isInStock(
            ProductId productId,
            Function<ProductId, Result<Optional<StockItem>, String>> findByProductId) {

        Result<Optional<StockItem>, String> stockItemResult = findByProductId.apply(productId);

        if (stockItemResult.isFailure()) {
            return Result.failure(stockItemResult.getError());
        }

        boolean inStock = stockItemResult.getValue()
                .map(StockItem::isInStock)
                .orElse(false);

        return Result.success(inStock);
    }

    /**
     * Checks if a product has sufficient stock for the requested quantity - pure business function.
     */
    public static Result<Boolean, String> hasSufficientStock(
            ProductId productId,
            int quantity,
            Function<ProductId, Result<Optional<StockItem>, String>> findByProductId) {

        Result<Optional<StockItem>, String> stockItemResult = findByProductId.apply(productId);

        if (stockItemResult.isFailure()) {
            return Result.failure(stockItemResult.getError());
        }

        boolean hasSufficient = stockItemResult.getValue()
                .map(stock -> stock.getAvailableInventory() >= quantity)
                .orElse(false);

        return Result.success(hasSufficient);
    }

    /**
     * Reserves inventory for a cart/order - pure business function.
     */
    public static Result<StockItem, String> reserveInventory(
            ProductId productId,
            int quantity,
            String requestId,
            Function<ProductId, Result<Optional<StockItem>, String>> findByProductId,
            Function<StockItem, Result<StockItem, String>> saveStockItem) {

        // Check if product exists and has sufficient stock
        Result<Boolean, String> sufficientStockResult = hasSufficientStock(productId, quantity, findByProductId);
        if (sufficientStockResult.isFailure()) {
            return Result.failure(sufficientStockResult.getError());
        }

        if (!sufficientStockResult.getValue()) {
            return Result.failure("Insufficient inventory for product: " + productId);
        }

        // Get current stock item
        Result<Optional<StockItem>, String> stockItemResult = findByProductId.apply(productId);
        if (stockItemResult.isFailure()) {
            return Result.failure(stockItemResult.getError());
        }

        StockItem stockItem = stockItemResult.getValue()
                .orElseThrow(() -> new IllegalStateException("Stock item should exist"));

        // Reserve the quantity
        stockItem.reserve(quantity);

        // Save the updated stock item
        return saveStockItem.apply(stockItem);
    }

    /**
     * Releases a reservation - pure business function.
     */
    public static Result<StockItem, String> releaseReservation(
            ProductId productId,
            int quantity,
            Function<ProductId, Result<Optional<StockItem>, String>> findByProductId,
            Function<StockItem, Result<StockItem, String>> saveStockItem) {

        Result<Optional<StockItem>, String> stockItemResult = findByProductId.apply(productId);
        if (stockItemResult.isFailure()) {
            return Result.failure(stockItemResult.getError());
        }

        StockItem stockItem = stockItemResult.getValue()
                .orElseThrow(() -> new IllegalArgumentException("Product not found in inventory: " + productId));

        stockItem.releaseReservation(quantity);
        return saveStockItem.apply(stockItem);
    }

    /**
     * Confirms a reservation (reduces actual inventory) - pure business function.
     */
    public static Result<StockItem, String> confirmReservation(
            ProductId productId,
            int quantity,
            Function<ProductId, Result<Optional<StockItem>, String>> findByProductId,
            Function<StockItem, Result<StockItem, String>> saveStockItem) {

        Result<Optional<StockItem>, String> stockItemResult = findByProductId.apply(productId);
        if (stockItemResult.isFailure()) {
            return Result.failure(stockItemResult.getError());
        }

        StockItem stockItem = stockItemResult.getValue()
                .orElseThrow(() -> new IllegalArgumentException("Product not found in inventory: " + productId));

        stockItem.confirmReservation(quantity);
        return saveStockItem.apply(stockItem);
    }

    /**
     * Adds inventory (restocking) - pure business function.
     */
    public static Result<StockItem, String> addInventory(
            ProductId productId,
            int quantity,
            Function<ProductId, Result<Optional<StockItem>, String>> findByProductId,
            Function<StockItem, Result<StockItem, String>> saveStockItem) {

        Result<Optional<StockItem>, String> stockItemResult = findByProductId.apply(productId);

        StockItem stockItem;
        if (stockItemResult.getValue().isPresent()) {
            stockItem = stockItemResult.getValue().get();
            stockItem.addInventory(quantity);
        } else {
            // Create new stock item if it doesn't exist
            stockItem = StockItem.create(productId, quantity);
        }

        return saveStockItem.apply(stockItem);
    }

    /**
     * Gets low stock items - pure business function.
     */
    public static Result<List<StockItem>, String> getLowStockItems(
            Function<Void, Result<List<StockItem>, String>> findLowStockItems) {

        return findLowStockItems.apply(null);
    }

    /**
     * Gets items that need restocking - pure business function.
     */
    public static Result<List<StockItem>, String> getItemsNeedingRestock(
            Function<Void, Result<List<StockItem>, String>> findItemsNeedingRestock) {

        return findItemsNeedingRestock.apply(null);
    }

    /**
     * Gets inventory status for a product - pure business function.
     */
    public static Result<InventoryService.InventoryStatus, String> getInventoryStatus(
            ProductId productId,
            Function<ProductId, Result<Optional<StockItem>, String>> findByProductId) {

        Result<Optional<StockItem>, String> stockItemResult = findByProductId.apply(productId);
        if (stockItemResult.isFailure()) {
            return Result.failure(stockItemResult.getError());
        }

        InventoryService.InventoryStatus status = stockItemResult.getValue()
                .map(stock -> new InventoryService.InventoryStatus(
                        stock.isInStock(),
                        stock.isLowStock(),
                        stock.needsRestocking(),
                        stock.getAvailableInventory()
                ))
                .orElse(new InventoryService.InventoryStatus(false, false, true, 0));

        return Result.success(status);
    }
}