package com.servicecomposer.bounded_contexts.inventory.domain.services;

import com.servicecomposer.bounded_contexts.inventory.domain.models.StockItem;
import com.servicecomposer.bounded_contexts.sales.domain.models.ProductId;
import com.servicecomposer.shared.kernel.Result;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test demonstrating closure-based testing patterns for InventoryService.
 * Functions can be easily mocked without complex mocking frameworks.
 */
class InventoryBusinessFunctionsTest {

    @Test
    void shouldGetStockItemSuccessfully() {
        // Arrange - Create mock function
        ProductId productId = ProductId.of(123L);
        StockItem mockStockItem = StockItem.create(productId, 10);
        Function<ProductId, Result<Optional<StockItem>, String>> mockFindByProductId =
            _ -> Result.success(Optional.of(mockStockItem));

        // Act - Call pure business function with mocked dependency
        Result<Optional<StockItem>, String> result = InventoryBusinessFunctions.getStockItem(productId, mockFindByProductId);

        // Assert
        assertTrue(result.isSuccess());
        assertTrue(result.getValue().isPresent());
        assertEquals(mockStockItem, result.getValue().get());
    }

    @Test
    void shouldReturnEmptyWhenStockItemNotFound() {
        // Arrange - Mock repository returning empty
        ProductId productId = ProductId.of(999L);
        Function<ProductId, Result<Optional<StockItem>, String>> mockFindByProductId =
            _ -> Result.success(Optional.empty());

        // Act
        Result<Optional<StockItem>, String> result = InventoryBusinessFunctions.getStockItem(productId, mockFindByProductId);

        // Assert
        assertTrue(result.isSuccess());
        assertTrue(result.getValue().isEmpty());
    }

    @Test
    void shouldFailWhenRepositoryThrowsException() {
        // Arrange - Mock repository throwing exception
        ProductId productId = ProductId.of(123L);
        Function<ProductId, Result<Optional<StockItem>, String>> mockFindByProductId =
            _ -> Result.failure("Database connection failed");

        // Act
        Result<Optional<StockItem>, String> result = InventoryBusinessFunctions.getStockItem(productId, mockFindByProductId);

        // Assert
        assertTrue(result.isFailure());
        assertEquals("Database connection failed", result.getError());
    }

    @Test
    void shouldCheckInStockSuccessfully() {
        // Arrange
        ProductId productId = ProductId.of(123L);
        Function<ProductId, Result<Optional<StockItem>, String>> mockFindByProductId =
            pid -> Result.success(Optional.of(StockItem.create(pid, 5))); // 5 items in stock

        // Act
        Result<Boolean, String> result = InventoryBusinessFunctions.isInStock(productId, mockFindByProductId);

        // Assert
        assertTrue(result.isSuccess());
        assertTrue(result.getValue());
    }

    @Test
    void shouldCheckOutOfStock() {
        // Arrange
        ProductId productId = ProductId.of(123L);
        StockItem outOfStockItem = StockItem.create(productId, 0);
        Function<ProductId, Result<Optional<StockItem>, String>> mockFindByProductId =
            _ -> Result.success(Optional.of(outOfStockItem));

        // Act
        Result<Boolean, String> result = InventoryBusinessFunctions.isInStock(productId, mockFindByProductId);

        // Assert
        assertTrue(result.isSuccess());
        assertFalse(result.getValue());
    }

    @Test
    void shouldCheckSufficientStock() {
        // Arrange
        ProductId productId = ProductId.of(123L);
        Function<ProductId, Result<Optional<StockItem>, String>> mockFindByProductId =
            pid -> Result.success(Optional.of(StockItem.create(pid, 10))); // 10 items available

        // Act - Check if we have sufficient stock for quantity 3
        Result<Boolean, String> result = InventoryBusinessFunctions.hasSufficientStock(productId, 3, mockFindByProductId);

        // Assert
        assertTrue(result.isSuccess());
        assertTrue(result.getValue());
    }

    @Test
    void shouldCheckInsufficientStock() {
        // Arrange
        ProductId productId = ProductId.of(123L);
        Function<ProductId, Result<Optional<StockItem>, String>> mockFindByProductId =
            pid -> Result.success(Optional.of(StockItem.create(pid, 2))); // Only 2 items available

        // Act - Check if we have sufficient stock for quantity 5
        Result<Boolean, String> result = InventoryBusinessFunctions.hasSufficientStock(productId, 5, mockFindByProductId);

        // Assert
        assertTrue(result.isSuccess());
        assertFalse(result.getValue());
    }

    @Test
    void shouldReserveInventorySuccessfully() {
        // Arrange
        ProductId productId = ProductId.of(123L);
        StockItem originalStock = StockItem.create(productId, 10);
        StockItem reservedStock = StockItem.create(productId, 10);
        reservedStock.reserve(3); // Reserve 3 items

        Function<ProductId, Result<Optional<StockItem>, String>> mockFindByProductId =
            _ -> Result.success(Optional.of(originalStock));
        Function<StockItem, Result<StockItem, String>> mockSaveStockItem =
            _ -> Result.success(reservedStock);

        // Act
        Result<StockItem, String> result = InventoryBusinessFunctions.reserveInventory(
            productId, 3, "req-123", mockFindByProductId, mockSaveStockItem);

        // Assert
        assertTrue(result.isSuccess());
        assertEquals(reservedStock, result.getValue());
    }

    @Test
    void shouldFailReserveInventoryWhenInsufficientStock() {
        // Arrange
        ProductId productId = ProductId.of(123L);
        Function<ProductId, Result<Optional<StockItem>, String>> mockFindByProductId =
            pid -> Result.success(Optional.of(StockItem.create(pid, 2))); // Only 2 items
        Function<StockItem, Result<StockItem, String>> mockSaveStockItem =
            stock -> Result.success(stock);

        // Act - Try to reserve 5 items when only 2 available
        Result<StockItem, String> result = InventoryBusinessFunctions.reserveInventory(
            productId, 5, "req-123", mockFindByProductId, mockSaveStockItem);

        // Assert
        assertTrue(result.isFailure());
        assertEquals("Insufficient inventory for product: 123", result.getError());
    }

    @Test
    void shouldGetLowStockItems() {
        // Arrange
        List<StockItem> lowStockItems = List.of(
            StockItem.create(ProductId.of(1L), 2), // Low stock
            StockItem.create(ProductId.of(2L), 1)  // Low stock
        );
        Function<Void, Result<List<StockItem>, String>> mockFindLowStockItems =
            _ -> Result.success(lowStockItems);

        // Act
        Result<List<StockItem>, String> result = InventoryBusinessFunctions.getLowStockItems(mockFindLowStockItems);

        // Assert
        assertTrue(result.isSuccess());
        assertEquals(2, result.getValue().size());
    }

    @Test
    void shouldGetInventoryStatus() {
        // Arrange
        ProductId productId = ProductId.of(123L);
        StockItem stockItem = StockItem.create(productId, 15); // In stock, not low
        Function<ProductId, Result<Optional<StockItem>, String>> mockFindByProductId =
            _ -> Result.success(Optional.of(stockItem));

        // Act
        Result<InventoryService.InventoryStatus, String> result =
            InventoryBusinessFunctions.getInventoryStatus(productId, mockFindByProductId);

        // Assert
        assertTrue(result.isSuccess());
        InventoryService.InventoryStatus status = result.getValue();
        assertTrue(status.inStock);
        assertFalse(status.lowStock);
        assertFalse(status.needsRestock);
        assertEquals(15, status.availableQuantity);
    }
}