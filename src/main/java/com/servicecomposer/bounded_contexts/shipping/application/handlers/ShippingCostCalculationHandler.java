package com.servicecomposer.bounded_contexts.shipping.application.handlers;

import com.servicecomposer.bounded_contexts.shipping.domain.models.ShippingProductId;
import com.servicecomposer.bounded_contexts.shipping.domain.services.ShippingService;
import com.servicecomposer.shared.domain.events.DomainEventPublisher;
import com.servicecomposer.shared.domain.events.InventoryAvailableEvent;
import com.servicecomposer.shared.domain.events.ShippingCalculatedEvent;
import com.servicecomposer.shared.kernel.Result;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Event Handler: Handles shipping cost calculation in the Shipping context
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ShippingCostCalculationHandler {

    private final ShippingService shippingService;
    private final DomainEventPublisher domainEventPublisher;

    @EventListener
    public void handleInventoryAvailable(InventoryAvailableEvent event) {
        // Only proceed if inventory is available
        if (!event.isAvailable()) {
            log.info("Skipping shipping calculation for correlation ID: {} - inventory not available", event.getCorrelationId());
            return;
        }

        log.info("Calculating shipping cost for correlation ID: {}", event.getCorrelationId());

        try {
            ShippingProductId shippingProductId = ShippingProductId.of(event.getShippingProductId());

            // Calculate shipping cost using closure-based service
            Result<BigDecimal, String> costResult = shippingService.calculateShippingCost(shippingProductId, event.getRequestedQuantity());
            Result<Integer, String> daysResult = shippingService.getEstimatedDeliveryDays(shippingProductId);

            BigDecimal shippingCost = costResult.isSuccess() ? costResult.getValue() : BigDecimal.ZERO;
            int estimatedDays = daysResult.isSuccess() ? daysResult.getValue() : 0;

            // Publish shipping calculation event
            ShippingCalculatedEvent calculatedEvent = new ShippingCalculatedEvent(
                event.getCorrelationId(),
                event.getSalesProductId(),
                event.getShippingProductId(),
                shippingCost,
                "USD", // Default currency
                estimatedDays
            );

            domainEventPublisher.publish(calculatedEvent);

            log.info("Shipping calculation completed for correlation ID: {}, cost: {}, days: {}",
                event.getCorrelationId(), shippingCost, estimatedDays);

        } catch (Exception e) {
            log.error("Error calculating shipping for correlation ID: {}", event.getCorrelationId(), e);

            // Publish shipping calculation failure event with default values
            ShippingCalculatedEvent calculatedEvent = new ShippingCalculatedEvent(
                event.getCorrelationId(),
                event.getSalesProductId(),
                event.getShippingProductId(),
                BigDecimal.ZERO,
                "USD",
                0
            );

            domainEventPublisher.publish(calculatedEvent);
        }
    }
}