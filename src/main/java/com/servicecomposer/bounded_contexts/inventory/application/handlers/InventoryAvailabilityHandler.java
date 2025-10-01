package com.servicecomposer.bounded_contexts.inventory.application.handlers;

import com.servicecomposer.bounded_contexts.inventory.domain.models.InventoryProductId;
import com.servicecomposer.bounded_contexts.inventory.domain.services.InventoryService;
import com.servicecomposer.shared.domain.events.DomainEventPublisher;
import com.servicecomposer.shared.domain.events.InventoryAvailableEvent;
import com.servicecomposer.shared.domain.events.ProductValidatedEvent;
import com.servicecomposer.shared.kernel.Result;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Event Handler: Handles inventory availability checks in the Inventory context
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class InventoryAvailabilityHandler {

    private final InventoryService inventoryService;
    private final DomainEventPublisher domainEventPublisher;

    @EventListener
    public void handleProductValidated(ProductValidatedEvent event) {
        // Only proceed if product validation was successful
        if (!event.isValid()) {
            log.info("Skipping inventory check for correlation ID: {} - product validation failed", event.getCorrelationId());
            return;
        }

        log.info("Checking inventory availability for correlation ID: {}", event.getCorrelationId());

        try {
            InventoryProductId inventoryProductId = InventoryProductId.of(event.getInventoryProductId());

            // Check inventory availability using closure-based service
            Result<Integer, String> quantityResult = inventoryService.getAvailableQuantity(inventoryProductId);

            int availableQuantity = quantityResult.isSuccess() ? quantityResult.getValue() : 0;
            boolean isAvailable = availableQuantity > 0;

            // Publish inventory availability event
            InventoryAvailableEvent availableEvent = new InventoryAvailableEvent(
                event.getCorrelationId(),
                event.getSalesProductId(),
                event.getInventoryProductId(),
                event.getShippingProductId(),
                1, // Default quantity for cart addition
                availableQuantity,
                isAvailable
            );

            domainEventPublisher.publish(availableEvent);

            log.info("Inventory check completed for correlation ID: {}, available: {}", event.getCorrelationId(), availableQuantity);

        } catch (Exception e) {
            log.error("Error checking inventory for correlation ID: {}", event.getCorrelationId(), e);

            // Publish inventory check failure event
            InventoryAvailableEvent availableEvent = new InventoryAvailableEvent(
                event.getCorrelationId(),
                event.getSalesProductId(),
                event.getInventoryProductId(),
                event.getShippingProductId(),
                1,
                0,
                false
            );

            domainEventPublisher.publish(availableEvent);
        }
    }
}