package com.servicecomposer.shared.kernel;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repository for ProductIdentityCorrelation entity.
 * Provides methods to find correlations by different product IDs.
 */
@Repository
public interface ProductIdentityCorrelationRepository extends JpaRepository<ProductIdentityCorrelation, Long> {

    // Find by correlation ID
    Optional<ProductIdentityCorrelation> findByCorrelationId(String correlationId);

    // Find by Sales product ID
    @Query("SELECT c FROM ProductIdentityCorrelation c WHERE c.salesProductId = :salesId")
    Optional<ProductIdentityCorrelation> findBySalesProductId(@Param("salesId") String salesId);

    // Find by Marketing product ID
    @Query("SELECT c FROM ProductIdentityCorrelation c WHERE c.marketingProductId = :marketingId")
    Optional<ProductIdentityCorrelation> findByMarketingProductId(@Param("marketingId") String marketingId);

    // Find by Inventory product ID
    @Query("SELECT c FROM ProductIdentityCorrelation c WHERE c.inventoryProductId = :inventoryId")
    Optional<ProductIdentityCorrelation> findByInventoryProductId(@Param("inventoryId") String inventoryId);

    // Find by Shipping product ID
    @Query("SELECT c FROM ProductIdentityCorrelation c WHERE c.shippingProductId = :shippingId")
    Optional<ProductIdentityCorrelation> findByShippingProductId(@Param("shippingId") String shippingId);

    // Check if correlation exists for Sales product ID
    boolean existsBySalesProductId(String salesProductId);

    // Check if correlation exists for Marketing product ID
    boolean existsByMarketingProductId(String marketingProductId);

    // Check if correlation exists for Inventory product ID
    boolean existsByInventoryProductId(String inventoryProductId);

    // Check if correlation exists for Shipping product ID
    boolean existsByShippingProductId(String shippingProductId);
}