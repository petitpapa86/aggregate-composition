package com.servicecomposer.bounded_contexts.inventory.infrastructure.repositories;

import com.servicecomposer.bounded_contexts.inventory.domain.models.StockItem;
import com.servicecomposer.bounded_contexts.sales.domain.models.ProductId;
import com.servicecomposer.shared.kernel.Result;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * Repository function factories for inventory operations.
 * Provides functional interfaces for dependency injection and testing.
 */
@Component
public class InventoryRepositoryFunctions {

    private final JpaInventoryRepository repository;

    public InventoryRepositoryFunctions(JpaInventoryRepository repository) {
        this.repository = repository;
    }

    /**
     * Creates a function to find stock item by product ID.
     */
    public Function<ProductId, Result<Optional<StockItem>, String>> createFindByProductIdFunc() {
        return productId -> {
            try {
                Optional<StockItem> stockItem = repository.findByProductId(productId);
                return Result.success(stockItem);
            } catch (Exception e) {
                return Result.failure("Failed to find stock item: " + e.getMessage());
            }
        };
    }

    /**
     * Creates a function to find stock items by multiple product IDs.
     */
    public Function<List<ProductId>, Result<List<StockItem>, String>> createFindByProductIdsFunc() {
        return productIds -> {
            try {
                List<StockItem> stockItems = repository.findByProductIds(productIds);
                return Result.success(stockItems);
            } catch (Exception e) {
                return Result.failure("Failed to find stock items: " + e.getMessage());
            }
        };
    }

    /**
     * Creates a function to find low stock items.
     */
    public Function<Void, Result<List<StockItem>, String>> createFindLowStockItemsFunc() {
        return unused -> {
            try {
                List<StockItem> lowStockItems = repository.findLowStockItems();
                return Result.success(lowStockItems);
            } catch (Exception e) {
                return Result.failure("Failed to find low stock items: " + e.getMessage());
            }
        };
    }

    /**
     * Creates a function to find items needing restock.
     */
    public Function<Void, Result<List<StockItem>, String>> createFindItemsNeedingRestockFunc() {
        return unused -> {
            try {
                List<StockItem> itemsNeedingRestock = repository.findItemsNeedingRestock();
                return Result.success(itemsNeedingRestock);
            } catch (Exception e) {
                return Result.failure("Failed to find items needing restock: " + e.getMessage());
            }
        };
    }

    /**
     * Creates a function to save a stock item.
     */
    public Function<StockItem, Result<StockItem, String>> createSaveStockItemFunc() {
        return stockItem -> {
            try {
                StockItem saved = repository.save(stockItem);
                return Result.success(saved);
            } catch (Exception e) {
                return Result.failure("Failed to save stock item: " + e.getMessage());
            }
        };
    }
}