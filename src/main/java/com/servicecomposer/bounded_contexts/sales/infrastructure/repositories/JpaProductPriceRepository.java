package com.servicecomposer.bounded_contexts.sales.infrastructure.repositories;

import com.servicecomposer.bounded_contexts.sales.domain.models.ProductId;
import com.servicecomposer.bounded_contexts.sales.domain.models.ProductPriceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Spring Data JPA repository for product price operations.
 * Provides basic CRUD operations for ProductPriceEntity.
 */
@Repository
public interface JpaProductPriceRepository extends JpaRepository<ProductPriceEntity, Long> {

    @Query("SELECT p FROM ProductPriceEntity p WHERE p.productId = :productId AND p.isActive = true ORDER BY p.createdAt DESC")
    Optional<ProductPriceEntity> findActiveByProductId(@Param("productId") Long productId);
}