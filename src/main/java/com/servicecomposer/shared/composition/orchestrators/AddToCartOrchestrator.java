package com.servicecomposer.shared.composition.orchestrators;

import com.servicecomposer.core.annotations.CompositionHandler;
import com.servicecomposer.core.context.CompositionScope;
import com.servicecomposer.core.context.TypedCompositionModel;
import com.servicecomposer.core.handlers.PostCompositionHandler;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Add To Cart Orchestrator - Initiates the add to cart flow.
 * Coordinates the validation and addition of items to shopping cart.
 *
 * Flow: INITIALIZING → READY_TO_ADD → ITEM_ADDED
 */
@Slf4j
@Component
@CompositionHandler(route = "/cart/{cartId}/add", order = 1)
public class AddToCartOrchestrator implements PostCompositionHandler {

    @Override
    public void onInitialized(HttpServletRequest request, Map<String, Object> composedModel, CompositionScope scope) {
        TypedCompositionModel model = new TypedCompositionModel(composedModel);
        log.info("Add to cart orchestrator initialized");

        // Initialize add to cart flow state
        model.put("cartOperationState", "READY_TO_ADD");
        model.put("requestId", generateRequestId());

        // Extract parameters from composed model (JSON body)
        String cartId = extractCartIdFromPath(request.getRequestURI());
        String productId = (String) composedModel.get("productId");
        Object quantity = composedModel.get("quantity");

        model.put("cartId", cartId);
        model.put("productId", productId);
        model.put("quantity", quantity);

        log.debug("Add to cart flow initialized for cart: {}, product: {}, quantity: {}", cartId, productId, quantity);
    }

    @Override
    public void onUpdated(HttpServletRequest request, Map<String, Object> composedModel, CompositionScope scope) {
        TypedCompositionModel model = new TypedCompositionModel(composedModel);
        String currentState = model.getRequiredString("cartOperationState");
        log.debug("Add to cart orchestrator updated, current state: {}", currentState);

        // Monitor state transitions
        switch (currentState) {
            case "ITEM_ADDED":
                log.info("Item successfully added to cart");
                break;
            case "FAILED":
                log.error("Add to cart operation failed: {}", model.getString("error").orElse("Unknown error"));
                break;
        }
    }

    @Override
    public void onBackgroundWork(HttpServletRequest request, Map<String, Object> composedModel, CompositionScope scope) {
        // No background work needed for add to cart
    }

    private String generateRequestId() {
        return "CART-REQ-" + System.currentTimeMillis() + "-" + (int)(Math.random() * 10000);
    }

    private String extractCartIdFromPath(String requestURI) {
        // Extract cartId from path like /cart/cart-123/add
        String[] parts = requestURI.split("/");
        for (int i = 0; i < parts.length; i++) {
            if ("cart".equals(parts[i]) && i + 1 < parts.length) {
                String potentialCartId = parts[i + 1];
                // Check if next part is "add" (our endpoint)
                if (i + 2 < parts.length && "add".equals(parts[i + 2])) {
                    return potentialCartId;
                }
            }
        }
        return null;
    }
}