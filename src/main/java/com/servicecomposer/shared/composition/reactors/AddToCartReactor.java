package com.servicecomposer.shared.composition.reactors;

import com.servicecomposer.bounded_contexts.sales.domain.models.Cart;
import com.servicecomposer.bounded_contexts.sales.domain.models.CartId;
import com.servicecomposer.bounded_contexts.sales.domain.models.ProductId;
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
 * Add To Cart Reactor - Handles the actual cart addition logic.
 */
@Component
@RequiredArgsConstructor
@Slf4j
@CompositionHandler(route = "/cart/{cartId}/add", order = 2)
public class AddToCartReactor implements PostCompositionHandler {

    private final CartService cartService;

    @Override
    public void onInitialized(HttpServletRequest request, Map<String, Object> composedModel, CompositionScope scope) {
        // Initialization handled by orchestrator
    }

    @Override
    public void onUpdated(HttpServletRequest request, Map<String, Object> composedModel, CompositionScope scope) {
        TypedCompositionModel model = new TypedCompositionModel(composedModel);
        String currentState = model.getRequiredString("cartOperationState");

        log.info("AddToCartReactor.onUpdated called with state: {}", currentState);

        if (!"READY_TO_ADD".equals(currentState)) {
            log.debug("Not our turn, current state: {}", currentState);
            return; // Not our turn
        }

        // Extract cartId from path: /cart/{cartId}/add
        String cartId = extractCartIdFromPath(request.getRequestURI());
        String productIdStr = (String) composedModel.get("productId");
        Object quantityObj = composedModel.get("quantity");

        log.info("Extracted parameters - cartId: {}, productId: {}, quantity: {}", cartId, productIdStr, quantityObj);

        if (cartId == null) {
            model.put("cartOperationState", "FAILED");
            model.put("error", "Invalid cart path format");
            log.error("Invalid cart path format: {}", request.getRequestURI());
            return;
        }

        if (productIdStr == null || quantityObj == null) {
            model.put("cartOperationState", "FAILED");
            model.put("error", "Missing required parameters: productId, quantity");
            log.error("Missing parameters - productId: {}, quantity: {}", productIdStr, quantityObj);
            return;
        }

        try {
            // Parse product ID - expecting format like "SALES-123"
            long productIdLong;
            if (productIdStr.startsWith("SALES-")) {
                productIdLong = Long.parseLong(productIdStr.substring(6));
            } else {
                productIdLong = Long.parseLong(productIdStr);
            }

            // Handle quantity as Integer or String from JSON body
            int quantity;
            if (quantityObj instanceof Integer) {
                quantity = (Integer) quantityObj;
            } else if (quantityObj instanceof String) {
                quantity = Integer.parseInt((String) quantityObj);
            } else {
                quantity = Integer.parseInt(quantityObj.toString());
            }

            log.info("Parsed product ID {} to {} and quantity {}", productIdStr, productIdLong, quantity);

            // Create domain objects
            CartId cartIdObj = CartId.of(cartId);
            ProductId productIdObj = ProductId.of(productIdLong);

            log.info("Created domain objects - CartId: {}, ProductId: {}", cartIdObj, productIdObj);

            // Use the cart service to add the item
            Cart cart = cartService.addItemToCart(cartIdObj, productIdObj, quantity);

            log.info("Cart service returned cart with {} items, total: {}", cart.getItemCount(), cart.getTotalAmount());

            model.put("cartOperationState", "ITEM_ADDED");
            model.put("cart", cart);
            log.info("Successfully added product {} to cart {}", productIdStr, cartId);

        } catch (Exception e) {
            log.error("Error adding item to cart", e);
            model.put("cartOperationState", "FAILED");
            model.put("error", "Add to cart failed: " + e.getMessage());
        }
    }

    private String extractCartIdFromPath(String requestURI) {
        // Extract cart ID from URL path /cart/{id}/add
        String[] pathParts = requestURI.split("/");
        if (pathParts.length >= 4 && "cart".equals(pathParts[pathParts.length - 3]) && "add".equals(pathParts[pathParts.length - 1])) {
            return pathParts[pathParts.length - 2];
        }
        return null;
    }

    @Override
    public void onBackgroundWork(HttpServletRequest request, Map<String, Object> composedModel, CompositionScope scope) {
        // No background work needed
    }
}
