package com.servicecomposer.bounded_contexts.marketing.infrastructure.reactors;

import com.servicecomposer.bounded_contexts.marketing.domain.services.ProductService;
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
 * Marketing Cart Reactor - Enriches cart items with product details.
 * Adds product names, descriptions, images, categories, brands, and ratings.
 */
@Component
@RequiredArgsConstructor
@Slf4j
@CompositionHandler(route = "/cart/{id}", order = 2)
public class MarketingCartReactor implements GetCompositionHandler {

    private final ProductService productService;

    @Override
    public void handleGet(HttpServletRequest request, Map<String, Object> composedModel) {
        @SuppressWarnings("unchecked")
        Map<String, Object> cart = (Map<String, Object>) composedModel.get("cart");

        if (cart == null || !Boolean.TRUE.equals(cart.get("_enrich_product_details"))) {
            log.debug("Skipping product details enrichment - cart not found or enrichment not requested");
            return;
        }

        log.info("Enriching cart with product details for cart: {}", cart.get("id"));

        try {
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> items = (List<Map<String, Object>>) cart.get("items");

            if (items != null) {
                for (Map<String, Object> item : items) {
                    Long productId = getProductIdFromItem(item);
                    if (productId != null) {
                        enrichItemWithProductDetails(item, productId);
                    }
                }
            }

            // Remove enrichment flag
            cart.remove("_enrich_product_details");

            log.debug("Product details enrichment completed for cart: {}", cart.get("id"));

        } catch (Exception e) {
            log.error("Error enriching cart with product details: {}", cart.get("id"), e);
            // Don't fail the entire request - just log the error
        }
    }

    private Long getProductIdFromItem(Map<String, Object> item) {
        Object productId = item.get("productId");
        if (productId instanceof Number) {
            return ((Number) productId).longValue();
        }
        return null;
    }

    private void enrichItemWithProductDetails(Map<String, Object> item, Long productId) {
        try {
            var productDetailsResult = productService.getProductDetails(ProductId.of(productId));

            if (productDetailsResult.isSuccess()) {
                var productDetailsOptional = productDetailsResult.getValue();

                if (productDetailsOptional.isPresent()) {
                    var productDetails = productDetailsOptional.get();
                    // Add product information
                    item.put("name", productDetails.getName());
                    item.put("description", productDetails.getDescription());
                    item.put("shortDescription", productDetails.getShortDescription());
                    item.put("imageUrl", productDetails.getImageUrl());
                    item.put("category", productDetails.getCategory());
                    item.put("brand", productDetails.getBrand());
                    item.put("rating", productDetails.getRating());
                    item.put("reviewCount", productDetails.getReviewCount());
                    item.put("isActive", productDetails.isActive());
                    item.put("isFeatured", productDetails.isFeatured());
                    item.put("tags", productDetails.getTags());
                    item.put("specifications", productDetails.getSpecifications());
                    item.put("features", productDetails.getFeatures());

                    // Add SEO metadata
                    item.put("metaTitle", productDetails.getMetaTitle());
                    item.put("metaDescription", productDetails.getMetaDescription());
                    item.put("metaKeywords", productDetails.getMetaKeywords());

                    log.debug("Enriched item {} with product details", productId);
                } else {
                    log.warn("Product details not found for product ID: {}", productId);
                    // Add fallback information
                    item.put("name", "Unknown Product");
                    item.put("description", "Product details unavailable");
                }
            } else {
                log.error("Failed to get product details for product ID: {} - {}", productId, productDetailsResult.getError());
                // Add fallback information
                item.put("name", "Error loading product");
                item.put("description", "Product details temporarily unavailable");
            }

        } catch (Exception e) {
            log.error("Error enriching item with product details for product ID: {}", productId, e);
            // Add fallback information
            item.put("name", "Error loading product");
            item.put("description", "Product details temporarily unavailable");
        }
    }
}