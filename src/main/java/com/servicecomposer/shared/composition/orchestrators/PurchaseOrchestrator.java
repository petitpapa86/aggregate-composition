package com.servicecomposer.shared.composition.orchestrators;

import com.servicecomposer.core.annotations.CompositionHandler;
import com.servicecomposer.core.context.TypedCompositionModel;
import com.servicecomposer.core.handlers.PostCompositionHandler;
import com.servicecomposer.core.context.CompositionScope;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Purchase Orchestrator - Initiates the purchase flow and manages the overall process.
 * Coordinates between validation, inventory commitment, payment processing, and order completion.
 *
 * Flow: VALIDATING_ORDER → ORDER_VALIDATED → INVENTORY_COMMITTED → PAYMENT_PROCESSED → COMPLETED
 */
@Slf4j
@Component
@CompositionHandler(route = "/purchases", methods = CompositionHandler.HttpMethod.POST)
public class PurchaseOrchestrator implements PostCompositionHandler {

    @Override
    public void onInitialized(HttpServletRequest request, Map<String, Object> composedModel, CompositionScope scope) {
        TypedCompositionModel model = new TypedCompositionModel(composedModel);
        log.info("Purchase orchestrator initialized");

        // Initialize purchase flow state
        model.put("purchaseState", "VALIDATING_ORDER");
        model.put("orderId", generateOrderId());
        model.put("requestId", generateRequestId());

        // Extract cart ID and payment info from request
        extractPurchaseData(request, model);

        log.debug("Purchase flow initialized with order ID: {}", model.getRequiredString("orderId"));
    }

    @Override
    public void onUpdated(HttpServletRequest request, Map<String, Object> composedModel, CompositionScope scope) {
        TypedCompositionModel model = new TypedCompositionModel(composedModel);
        String currentState = model.getRequiredString("purchaseState");
        log.debug("Purchase orchestrator updated, current state: {}", currentState);

        // Monitor state transitions and handle orchestration logic
        switch (currentState) {
            case "ORDER_VALIDATED":
                log.info("Order validation completed, proceeding to inventory commitment");
                break;
            case "INVENTORY_COMMITTED":
                log.info("Inventory committed, proceeding to payment processing");
                break;
            case "PAYMENT_PROCESSED":
                log.info("Payment processed, proceeding to order completion");
                break;
            case "COMPLETED":
                log.info("Purchase flow completed successfully");
                break;
            case "FAILED":
                log.error("Purchase flow failed, initiating compensation");
                handleFailure(model);
                break;
        }
    }

    @Override
    public void onBackgroundWork(HttpServletRequest request, Map<String, Object> composedModel, CompositionScope scope) {
        TypedCompositionModel model = new TypedCompositionModel(composedModel);
        // Handle background tasks like email notifications, analytics, cleanup
        String currentState = model.getRequiredString("purchaseState");

        if ("COMPLETED".equals(currentState)) {
            log.info("Starting background tasks for completed purchase");

            try {
                // Send confirmation email
                sendConfirmationEmail(model);

                // Update analytics
                updateAnalytics(model);

                // Clean up temporary data
                cleanupTemporaryData(model);

                log.info("Background tasks completed for order: {}", model.getRequiredString("orderId"));

            } catch (Exception e) {
                log.error("Error in background tasks for order: {}", model.getRequiredString("orderId"), e);
                // Don't fail the purchase for background task errors
            }
        }
    }

    private void extractPurchaseData(HttpServletRequest request, TypedCompositionModel model) {
        // In a real implementation, this would parse JSON from the request body
        // For now, we'll extract from parameters or assume the data is in the composed model

        // Expected request format:
        // {
        //   "cartId": "cart-123",
        //   "paymentMethod": "CREDIT_CARD",
        //   "cardDetails": {...},
        //   "shippingAddress": {...},
        //   "billingAddress": {...}
        // }

        model.put("cartId", request.getParameter("cartId"));
        model.put("paymentMethod", request.getParameter("paymentMethod"));
        // Additional extraction would go here...
    }

    private String generateOrderId() {
        return "ORD-" + System.currentTimeMillis() + "-" + (int)(Math.random() * 1000);
    }

    private String generateRequestId() {
        return "REQ-" + System.currentTimeMillis() + "-" + (int)(Math.random() * 10000);
    }

    private void handleFailure(TypedCompositionModel model) {
        log.error("Purchase flow failed, error: {}", model.getString("error").orElse("Unknown error"));

        // The failure will be handled by the PaymentCompensationReactor
        // which should rollback any committed resources
        model.put("needsCompensation", true);
    }

    private void sendConfirmationEmail(TypedCompositionModel model) {
        // Simulate email sending
        String orderId = model.getRequiredString("orderId");
        log.info("Sending confirmation email for order: {}", orderId);

        // In real implementation, this would integrate with an email service
        // EmailService.sendConfirmationEmail(orderId, customerEmail, orderDetails);
    }

    private void updateAnalytics(TypedCompositionModel model) {
        // Simulate analytics update
        String orderId = model.getRequiredString("orderId");
        log.info("Updating analytics for order: {}", orderId);

        // In real implementation, this would send data to analytics service
        // AnalyticsService.trackPurchase(orderId, orderDetails);
    }

    private void cleanupTemporaryData(TypedCompositionModel model) {
        // Clean up any temporary data created during the purchase process
        String cartId = model.getRequiredString("cartId");
        log.info("Cleaning up temporary data for cart: {}", cartId);

        // In real implementation, this might clear cached data, temp files, etc.
        // TempDataService.cleanup(cartId);
    }
}