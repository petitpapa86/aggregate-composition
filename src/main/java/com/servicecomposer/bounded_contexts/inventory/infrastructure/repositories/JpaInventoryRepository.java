package com.servicecomposer.bounded_contexts.inventory.infrastructure.repositories;

import com.servicecomposer.bounded_contexts.inventory.domain.models.StockItem;
import com.servicecomposer.bounded_contexts.sales.domain.models.ProductId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for inventory operations.
 * Provides basic CRUD operations for StockItem entities.
 */
@Repository
public interface JpaInventoryRepository extends JpaRepository<StockItem, String> {

    @Query("SELECT s FROM StockItem s WHERE s.productId = :productId")
    Optional<StockItem> findByProductId(@Param("productId") ProductId productId);

    @Query("SELECT s FROM StockItem s WHERE s.productId IN :productIds")
    List<StockItem> findByProductIds(@Param("productIds") List<ProductId> productIds);

    @Query("SELECT s FROM StockItem s WHERE (s.inventory - s.reservedQuantity) < 10")
    List<StockItem> findLowStockItems();

    @Query("SELECT s FROM StockItem s WHERE (s.inventory - s.reservedQuantity) < 5")
    List<StockItem> findItemsNeedingRestock();
}