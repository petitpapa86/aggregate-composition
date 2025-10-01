package com.servicecomposer.shared.composition.reactors;

import com.servicecomposer.bounded_contexts.finance.infrastructure.reactors.PaymentProcessingReactor;
import com.servicecomposer.bounded_contexts.inventory.infrastructure.reactors.InventoryCommitmentReactor;
import com.servicecomposer.bounded_contexts.sales.infrastructure.reactors.OrderCompletionReactor;
import com.servicecomposer.core.annotations.CompositionHandler;
import com.servicecomposer.core.context.TypedCompositionModel;
import com.servicecomposer.core.handlers.PostCompositionHandler;
import com.servicecomposer.core.context.CompositionScope;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Payment Compensation Reactor - Handles rollback when purchase flow fails.
 * Implements the closure pattern by compensating failed operations in reverse order.
 *
 * Compensation order (reverse of success flow):
 * 1. If payment was processed → Refund payment
 * 2. If inventory was committed → Release reservations
 * 3. If order was completed → Cancel order (rare edge case)
 */
@Component
@RequiredArgsConstructor
@Slf4j
@CompositionHandler(route = "/purchases", order = 99) // Always last
public class PaymentCompensationReactor implements PostCompositionHandler {

    private final InventoryCommitmentReactor inventoryReactor;
    private final PaymentProcessingReactor paymentReactor;
    private final OrderCompletionReactor orderReactor;

    @Override
    public void onInitialized(HttpServletRequest request, Map<String, Object> composedModel, CompositionScope scope) {
        // Compensation happens during update phase when state is FAILED
    }

    @Override
    public void onUpdated(HttpServletRequest request, Map<String, Object> composedModel, CompositionScope scope) {
        String currentState = (String) composedModel.get("purchaseState");
        Boolean needsCompensation = (Boolean) composedModel.get("needsCompensation");

        if (!"FAILED".equals(currentState) || !Boolean.TRUE.equals(needsCompensation)) {
            return; // Not our turn or no compensation needed
        }

        String orderId = (String) composedModel.get("orderId");
        log.info("Payment compensation reactor processing failed order: {}", orderId);

        try {
            performCompensation(composedModel);
            composedModel.put("compensationCompleted", true);
            log.info("Compensation completed successfully for order: {}", orderId);

        } catch (Exception e) {
            log.error("Error during compensation for order: {}", orderId, e);
            composedModel.put("compensationError", "Compensation failed: " + e.getMessage());
            // Even if compensation fails, we should not throw - the failure is already recorded
        }
    }

    @Override
    public void onBackgroundWork(HttpServletRequest request, Map<String, Object> composedModel, CompositionScope scope) {
        // Send failure notifications after compensation
        if (Boolean.TRUE.equals(composedModel.get("compensationCompleted"))) {
            sendFailureNotifications(composedModel);
        }
    }

    private void performCompensation(Map<String, Object> composedModel) {
        String orderId = (String) composedModel.get("orderId");
        String failurePoint = determineFailurePoint(composedModel);

        log.info("Performing compensation for order {} failed at: {}", orderId, failurePoint);

        // Compensate in reverse order of the success flow
        switch (failurePoint) {
            case "COMPLETED":
                // Very rare: order was completed but something failed afterward
                log.warn("Compensating completed order - this should be investigated!");
                orderReactor.compensate(new TypedCompositionModel(composedModel));
                // Fall through to compensate payment and inventory

            case "PAYMENT_PROCESSED":
                // Payment was processed but subsequent step failed
                paymentReactor.compensate(new TypedCompositionModel(composedModel));
                // Fall through to compensate inventory

            case "INVENTORY_COMMITTED":
                // Inventory was committed but payment/order failed
                inventoryReactor.compensate(new TypedCompositionModel(composedModel));
                // Fall through to basic cleanup

            case "ORDER_VALIDATED":
                // Only validation passed, no resources to compensate
                log.info("No resources to compensate - order only validated");
                break;

            default:
                log.warn("Unknown failure point: {}", failurePoint);
                // Try to compensate everything just in case
                safeCompensateAll(composedModel);
        }

        // Mark compensation as completed
        composedModel.put("compensationState", "COMPLETED");
    }

    private String determineFailurePoint(Map<String, Object> composedModel) {
        // Determine at which step the flow failed by checking what was successfully completed
        if (composedModel.containsKey("orderSummary")) {
            return "COMPLETED"; // Order was completed
        }
        if (composedModel.containsKey("payment")) {
            return "PAYMENT_PROCESSED"; // Payment was processed
        }
        if (composedModel.containsKey("inventoryReservations")) {
            return "INVENTORY_COMMITTED"; // Inventory was committed
        }
        if ("ORDER_VALIDATED".equals(composedModel.get("purchaseState"))) {
            return "ORDER_VALIDATED"; // Only validation passed
        }

        return "UNKNOWN";
    }

    private void safeCompensateAll(Map<String, Object> composedModel) {
        log.info("Performing safe compensation of all resources");

        try {
            orderReactor.compensate(new TypedCompositionModel(composedModel));
        } catch (Exception e) {
            log.warn("Order compensation failed (may not have been completed)", e);
        }

        try {
            paymentReactor.compensate(new TypedCompositionModel(composedModel));
        } catch (Exception e) {
            log.warn("Payment compensation failed (may not have been processed)", e);
        }

        try {
            inventoryReactor.compensate(new TypedCompositionModel(composedModel));
        } catch (Exception e) {
            log.warn("Inventory compensation failed (may not have been committed)", e);
        }
    }

    private void sendFailureNotifications(Map<String, Object> composedModel) {
        String orderId = (String) composedModel.get("orderId");
        String error = (String) composedModel.get("error");

        log.info("Sending failure notifications for order: {}", orderId);

        try {
            // Send customer notification
            sendCustomerFailureNotification(composedModel);

            // Send internal alert
            sendInternalFailureAlert(composedModel);

            // Log for analytics
            logPurchaseFailureForAnalytics(composedModel);

        } catch (Exception e) {
            log.error("Error sending failure notifications for order: {}", orderId, e);
        }
    }

    private void sendCustomerFailureNotification(Map<String, Object> composedModel) {
        // In a real system, this would send an email/SMS to the customer
        String orderId = (String) composedModel.get("orderId");
        String error = (String) composedModel.get("error");

        log.info("Sending customer failure notification for order: {} - {}", orderId, error);

        // Simulate email: "We're sorry, but your order could not be completed due to: " + error
    }

    private void sendInternalFailureAlert(Map<String, Object> composedModel) {
        // In a real system, this would alert the operations team
        String orderId = (String) composedModel.get("orderId");
        String error = (String) composedModel.get("error");

        log.error("INTERNAL ALERT: Purchase failed for order {}: {}", orderId, error);

        // Could integrate with monitoring systems like PagerDuty, Slack, etc.
    }

    private void logPurchaseFailureForAnalytics(Map<String, Object> composedModel) {
        // Log failure data for analytics and monitoring
        String orderId = (String) composedModel.get("orderId");
        String failurePoint = determineFailurePoint(composedModel);
        String error = (String) composedModel.get("error");

        log.info("Logging purchase failure for analytics - Order: {}, Failed at: {}, Error: {}",
                orderId, failurePoint, error);

        // In a real system, this would send metrics to analytics platforms
        // AnalyticsService.trackPurchaseFailure(orderId, failurePoint, error);
    }
}