package com.servicecomposer.bounded_contexts.shipping.infrastructure.repositories;

import com.servicecomposer.bounded_contexts.shipping.domain.models.ShippingCalculationEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Spring Data JPA repository for shipping operations.
 * Provides basic CRUD operations for ShippingCalculationEntity.
 */
@Repository
public interface JpaShippingRepository extends JpaRepository<ShippingCalculationEntity, String> {

    @Query("SELECT COUNT(s) > 0 FROM ShippingCalculationEntity s WHERE s.productId = :productId")
    boolean existsByProductId(@Param("productId") Long productId);

    @Query("SELECT s FROM ShippingCalculationEntity s WHERE s.cartId = :cartId AND s.productId = :productId ORDER BY s.createdAt DESC")
    Optional<ShippingCalculationEntity> findByCartIdAndProductId(@Param("cartId") String cartId, @Param("productId") Long productId);
}