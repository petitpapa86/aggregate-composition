package com.servicecomposer.bounded_contexts.sales.infrastructure.reactors;

import com.servicecomposer.bounded_contexts.sales.domain.models.CartId;
import com.servicecomposer.bounded_contexts.sales.domain.services.CartService;
import com.servicecomposer.core.annotations.CompositionHandler;
import com.servicecomposer.core.handlers.PostCompositionHandler;
import com.servicecomposer.core.context.CompositionScope;
import com.servicecomposer.core.context.TypedCompositionModel;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Order Completion Reactor - Finalizes the order after successful payment.
 * Converts reserved inventory to sold inventory and creates order records.
 * This is the final step in the purchase flow.
 */
@Component
@RequiredArgsConstructor
@Slf4j
@CompositionHandler(route = "/purchases", order = 4)
public class OrderCompletionReactor implements PostCompositionHandler {

    private final CartService cartService;

    @Override
    public void onInitialized(HttpServletRequest request, Map<String, Object> composedModel, CompositionScope scope) {
        // Order completion happens during update phase
    }

    @Override
    public void onUpdated(HttpServletRequest request, Map<String, Object> composedModel, CompositionScope scope) {
        TypedCompositionModel model = new TypedCompositionModel(composedModel);
        String currentState = model.getRequiredString("purchaseState");

        if (!"PAYMENT_PROCESSED".equals(currentState)) {
            return; // Not our turn
        }

        String orderId = model.getRequiredString("orderId");
        log.info("Order completion reactor processing order: {}", orderId);

        try {
            boolean orderCompleted = completeOrder(model);

            if (orderCompleted) {
                model.put("purchaseState", "COMPLETED");
                log.info("Order completed successfully: {}", orderId);
            } else {
                model.put("purchaseState", "FAILED");
                model.put("error", "Order completion failed");
                log.error("Order completion failed for order: {}", orderId);
            }

        } catch (Exception e) {
            log.error("Error during order completion for order: {}", orderId, e);
            model.put("purchaseState", "FAILED");
            model.put("error", "Order completion error: " + e.getMessage());
        }
    }

    @Override
    public void onBackgroundWork(HttpServletRequest request, Map<String, Object> composedModel, CompositionScope scope) {
        // No background work for order completion
    }

    private boolean completeOrder(TypedCompositionModel model) {
        String orderId = model.getRequiredString("orderId");
        String cartId = model.getRequiredString("cartId");
        String requestId = model.getRequiredString("reservationRequestId");

        try {
            // Convert reserved inventory to sold
            convertReservationsToSales(model, requestId);

            // Clear the shopping cart
            clearShoppingCart(cartId);

            // Create order record (in a real system, this would persist to database)
            createOrderRecord(model);

            log.info("Order completion successful for order: {}", orderId);
            return true;

        } catch (Exception e) {
            log.error("Error completing order: {}", orderId, e);
            return false;
        }
    }

    private void convertReservationsToSales(TypedCompositionModel model, String requestId) {
        // In a real implementation, this would:
        // 1. Find all inventory reservations for this requestId
        // 2. Convert them from "reserved" to "sold" status
        // 3. Update inventory levels

        log.info("Converting inventory reservations to sales for request: {}", requestId);

        // For demo purposes, we'll just log this action
        // In production, this would call inventory service methods to finalize the sales
    }

    private void clearShoppingCart(String cartId) {
        try {
            // Clear the cart after successful purchase
            cartService.clearCart(CartId.of(cartId));
            log.info("Shopping cart cleared: {}", cartId);
        } catch (Exception e) {
            log.warn("Failed to clear shopping cart: {}", cartId, e);
            // Don't fail the order completion for cart clearing issues
        }
    }

    private void createOrderRecord(TypedCompositionModel model) {
        String orderId = model.getRequiredString("orderId");
        var cart = model.get("validatedCart", com.servicecomposer.bounded_contexts.sales.domain.models.Cart.class);
        var payment = model.get("payment", com.servicecomposer.bounded_contexts.finance.domain.models.Payment.class);

        // In a real implementation, this would create an Order entity and persist it
        // For now, we'll just create a summary in the composed model

        Map<String, Object> orderSummary = new java.util.HashMap<>();
        orderSummary.put("orderId", orderId);
        orderSummary.put("status", "COMPLETED");
        orderSummary.put("completedAt", java.time.LocalDateTime.now());

        if (cart.isPresent()) {
            var shoppingCart = cart.get();
            orderSummary.put("itemCount", shoppingCart.getItems().size());
            orderSummary.put("totalAmount", shoppingCart.getTotalAmount());
            orderSummary.put("currency", shoppingCart.getTotalAmount().getCurrency());
        }

        if (payment.isPresent()) {
            var paymentObj = payment.get();
            orderSummary.put("paymentId", paymentObj.getId());
            orderSummary.put("transactionId", paymentObj.getTransactionId());
        }

        model.put("orderSummary", orderSummary);

        log.info("Order record created for: {}", orderId);
    }

    /**
     * Compensation method called when the purchase flow fails after completion.
     * This is rare but handles edge cases where we need to rollback a "completed" order.
     */
    public void compensate(TypedCompositionModel model) {
        String orderId = model.getRequiredString("orderId");

        log.warn("Compensating completed order: {} - This should be rare!", orderId);

        // In a real system, this might involve:
        // 1. Canceling the order
        // 2. Restocking inventory
        // 3. Processing chargebacks
        // 4. Notifying customer service

        model.put("orderStatus", "CANCELLED");
        model.put("compensationReason", "Purchase flow failure after completion");
    }
}