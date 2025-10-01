package com.servicecomposer.bounded_contexts.sales.infrastructure.composers;

import com.servicecomposer.bounded_contexts.sales.domain.models.CartId;
import com.servicecomposer.bounded_contexts.sales.domain.models.CartItem;
import com.servicecomposer.bounded_contexts.sales.domain.services.CartService;
import com.servicecomposer.core.annotations.CompositionHandler;
import com.servicecomposer.core.handlers.GetCompositionHandler;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Shopping Cart Composer - Primary composition handler for cart operations.
 * Initiates the cart data gathering process and creates the basic cart structure.
 */
@Component
@RequiredArgsConstructor
@Slf4j
@CompositionHandler(route = "/cart/{id}", order = 1)
public class ShoppingCartComposer implements GetCompositionHandler {

    private final CartService cartService;

    @Override
    public void handleGet(HttpServletRequest request, Map<String, Object> composedModel) {
        String cartId = extractCartIdFromRequest(request);

        log.info("Composing shopping cart for ID: {}", cartId);

        try {
            // Get basic cart from sales context
            var cartOptional = cartService.getCart(CartId.of(cartId));

            if (cartOptional.isEmpty()) {
                log.warn("Cart not found: {}", cartId);
                composedModel.put("cart", createEmptyCart(cartId));
                return;
            }

            var cart = cartOptional.get();

            // Create basic cart structure with prices
            Map<String, Object> cartData = new HashMap<>();
            cartData.put("id", cart.getId().getValue());
            
            // Convert CartItem objects to Maps for enrichment
            List<Map<String, Object>> itemMaps = cart.getItems().stream()
                .map(this::convertCartItemToMap)
                .toList();
            cartData.put("items", itemMaps);
            
            cartData.put("totalAmount", cart.getTotalAmount().getAmount().doubleValue());
            cartData.put("currency", cart.getTotalAmount().getCurrencyCode());
            cartData.put("itemCount", cart.getItemCount());

            // Set enrichment flags for reactors
            cartData.put("_enrich_product_details", true);
            cartData.put("_enrich_inventory_status", true);
            cartData.put("_enrich_shipping_options", true);

            composedModel.put("cart", cartData);

            log.debug("Basic cart structure created for cart: {}", cartId);

        } catch (Exception e) {
            log.error("Error composing cart: {}", cartId, e);
            composedModel.put("cart", createEmptyCart(cartId));
            composedModel.put("error", "Failed to load cart: " + e.getMessage());
        }
    }

    private String extractCartIdFromRequest(HttpServletRequest request) {
        String requestURI = request.getRequestURI();
        // Extract cart ID from URL path /cart/{id}
        String[] pathParts = requestURI.split("/");
        if (pathParts.length >= 3 && "cart".equals(pathParts[pathParts.length - 2])) {
            return pathParts[pathParts.length - 1];
        }
        throw new IllegalArgumentException("Invalid cart URL format: " + requestURI);
    }

    private Map<String, Object> createEmptyCart(String cartId) {
        Map<String, Object> emptyCart = new HashMap<>();
        emptyCart.put("id", cartId);
        emptyCart.put("items", List.of());
        emptyCart.put("totalAmount", 0.0);
        emptyCart.put("currency", "USD");
        emptyCart.put("itemCount", 0);
        emptyCart.put("isEmpty", true);
        return emptyCart;
    }

    private Map<String, Object> convertCartItemToMap(CartItem item) {
        Map<String, Object> itemMap = new HashMap<>();
        itemMap.put("id", Map.of("value", item.getId() != null ? item.getId().getValue() : null));
        itemMap.put("productId", Map.of("value", item.getProductId().getValue()));
        itemMap.put("quantity", item.getQuantity());
        itemMap.put("unitPrice", Map.of(
            "amount", item.getUnitPrice().getAmount().doubleValue(),
            "currency", item.getUnitPrice().getCurrencyCode(),
            "currencyCode", item.getUnitPrice().getCurrencyCode()
        ));
        itemMap.put("totalPrice", Map.of(
            "amount", item.getTotalPrice().getAmount().doubleValue(),
            "currency", item.getTotalPrice().getCurrencyCode(),
            "currencyCode", item.getTotalPrice().getCurrencyCode()
        ));
        itemMap.put("valid", item.isValid());
        return itemMap;
    }
}