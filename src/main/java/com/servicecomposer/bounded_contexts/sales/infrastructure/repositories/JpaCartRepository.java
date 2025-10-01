package com.servicecomposer.bounded_contexts.sales.infrastructure.repositories;

import com.servicecomposer.bounded_contexts.sales.domain.models.CartEntity;
import com.servicecomposer.bounded_contexts.sales.domain.models.CartId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Spring Data JPA repository for cart operations.
 * Provides basic CRUD operations for CartEntity.
 */
@Repository
public interface JpaCartRepository extends JpaRepository<CartEntity, String> {

    Optional<CartEntity> findByCartId(String cartId);

    @Query("SELECT c FROM CartEntity c LEFT JOIN FETCH c.items WHERE c.cartId = :cartId")
    Optional<CartEntity> findByCartIdWithItems(@Param("cartId") String cartId);
}