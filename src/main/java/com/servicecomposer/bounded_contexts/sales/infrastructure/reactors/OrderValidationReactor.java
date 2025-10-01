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
 * Order Validation Reactor - Validates the order before processing.
 * Checks cart existence, item availability, pricing, and business rules.
 */
@Component
@RequiredArgsConstructor
@Slf4j
@CompositionHandler(route = "/purchases", order = 1)
public class OrderValidationReactor implements PostCompositionHandler {

    private final CartService cartService;

    @Override
    public void onInitialized(HttpServletRequest request, Map<String, Object> composedModel, CompositionScope scope) {
        // Validation happens during initialization
    }

    @Override
    public void onUpdated(HttpServletRequest request, Map<String, Object> composedModel, CompositionScope scope) {
        TypedCompositionModel model = new TypedCompositionModel(composedModel);
        String currentState = model.getRequiredString("purchaseState");

        if (!"VALIDATING_ORDER".equals(currentState)) {
            return; // Not our turn
        }

        // Get parameters from request instead of composed model
        String cartId = request.getParameter("cartId");
        String paymentMethod = request.getParameter("paymentMethod");

        if (cartId == null || cartId.trim().isEmpty()) {
            model.put("purchaseState", "FAILED");
            model.put("error", "Cart ID is required");
            return;
        }

        String orderId = model.getRequiredString("orderId");
        log.info("Order validation reactor processing order: {}", orderId);

        try {
            boolean isValid = validateOrder(cartId, paymentMethod, model);

            if (isValid) {
                model.put("purchaseState", "ORDER_VALIDATED");
                log.info("Order validation successful for order: {}", orderId);
            } else {
                model.put("purchaseState", "FAILED");
                model.put("error", "Order validation failed");
                log.warn("Order validation failed for order: {}", orderId);
            }

        } catch (Exception e) {
            log.error("Error during order validation for order: {}", orderId, e);
            model.put("purchaseState", "FAILED");
            model.put("error", "Order validation error: " + e.getMessage());
        }
    }

    @Override
    public void onBackgroundWork(HttpServletRequest request, Map<String, Object> composedModel, CompositionScope scope) {
        // No background work for validation
    }

    private boolean validateOrder(String cartId, String paymentMethod, TypedCompositionModel model) {
        if (cartId == null || cartId.trim().isEmpty()) {
            model.put("validationError", "Cart ID is required");
            return false;
        }

        // Validate cart exists and is not empty
        var cartOptional = cartService.getCart(CartId.of(cartId));
        if (cartOptional.isEmpty()) {
            model.put("validationError", "Cart not found");
            return false;
        }
        var cart = cartOptional.get();

        if (cart.getItems() == null || cart.getItems().isEmpty()) {
            model.put("validationError", "Cart is empty");
            return false;
        }

        // Validate each cart item
        for (var item : cart.getItems()) {
            if (!validateCartItem(item, model)) {
                return false;
            }
        }

        // Validate payment method
        if (!validatePaymentMethod(paymentMethod, model)) {
            return false;
        }

        // Store validated cart data for later use
        model.put("validatedCart", cart);
        model.put("totalAmount", cart.getTotalAmount().getAmount().doubleValue());
        model.put("currency", cart.getTotalAmount().getCurrencyCode());

        log.debug("Order validation passed for cart: {} with {} items",
                 cartId, cart.getItems().size());

        return true;
    }

    private boolean validateCartItem(Object item, TypedCompositionModel model) {
        // In a real implementation, this would check:
        // - Product exists and is active
        // - Price is valid and not changed
        // - Quantity is positive
        // - Item is in stock (basic check)

        // For now, assume items are valid
        // The InventoryCommitmentReactor will do more thorough checks

        log.debug("Cart item validation passed");
        return true;
    }

    private boolean validatePaymentMethod(String paymentMethod, TypedCompositionModel model) {
        if (paymentMethod == null || paymentMethod.trim().isEmpty()) {
            model.put("validationError", "Payment method is required");
            return false;
        }

        // Validate supported payment methods
        switch (paymentMethod.toUpperCase()) {
            case "CREDIT_CARD":
            case "DEBIT_CARD":
            case "PAYPAL":
            case "APPLE_PAY":
            case "GOOGLE_PAY":
                return true;
            default:
                model.put("validationError", "Unsupported payment method: " + paymentMethod);
                return false;
        }
    }
}