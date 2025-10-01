package com.servicecomposer.bounded_contexts.inventory.infrastructure.reactors;

import com.servicecomposer.bounded_contexts.inventory.domain.services.InventoryService;
import com.servicecomposer.bounded_contexts.sales.domain.models.ProductId;
import com.servicecomposer.core.annotations.CompositionHandler;
import com.servicecomposer.core.handlers.GetCompositionHandler;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Inventory Cart Reactor - Enriches cart items with inventory status.
 * Adds stock levels, availability status, low stock warnings, and quantity validation.
 */
@Component
@RequiredArgsConstructor
@Slf4j
@CompositionHandler(route = "/cart/{id}", order = 3)
public class InventoryCartReactor implements GetCompositionHandler {

    private final InventoryService inventoryService;

    @Override
    public void handleGet(HttpServletRequest request, Map<String, Object> composedModel) {
        @SuppressWarnings("unchecked")
        Map<String, Object> cart = (Map<String, Object>) composedModel.get("cart");

        if (cart == null || !Boolean.TRUE.equals(cart.get("_enrich_inventory_status"))) {
            log.debug("Skipping inventory status enrichment - cart not found or enrichment not requested");
            return;
        }

        log.info("Enriching cart with inventory status for cart: {}", cart.get("id"));

        try {
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> items = (List<Map<String, Object>>) cart.get("items");

            boolean cartHasUnavailableItems = false;
            boolean cartHasLowStockItems = false;

            if (items != null) {
                for (Map<String, Object> item : items) {
                    Long productId = getProductIdFromItem(item);
                    if (productId != null) {
                        boolean itemAvailable = enrichItemWithInventoryStatus(item, productId);
                        if (!itemAvailable) {
                            cartHasUnavailableItems = true;
                        }

                        if (isLowStock(item)) {
                            cartHasLowStockItems = true;
                        }
                    }
                }
            }

            // Add cart-level inventory flags
            cart.put("hasUnavailableItems", cartHasUnavailableItems);
            cart.put("hasLowStockItems", cartHasLowStockItems);
            cart.put("canCheckout", !cartHasUnavailableItems);

            // Remove enrichment flag
            cart.remove("_enrich_inventory_status");

            log.debug("Inventory status enrichment completed for cart: {}", cart.get("id"));

        } catch (Exception e) {
            log.error("Error enriching cart with inventory status: {}", cart.get("id"), e);
            // Don't fail the entire request - just log the error
            cart.put("inventoryError", "Unable to check inventory status");
        }
    }

    private Long getProductIdFromItem(Map<String, Object> item) {
        Object productId = item.get("productId");
        if (productId instanceof Number) {
            return ((Number) productId).longValue();
        }
        return null;
    }

    private boolean enrichItemWithInventoryStatus(Map<String, Object> item, Long productId) {
        try {
            var stockItemOptional = inventoryService.getStockItem(ProductId.of(productId));

            if (stockItemOptional.isPresent()) {
                var stockItem = stockItemOptional.get();
                int requestedQuantity = getRequestedQuantity(item);
                int availableStock = stockItem.getAvailableInventory();
                int reservedQuantity = stockItem.getReservedQuantity();

                // Calculate actual available quantity (total - reserved)
                int actualAvailable = availableStock - reservedQuantity;

                boolean isAvailable = actualAvailable >= requestedQuantity;
                boolean isLowStock = stockItem.isLowStock();

                // Add inventory information
                item.put("availableStock", availableStock);
                item.put("reservedQuantity", reservedQuantity);
                item.put("actualAvailable", actualAvailable);
                item.put("isAvailable", isAvailable);
                item.put("isLowStock", isLowStock);
                item.put("stockStatus", determineStockStatus(actualAvailable, requestedQuantity));
                item.put("minimumStockLevel", stockItem.getMinimumStockLevel());
                item.put("restockThreshold", stockItem.getRestockThreshold());

                // Add user-friendly messages
                if (!isAvailable) {
                    item.put("availabilityMessage", "Only " + actualAvailable + " items available");
                } else if (isLowStock) {
                    item.put("availabilityMessage", "Low stock - only " + actualAvailable + " left");
                }

                log.debug("Enriched item {} with inventory status: available={}, requested={}",
                         productId, actualAvailable, requestedQuantity);

                return isAvailable;

            } else {
                log.warn("Stock item not found for product ID: {}", productId);
                // Add default unavailable status
                item.put("isAvailable", false);
                item.put("stockStatus", "NOT_FOUND");
                item.put("availabilityMessage", "Product not available");
                return false;
            }

        } catch (Exception e) {
            log.error("Error enriching item with inventory status for product ID: {}", productId, e);
            // Add error status
            item.put("isAvailable", false);
            item.put("stockStatus", "ERROR");
            item.put("availabilityMessage", "Unable to check availability");
            return false;
        }
    }

    private int getRequestedQuantity(Map<String, Object> item) {
        Object quantity = item.get("quantity");
        if (quantity instanceof Number) {
            return ((Number) quantity).intValue();
        }
        return 1; // Default to 1 if not specified
    }

    private boolean isLowStock(Map<String, Object> item) {
        return Boolean.TRUE.equals(item.get("isLowStock"));
    }

    private String determineStockStatus(int available, int requested) {
        if (available <= 0) {
            return "OUT_OF_STOCK";
        } else if (available < requested) {
            return "INSUFFICIENT_STOCK";
        } else if (available <= 5) { // Low stock threshold
            return "LOW_STOCK";
        } else {
            return "IN_STOCK";
        }
    }
}