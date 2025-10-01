package com.servicecomposer.bounded_contexts.marketing.infrastructure.repositories;

import com.servicecomposer.bounded_contexts.marketing.domain.models.ProductDetailsEntity;
import com.servicecomposer.bounded_contexts.sales.domain.models.ProductId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for product details operations.
 * Provides basic CRUD operations for ProductDetailsEntity.
 */
@Repository
public interface JpaProductRepository extends JpaRepository<ProductDetailsEntity, String> {

    @Query("SELECT p FROM ProductDetailsEntity p WHERE p.productId = :productId")
    Optional<ProductDetailsEntity> findByProductId(@Param("productId") String productId);

    @Query("SELECT p FROM ProductDetailsEntity p WHERE p.productId IN :productIds")
    List<ProductDetailsEntity> findByProductIds(@Param("productIds") List<String> productIds);

    @Query("SELECT p FROM ProductDetailsEntity p WHERE p.isFeatured = true")
    List<ProductDetailsEntity> findFeatured();

    @Query("SELECT p FROM ProductDetailsEntity p WHERE p.category = :category")
    List<ProductDetailsEntity> findByCategory(@Param("category") String category);

    @Query("SELECT p FROM ProductDetailsEntity p WHERE LOWER(p.name) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(p.description) LIKE LOWER(CONCAT('%', :query, '%'))")
    List<ProductDetailsEntity> search(@Param("query") String query);
}