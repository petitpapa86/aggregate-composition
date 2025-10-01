package com.servicecomposer.bounded_contexts.inventory.infrastructure.reactors;

import com.servicecomposer.bounded_contexts.inventory.domain.models.StockItem;
import com.servicecomposer.bounded_contexts.inventory.domain.services.InventoryService;
import com.servicecomposer.bounded_contexts.sales.domain.models.CartId;
import com.servicecomposer.bounded_contexts.sales.domain.services.CartService;
import com.servicecomposer.bounded_contexts.sales.domain.models.ProductId;
import com.servicecomposer.core.annotations.CompositionHandler;
import com.servicecomposer.core.handlers.PostCompositionHandler;
import com.servicecomposer.core.context.CompositionScope;
import com.servicecomposer.core.context.TypedCompositionModel;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Inventory Commitment Reactor - Reserves inventory for validated orders.
 * Ensures stock availability before payment processing.
 * Supports rollback through compensation if payment fails.
 */
@Component
@RequiredArgsConstructor
@Slf4j
@CompositionHandler(route = "/purchases", order = 2)
public class InventoryCommitmentReactor implements PostCompositionHandler {

    private final InventoryService inventoryService;
    private final CartService cartService;

    @Override
    public void onInitialized(HttpServletRequest request, Map<String, Object> composedModel, CompositionScope scope) {
        // Commitment happens during update phase
    }

    @Override
    public void onUpdated(HttpServletRequest request, Map<String, Object> composedModel, CompositionScope scope) {
        TypedCompositionModel model = new TypedCompositionModel(composedModel);
        String currentState = model.getRequiredString("purchaseState");

        if (!"ORDER_VALIDATED".equals(currentState)) {
            return; // Not our turn
        }

        // Get cartId from request parameters
        String cartId = request.getParameter("cartId");
        String orderId = model.getRequiredString("orderId");
        String requestId = model.getRequiredString("requestId");

        log.info("Inventory commitment reactor processing order: {}", orderId);

        try {
            boolean inventoryCommitted = commitInventory(cartId, requestId, model);

            if (inventoryCommitted) {
                model.put("purchaseState", "INVENTORY_COMMITTED");
                log.info("Inventory committed successfully for order: {}", orderId);
            } else {
                model.put("purchaseState", "FAILED");
                model.put("error", "Inventory commitment failed - insufficient stock");
                log.warn("Inventory commitment failed for order: {}", orderId);
            }

        } catch (Exception e) {
            log.error("Error during inventory commitment for order: {}", orderId, e);
            model.put("purchaseState", "FAILED");
            model.put("error", "Inventory commitment error: " + e.getMessage());
        }
    }

    @Override
    public void onBackgroundWork(HttpServletRequest request, Map<String, Object> composedModel, CompositionScope scope) {
        // No background work for inventory commitment
    }

    private boolean commitInventory(String cartId, String requestId, TypedCompositionModel model) {
        // Get the validated cart from the service instead of composed model
        var cartOptional = cartService.getCart(CartId.of(cartId));
        if (cartOptional.isEmpty()) {
            log.error("Cart not found for commitment: {}", cartId);
            return false;
        }

        var shoppingCart = cartOptional.get();
        List<ReservationInfo> reservations = new ArrayList<>();

        try {
            // Reserve inventory for each cart item
            for (var item : shoppingCart.getItems()) {
                ProductId productId = item.getProductId();
                int quantity = item.getQuantity();

                StockItem reservedItem = inventoryService.reserveInventory(productId, quantity, requestId);
                if (reservedItem == null) {
                    log.warn("Failed to reserve stock for product {}: insufficient inventory", productId);
                    // Rollback previous reservations
                    rollbackReservations(reservations);
                    return false;
                }

                reservations.add(new ReservationInfo(productId, quantity));
                log.debug("Reserved {} units of product {} for order {}",
                         quantity, productId, model.getRequiredString("orderId"));
            }

            // Store reservations for potential rollback
            model.put("inventoryReservations", reservations);

            log.info("Successfully committed inventory for {} items in order {}",
                    shoppingCart.getItems().size(), model.getRequiredString("orderId"));

            return true;

        } catch (Exception e) {
            log.error("Error during inventory reservation", e);
            // Rollback any successful reservations
            rollbackReservations(reservations);
            return false;
        }
    }

    private void rollbackReservations(List<ReservationInfo> reservations) {
        log.info("Rolling back {} inventory reservations", reservations.size());

        for (ReservationInfo reservation : reservations) {
            try {
                inventoryService.releaseReservation(reservation.productId, reservation.quantity);
                log.debug("Released reservation for product: {} quantity: {}", reservation.productId, reservation.quantity);
            } catch (Exception e) {
                log.error("Failed to release reservation for product {}: {}", reservation.productId, e.getMessage());
                // Continue with other rollbacks even if one fails
            }
        }
    }

    private static class ReservationInfo {
        final ProductId productId;
        final int quantity;

        ReservationInfo(ProductId productId, int quantity) {
            this.productId = productId;
            this.quantity = quantity;
        }
    }

    /**
     * Compensation method called when payment fails.
     * Releases all inventory reservations for this order.
     */
    public void compensate(TypedCompositionModel model) {
        var reservations = model.get("inventoryReservations", List.class);

        if (reservations.isPresent() && !reservations.get().isEmpty()) {
            log.info("Compensating inventory reservations for failed order: {}", model.getRequiredString("orderId"));
            rollbackReservations(reservations.get());

            // Clear reservation data
            model.remove("inventoryReservations");
        }
    }
}