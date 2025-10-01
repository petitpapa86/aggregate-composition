package com.servicecomposer.bounded_contexts.marketing.application.handlers;

import com.servicecomposer.bounded_contexts.marketing.domain.models.MarketingProductId;
import com.servicecomposer.bounded_contexts.marketing.domain.services.MarketingProductService;
import com.servicecomposer.shared.domain.events.DomainEventPublisher;
import com.servicecomposer.shared.domain.events.ProductValidatedEvent;
import com.servicecomposer.shared.domain.events.ProductValidationRequestedEvent;
import com.servicecomposer.shared.kernel.Result;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Event Handler: Handles product validation requests in the Marketing context
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class MarketingProductValidationHandler {

    private final MarketingProductService marketingProductService;
    private final DomainEventPublisher domainEventPublisher;

    @EventListener
    public void handleProductValidationRequested(ProductValidationRequestedEvent event) {
        log.info("Handling product validation request for correlation ID: {}", event.getCorrelationId());

        try {
            MarketingProductId marketingProductId = MarketingProductId.of(event.getMarketingProductId());

            // Validate product in marketing context using closure-based service
            Result<Boolean, String> validationResult = marketingProductService.validateProduct(marketingProductId);

            boolean isValid = validationResult.isSuccess() && validationResult.getValue();
            String validationMessage = validationResult.isSuccess()
                ? (isValid ? "Product validated successfully" : "Product validation failed")
                : validationResult.getError();

            // Publish validation result event
            ProductValidatedEvent validatedEvent = new ProductValidatedEvent(
                event.getCorrelationId(),
                event.getSalesProductId(),
                event.getMarketingProductId(),
                event.getInventoryProductId(),
                event.getShippingProductId(),
                isValid,
                validationMessage
            );

            domainEventPublisher.publish(validatedEvent);

            log.info("Product validation completed for correlation ID: {}, result: {}", event.getCorrelationId(), isValid);

        } catch (Exception e) {
            log.error("Error validating product for correlation ID: {}", event.getCorrelationId(), e);

            // Publish validation failure event
            ProductValidatedEvent validatedEvent = new ProductValidatedEvent(
                event.getCorrelationId(),
                event.getSalesProductId(),
                event.getMarketingProductId(),
                event.getInventoryProductId(),
                event.getShippingProductId(),
                false,
                "Validation error: " + e.getMessage()
            );

            domainEventPublisher.publish(validatedEvent);
        }
    }
}