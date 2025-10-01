package com.servicecomposer.bounded_contexts.shipping.infrastructure.reactors;

import com.servicecomposer.bounded_contexts.sales.domain.models.CartId;
import com.servicecomposer.bounded_contexts.sales.domain.models.ProductId;
import com.servicecomposer.bounded_contexts.shipping.domain.services.ShippingService;
import com.servicecomposer.core.annotations.CompositionHandler;
import com.servicecomposer.core.handlers.GetCompositionHandler;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Shipping Cart Reactor - Enriches cart items with shipping information.
 * Adds delivery estimates, shipping options, and cost calculations.
 */
@Component
@RequiredArgsConstructor
@Slf4j
@CompositionHandler(route = "/cart/{id}", order = 4)
public class ShippingCartReactor implements GetCompositionHandler {

    private final ShippingService shippingService;

    @Override
    public void handleGet(HttpServletRequest request, Map<String, Object> composedModel) {
        @SuppressWarnings("unchecked")
        Map<String, Object> cart = (Map<String, Object>) composedModel.get("cart");

        if (cart == null || !Boolean.TRUE.equals(cart.get("_enrich_shipping_options"))) {
            log.debug("Skipping shipping options enrichment - cart not found or enrichment not requested");
            return;
        }

        log.info("Enriching cart with shipping options for cart: {}", cart.get("id"));

        try {
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> items = (List<Map<String, Object>>) cart.get("items");

            if (items != null) {
                for (Map<String, Object> item : items) {
                    Long productId = getProductIdFromItem(item);
                    if (productId != null) {
                        enrichItemWithShippingInfo(item, productId, cart.get("id").toString());
                    }
                }
            }

            // Calculate cart-level shipping summary
            addCartShippingSummary(cart, items);

            // Remove enrichment flag
            cart.remove("_enrich_shipping_options");

            log.debug("Shipping options enrichment completed for cart: {}", cart.get("id"));

        } catch (Exception e) {
            log.error("Error enriching cart with shipping options: {}", cart.get("id"), e);
            // Don't fail the entire request - just log the error
            cart.put("shippingError", "Unable to calculate shipping options");
        }
    }

    private Long getProductIdFromItem(Map<String, Object> item) {
        Object productId = item.get("productId");
        if (productId instanceof Number) {
            return ((Number) productId).longValue();
        }
        return null;
    }

    private void enrichItemWithShippingInfo(Map<String, Object> item, Long productId, String cartId) {
        try {
            // Get shipping estimate for this cart item
            var shippingEstimate = shippingService.getCartItemShipping(CartId.of(cartId), ProductId.of(productId), "cart-enrichment");

            if (shippingEstimate != null) {
                // Add shipping information to the item
                Map<String, Object> shipping = new java.util.HashMap<>();
                shipping.put("estimatedDelivery", shippingEstimate.estimatedDelivery);
                shipping.put("shippingCost", shippingEstimate.option.getCost().getAmount().doubleValue());
                shipping.put("currency", shippingEstimate.option.getCost().getCurrency());
                shipping.put("carrier", shippingEstimate.option.getDisplayName());
                shipping.put("serviceLevel", shippingEstimate.option.getMethod());
                shipping.put("isFreeShipping", shippingEstimate.option.getCost().getAmount().compareTo(java.math.BigDecimal.ZERO) == 0);
                shipping.put("deliveryWindow", shippingEstimate.option.getDescription());

                item.put("shipping", shipping);

                log.debug("Enriched item {} with shipping info: {} days, ${}",
                         productId, shippingEstimate.option.getEstimatedDays(),
                         shippingEstimate.option.getCost().getAmount());
            } else {
                log.warn("Shipping estimate not available for product ID: {}", productId);
                // Add default shipping info
                addDefaultShippingInfo(item);
            }

        } catch (Exception e) {
            log.error("Error enriching item with shipping info for product ID: {}", productId, e);
            // Add fallback shipping info
            addDefaultShippingInfo(item);
        }
    }

    private void addDefaultShippingInfo(Map<String, Object> item) {
        Map<String, Object> defaultShipping = new java.util.HashMap<>();
        defaultShipping.put("estimatedDelivery", 5); // 5 days default
        defaultShipping.put("shippingCost", 9.99);
        defaultShipping.put("currency", "USD");
        defaultShipping.put("carrier", "Standard Shipping");
        defaultShipping.put("serviceLevel", "Standard");
        defaultShipping.put("isFreeShipping", false);
        defaultShipping.put("deliveryWindow", "5-7 business days");

        item.put("shipping", defaultShipping);
    }

    private void addCartShippingSummary(Map<String, Object> cart, List<Map<String, Object>> items) {
        try {
            double totalShippingCost = 0.0;
            int maxDeliveryDays = 0;
            boolean hasFreeShipping = false;

            if (items != null) {
                for (Map<String, Object> item : items) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> shipping = (Map<String, Object>) item.get("shipping");
                    if (shipping != null) {
                        // Add shipping cost
                        Object cost = shipping.get("shippingCost");
                        if (cost instanceof Number) {
                            totalShippingCost += ((Number) cost).doubleValue();
                        }

                        // Track max delivery time
                        Object delivery = shipping.get("estimatedDelivery");
                        if (delivery instanceof Number) {
                            maxDeliveryDays = Math.max(maxDeliveryDays, ((Number) delivery).intValue());
                        }

                        // Check for free shipping
                        if (Boolean.TRUE.equals(shipping.get("isFreeShipping"))) {
                            hasFreeShipping = true;
                        }
                    }
                }
            }

            // Add cart-level shipping summary
            Map<String, Object> shippingSummary = new java.util.HashMap<>();
            shippingSummary.put("totalShippingCost", totalShippingCost);
            shippingSummary.put("maxEstimatedDelivery", maxDeliveryDays);
            shippingSummary.put("hasFreeShipping", hasFreeShipping);
            shippingSummary.put("currency", "USD");

            cart.put("shippingSummary", shippingSummary);

            log.debug("Added cart shipping summary: ${}, {} days max delivery",
                     totalShippingCost, maxDeliveryDays);

        } catch (Exception e) {
            log.error("Error calculating cart shipping summary", e);
            // Add minimal fallback
            Map<String, Object> fallbackSummary = new java.util.HashMap<>();
            fallbackSummary.put("totalShippingCost", 0.0);
            fallbackSummary.put("maxEstimatedDelivery", 5);
            fallbackSummary.put("hasFreeShipping", false);
            fallbackSummary.put("currency", "USD");
            cart.put("shippingSummary", fallbackSummary);
        }
    }
}