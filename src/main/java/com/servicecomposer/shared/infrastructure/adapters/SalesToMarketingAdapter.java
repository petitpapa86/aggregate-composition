package com.servicecomposer.shared.infrastructure.adapters;

import com.servicecomposer.bounded_contexts.marketing.domain.models.MarketingProductId;
import com.servicecomposer.bounded_contexts.sales.domain.models.SalesProductId;
import com.servicecomposer.shared.kernel.ProductIdentityCorrelation;
import com.servicecomposer.shared.kernel.ProductIdentityCorrelationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Anti-Corruption Layer Adapter: Translates between Sales and Marketing contexts
 */
@Component
@RequiredArgsConstructor
public class SalesToMarketingAdapter {

    private final ProductIdentityCorrelationRepository correlationRepository;

    /**
     * Translates a Sales product ID to a Marketing product ID
     */
    public MarketingProductId translateToMarketing(SalesProductId salesProductId) {
        ProductIdentityCorrelation correlation = correlationRepository
            .findBySalesProductId(salesProductId.getValue())
            .orElseThrow(() -> new ProductCorrelationNotFoundException(
                "No correlation found for Sales product ID: " + salesProductId.getValue()));

        if (correlation.getMarketingProductId() == null) {
            throw new ProductCorrelationNotFoundException(
                "Marketing product ID not set for Sales product ID: " + salesProductId.getValue());
        }

        return MarketingProductId.of(correlation.getMarketingProductId());
    }

    /**
     * Translates a Marketing product ID to a Sales product ID
     */
    public SalesProductId translateToSales(MarketingProductId marketingProductId) {
        ProductIdentityCorrelation correlation = correlationRepository
            .findByMarketingProductId(marketingProductId.getValue())
            .orElseThrow(() -> new ProductCorrelationNotFoundException(
                "No correlation found for Marketing product ID: " + marketingProductId.getValue()));

        if (correlation.getSalesProductId() == null) {
            throw new ProductCorrelationNotFoundException(
                "Sales product ID not set for Marketing product ID: " + marketingProductId.getValue());
        }

        return SalesProductId.of(correlation.getSalesProductId());
    }

    /**
     * Checks if a correlation exists for the given Sales product ID
     */
    public boolean hasMarketingCorrelation(SalesProductId salesProductId) {
        return correlationRepository.findBySalesProductId(salesProductId.getValue())
            .map(correlation -> correlation.getMarketingProductId() != null)
            .orElse(false);
    }

    /**
     * Creates or updates correlation between Sales and Marketing product IDs
     */
    public void correlateProducts(SalesProductId salesId, MarketingProductId marketingId) {
        ProductIdentityCorrelation correlation = correlationRepository
            .findBySalesProductId(salesId.getValue())
            .orElseGet(() -> {
                String correlationId = "CORR-" + System.currentTimeMillis();
                return ProductIdentityCorrelation.create(correlationId);
            });

        correlation.setSalesProductId(salesId.getValue());
        correlation.setMarketingProductId(marketingId.getValue());

        correlationRepository.save(correlation);
    }
}