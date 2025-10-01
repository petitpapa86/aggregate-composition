package com.servicecomposer.shared.infrastructure.adapters;

import com.servicecomposer.bounded_contexts.inventory.domain.models.InventoryProductId;
import com.servicecomposer.bounded_contexts.sales.domain.models.SalesProductId;
import com.servicecomposer.shared.kernel.ProductIdentityCorrelation;
import com.servicecomposer.shared.kernel.ProductIdentityCorrelationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Anti-Corruption Layer Adapter: Translates between Sales and Inventory contexts
 */
@Component
@RequiredArgsConstructor
public class SalesToInventoryAdapter {

    private final ProductIdentityCorrelationRepository correlationRepository;

    /**
     * Translates a Sales product ID to an Inventory product ID
     */
    public InventoryProductId translateToInventory(SalesProductId salesProductId) {
        ProductIdentityCorrelation correlation = correlationRepository
            .findBySalesProductId(salesProductId.getValue())
            .orElseThrow(() -> new ProductCorrelationNotFoundException(
                "No correlation found for Sales product ID: " + salesProductId.getValue()));

        if (correlation.getInventoryProductId() == null) {
            throw new ProductCorrelationNotFoundException(
                "Inventory product ID not set for Sales product ID: " + salesProductId.getValue());
        }

        return InventoryProductId.of(correlation.getInventoryProductId());
    }

    /**
     * Translates an Inventory product ID to a Sales product ID
     */
    public SalesProductId translateToSales(InventoryProductId inventoryProductId) {
        ProductIdentityCorrelation correlation = correlationRepository
            .findByInventoryProductId(inventoryProductId.getValue())
            .orElseThrow(() -> new ProductCorrelationNotFoundException(
                "No correlation found for Inventory product ID: " + inventoryProductId.getValue()));

        if (correlation.getSalesProductId() == null) {
            throw new ProductCorrelationNotFoundException(
                "Sales product ID not set for Inventory product ID: " + inventoryProductId.getValue());
        }

        return SalesProductId.of(correlation.getSalesProductId());
    }

    /**
     * Checks if a correlation exists for the given Sales product ID
     */
    public boolean hasInventoryCorrelation(SalesProductId salesProductId) {
        return correlationRepository.findBySalesProductId(salesProductId.getValue())
            .map(correlation -> correlation.getInventoryProductId() != null)
            .orElse(false);
    }

    /**
     * Creates or updates correlation between Sales and Inventory product IDs
     */
    public void correlateProducts(SalesProductId salesId, InventoryProductId inventoryId) {
        ProductIdentityCorrelation correlation = correlationRepository
            .findBySalesProductId(salesId.getValue())
            .orElseGet(() -> {
                String correlationId = "CORR-" + System.currentTimeMillis();
                return ProductIdentityCorrelation.create(correlationId);
            });

        correlation.setSalesProductId(salesId.getValue());
        correlation.setInventoryProductId(inventoryId.getValue());

        correlationRepository.save(correlation);
    }
}