package com.servicecomposer.bounded_contexts.inventory.infrastructure;

import com.servicecomposer.bounded_contexts.inventory.domain.models.StockItem;
import com.servicecomposer.bounded_contexts.inventory.domain.services.InventoryService;
import com.servicecomposer.bounded_contexts.sales.domain.models.Cart;
import com.servicecomposer.bounded_contexts.sales.domain.models.CartId;
import com.servicecomposer.bounded_contexts.sales.domain.models.ProductId;
import com.servicecomposer.bounded_contexts.sales.domain.services.CartService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Inventory Controller - Handles inventory commitment operations.
 * Moved from shared composition reactor to eliminate cross-service coupling.
 */
@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
@Slf4j
public class InventoryController {

    private final InventoryService inventoryService;
    private final CartService cartService;

    /**
     * Reserves inventory for a validated order.
     * Ensures stock availability before payment processing.
     */
    @PostMapping("/commit")
    public ResponseEntity<Map<String, Object>> commitInventory(
            @RequestParam String cartId,
            @RequestParam String orderId,
            @RequestParam String requestId) {

        log.info("Committing inventory for order: {} cart: {}", orderId, cartId);

        Map<String, Object> response = new HashMap<>();
        response.put("orderId", orderId);
        response.put("requestId", requestId);

        try {
            CommitmentResult result = commitInventoryInternal(cartId, orderId, requestId);

            if (result.isCommitted()) {
                response.put("status", "COMMITTED");
                response.put("reservations", result.getReservations());
                log.info("Inventory committed successfully for order: {}", orderId);
                return ResponseEntity.ok(response);
            } else {
                response.put("status", "FAILED");
                response.put("error", result.getError());
                log.warn("Inventory commitment failed for order: {} - {}", orderId, result.getError());
                return ResponseEntity.badRequest().body(response);
            }

        } catch (Exception e) {
            log.error("Error during inventory commitment for order: {}", orderId, e);
            response.put("status", "FAILED");
            response.put("error", "Inventory commitment error: " + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    private CommitmentResult commitInventoryInternal(String cartId, String orderId, String requestId) {
        // Get the validated cart from the service
        var cartOptional = cartService.getCart(CartId.of(cartId));
        if (cartOptional.isEmpty()) {
            log.error("Cart not found for commitment: {}", cartId);
            return CommitmentResult.failed("Cart not found");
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
                    return CommitmentResult.failed("Insufficient inventory for product: " + productId);
                }

                reservations.add(new ReservationInfo(productId, quantity));
                log.debug("Reserved {} units of product {} for order {}",
                         quantity, productId, orderId);
            }

            log.info("Successfully committed inventory for {} items in order {}",
                    shoppingCart.getItems().size(), orderId);

            return CommitmentResult.committed(reservations);

        } catch (Exception e) {
            log.error("Error during inventory reservation", e);
            // Rollback any successful reservations
            rollbackReservations(reservations);
            return CommitmentResult.failed("Inventory reservation error: " + e.getMessage());
        }
    }

    /**
     * Releases inventory reservations (compensation for failed orders).
     */
    @PostMapping("/release")
    public ResponseEntity<Map<String, Object>> releaseReservations(
            @RequestBody List<ReservationInfo> reservations,
            @RequestParam String orderId) {

        log.info("Releasing inventory reservations for failed order: {}", orderId);

        Map<String, Object> response = new HashMap<>();
        response.put("orderId", orderId);

        try {
            rollbackReservations(reservations);
            response.put("status", "RELEASED");
            log.info("Successfully released inventory reservations for order: {}", orderId);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Error releasing inventory reservations for order: {}", orderId, e);
            response.put("status", "FAILED");
            response.put("error", "Failed to release reservations: " + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    private void rollbackReservations(List<ReservationInfo> reservations) {
        log.info("Rolling back {} inventory reservations", reservations.size());

        for (ReservationInfo reservation : reservations) {
            try {
                inventoryService.releaseReservation(reservation.productId, reservation.quantity);
                log.debug("Released reservation for product: {} quantity: {}",
                         reservation.productId, reservation.quantity);
            } catch (Exception e) {
                log.error("Failed to release reservation for product {}: {}",
                         reservation.productId, e.getMessage());
                // Continue with other rollbacks even if one fails
            }
        }
    }

    // Inner classes for response handling
    private static class CommitmentResult {
        private final boolean committed;
        private final String error;
        private final List<ReservationInfo> reservations;

        private CommitmentResult(boolean committed, String error, List<ReservationInfo> reservations) {
            this.committed = committed;
            this.error = error;
            this.reservations = reservations;
        }

        static CommitmentResult committed(List<ReservationInfo> reservations) {
            return new CommitmentResult(true, null, reservations);
        }

        static CommitmentResult failed(String error) {
            return new CommitmentResult(false, error, null);
        }

        boolean isCommitted() { return committed; }
        String getError() { return error; }
        List<ReservationInfo> getReservations() { return reservations; }
    }

    public static class ReservationInfo {
        private ProductId productId;
        private int quantity;

        public ReservationInfo() {}

        public ReservationInfo(ProductId productId, int quantity) {
            this.productId = productId;
            this.quantity = quantity;
        }

        public ProductId getProductId() { return productId; }
        public void setProductId(ProductId productId) { this.productId = productId; }
        public int getQuantity() { return quantity; }
        public void setQuantity(int quantity) { this.quantity = quantity; }
    }
}