package com.servicecomposer.bounded_contexts.sales.application.handlers;

import com.servicecomposer.bounded_contexts.sales.domain.models.SalesProductId;
import com.servicecomposer.bounded_contexts.sales.domain.services.SalesProductService;
import com.servicecomposer.shared.domain.events.AddToCartCompletedEvent;
import com.servicecomposer.shared.domain.events.DomainEventPublisher;
import com.servicecomposer.shared.domain.events.ShippingCalculatedEvent;
import com.servicecomposer.shared.kernel.Result;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Event Handler: Handles the completion of add to cart process in the Sales context
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class AddToCartCompletionHandler {

    private final SalesProductService salesProductService;
    private final DomainEventPublisher domainEventPublisher;

    @EventListener
    public void handleShippingCalculated(ShippingCalculatedEvent event) {
        log.info("Completing add to cart process for correlation ID: {}", event.getCorrelationId());

        try {
            SalesProductId salesProductId = SalesProductId.of(event.getSalesProductId());

            // Get product price from sales context using closure-based service
            Result<BigDecimal, String> priceResult = salesProductService.getProductPrice(salesProductId);
            BigDecimal productPrice = priceResult.isSuccess() ? priceResult.getValue() : BigDecimal.ZERO;
            BigDecimal totalPrice = productPrice.add(event.getShippingCost());

            // Complete the add to cart process
            Result<Boolean, String> addResult = salesProductService.addToCart(salesProductId, 1); // Default quantity
            boolean success = addResult.isSuccess() && addResult.getValue();
            String message = addResult.isSuccess()
                ? (success ? "Product added to cart successfully" : "Failed to add product to cart")
                : addResult.getError();

            // Publish completion event
            AddToCartCompletedEvent completedEvent = new AddToCartCompletedEvent(
                event.getCorrelationId(),
                event.getSalesProductId(),
                1, // quantity
                totalPrice,
                event.getShippingCost(),
                event.getCurrency(),
                success,
                message
            );

            domainEventPublisher.publish(completedEvent);

            log.info("Add to cart process completed for correlation ID: {}, success: {}", event.getCorrelationId(), success);

        } catch (Exception e) {
            log.error("Error completing add to cart for correlation ID: {}", event.getCorrelationId(), e);

            // Publish failure completion event
            AddToCartCompletedEvent completedEvent = new AddToCartCompletedEvent(
                event.getCorrelationId(),
                event.getSalesProductId(),
                1,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                "USD",
                false,
                "Error completing add to cart: " + e.getMessage()
            );

            domainEventPublisher.publish(completedEvent);
        }
    }
}