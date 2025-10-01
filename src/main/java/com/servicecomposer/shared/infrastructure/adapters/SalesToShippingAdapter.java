package com.servicecomposer.shared.infrastructure.adapters;

import com.servicecomposer.bounded_contexts.sales.domain.models.SalesProductId;
import com.servicecomposer.bounded_contexts.shipping.domain.models.ShippingProductId;
import com.servicecomposer.shared.kernel.ProductIdentityCorrelation;
import com.servicecomposer.shared.kernel.ProductIdentityCorrelationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Anti-Corruption Layer Adapter: Translates between Sales and Shipping contexts
 */
@Component
@RequiredArgsConstructor
public class SalesToShippingAdapter {

    private final ProductIdentityCorrelationRepository correlationRepository;

    /**
     * Translates a Sales product ID to a Shipping product ID
     */
    public ShippingProductId translateToShipping(SalesProductId salesProductId) {
        ProductIdentityCorrelation correlation = correlationRepository
            .findBySalesProductId(salesProductId.getValue())
            .orElseThrow(() -> new ProductCorrelationNotFoundException(
                "No correlation found for Sales product ID: " + salesProductId.getValue()));

        if (correlation.getShippingProductId() == null) {
            throw new ProductCorrelationNotFoundException(
                "Shipping product ID not set for Sales product ID: " + salesProductId.getValue());
        }

        return ShippingProductId.of(correlation.getShippingProductId());
    }

    /**
     * Translates a Shipping product ID to a Sales product ID
     */
    public SalesProductId translateToSales(ShippingProductId shippingProductId) {
        ProductIdentityCorrelation correlation = correlationRepository
            .findByShippingProductId(shippingProductId.getValue())
            .orElseThrow(() -> new ProductCorrelationNotFoundException(
                "No correlation found for Shipping product ID: " + shippingProductId.getValue()));

        if (correlation.getSalesProductId() == null) {
            throw new ProductCorrelationNotFoundException(
                "Sales product ID not set for Shipping product ID: " + shippingProductId.getValue());
        }

        return SalesProductId.of(correlation.getSalesProductId());
    }

    /**
     * Checks if a correlation exists for the given Sales product ID
     */
    public boolean hasShippingCorrelation(SalesProductId salesProductId) {
        return correlationRepository.findBySalesProductId(salesProductId.getValue())
            .map(correlation -> correlation.getShippingProductId() != null)
            .orElse(false);
    }

    /**
     * Creates or updates correlation between Sales and Shipping product IDs
     */
    public void correlateProducts(SalesProductId salesId, ShippingProductId shippingId) {
        ProductIdentityCorrelation correlation = correlationRepository
            .findBySalesProductId(salesId.getValue())
            .orElseGet(() -> {
                String correlationId = "CORR-" + System.currentTimeMillis();
                return ProductIdentityCorrelation.create(correlationId);
            });

        correlation.setSalesProductId(salesId.getValue());
        correlation.setShippingProductId(shippingId.getValue());

        correlationRepository.save(correlation);
    }
}